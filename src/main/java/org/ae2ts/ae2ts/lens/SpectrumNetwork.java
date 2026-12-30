package org.ae2ts.ae2ts.lens;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.PhotosensitivePortBlock;

/** Rebuild from real prism sources each pass. No previous output can become stored energy. */
public final class SpectrumNetwork {
 private static final Map<Level,Set<BlockPos>> LOADED=new WeakHashMap<>();
 private static final Map<Level,Long> TICKS=new WeakHashMap<>();
 public static void add(Level l,BlockPos p){LOADED.computeIfAbsent(l,k->new HashSet<>()).add(p.immutable());TICKS.remove(l);}
 public static void remove(Level l,BlockPos p){var set=LOADED.get(l);if(set!=null)set.remove(p);TICKS.remove(l);}
 public record Combined(int color,int strength){
  public java.math.BigDecimal latticeEnergyJ(){return PrismSpectrum.latticeEnergyJ(color,strength);}
 }
 public static Combined combine(Collection<PrismSpectrum.Hit> hits){
  int color=6,strength=0;
  for(var h:hits)if(h.strength()>0){if(h.color()<color){color=h.color();strength=h.strength();}else if(h.color()==color)strength=Math.addExact(strength,h.strength());}
  return color==6?null:new Combined(color,strength);
 }
 public static void update(Level l){
  if(l.isClientSide||l.getGameTime()%5!=0||Objects.equals(TICKS.get(l),l.getGameTime()))return;
  TICKS.put(l,l.getGameTime());recalculate(l);
 }
 private record Center(WaveCenterEntity host, WaveCenterStructure.Ports ports) {}

 private static PrismSpectrum.Path path(Level level, PhotosensitivePortEntity port,
                                        boolean rear, int color, int strength) {
    var outward = port.getBlockState().getValue(PhotosensitivePortBlock.FACING);
    return PrismSpectrum.ray(level,port.getBlockPos(),rear ? outward : outward.getOpposite(),color,strength,!rear);
 }

 public static void recalculate(Level l) {
    if (l.isClientSide) return;
    var loaded = LOADED.get(l);
    if (loaded == null) return;
    var ports = new TreeMap<BlockPos,PhotosensitivePortEntity>(Comparator.comparingLong(BlockPos::asLong));
    var outputs = new HashMap<BlockPos,List<PrismSpectrum.Segment>>();
    var lasers = new HashMap<BlockPos,LaserReceiverEntity>();
    var inputs = new HashMap<BlockPos,List<PrismSpectrum.Hit>>();
    var prisms = new ArrayList<PrismBlockEntity>();
    var candidates = new ArrayList<Center>();
    for (var p : List.copyOf(loaded)) {
        if (!l.hasChunkAt(p)) continue;
        var entity = l.getBlockEntity(p);
        if (entity == null || entity.isRemoved()) continue;
        if (entity instanceof WaveCenterEntity host) {
            host.reset();
            var shape = WaveCenterStructure.find(l,p);
            if (shape != null) candidates.add(new Center(host,shape));
        } else if (entity instanceof LaserReceiverEntity laser) {
            lasers.put(p,laser);
            inputs.put(p,new ArrayList<>());
        } else if (entity instanceof PhotosensitivePortEntity port) {
            ports.put(p,port);
            inputs.put(p,new ArrayList<>());
            outputs.put(p,List.of());
        } else if (entity instanceof PrismBlockEntity prism) {
            prisms.add(prism);
        }
    }

    // Each input has exactly one destination. Rear ports are sources only.
    var receivers = new HashMap<BlockPos,BlockPos>();
    var rears = new HashMap<BlockPos,Center>();
    var claimed = new HashSet<BlockPos>();
    for (var center : candidates) {
        var shape = center.ports();
        if (!ports.containsKey(shape.rear()) || !ports.keySet().containsAll(shape.inputs())
                || claimed.contains(shape.rear()) || !Collections.disjoint(claimed,shape.inputs())) continue;
        claimed.addAll(shape.inputs());
        claimed.add(shape.rear());
        for (var p : shape.inputs()) receivers.put(p,shape.rear());
        rears.put(shape.rear(),center);
        inputs.remove(shape.rear());
    }
    inputs.forEach((p,hits) -> hits.addAll(LensBeam.receiverWhiteHits(l,p)));
    for (var prism : prisms) {
        var beams = PrismSpectrum.trace(l,prism.getBlockPos());
        prism.beams(beams);
        for (var hit : PrismSpectrum.hits(l,beams)) {
            if (inputs.containsKey(hit.port())) inputs.get(hit.port()).add(hit);
        }
    }

    // Include the three internal dependencies in the same cycle check as normal ports.
    var edges = new HashMap<BlockPos,BlockPos>();
    var degree = new HashMap<BlockPos,Integer>();
    for (var p : ports.keySet()) degree.put(p,0);
    int reach = (int)Math.min(Integer.MAX_VALUE,80L*loaded.size());
    for (var entry : ports.entrySet()) {
        var p = entry.getKey();
        var port = entry.getValue();
        if (port.getBlockState().getValue(PhotosensitivePortBlock.MODE) != PhotosensitivePortBlock.Mode.PHOTOSENSITIVE)
            continue;
        BlockPos target = receivers.get(p);
        if (target == null) {
            var probe = path(l,port,rears.containsKey(p),0,reach);
            if (probe.hits().isEmpty()) continue;
            target = probe.hits().getFirst().port();
            if (!ports.containsKey(target) || rears.containsKey(target)) continue;
        }
        edges.put(p,target);
        degree.merge(target,1,Integer::sum);
    }

    var queue = new ArrayDeque<BlockPos>();
    for (var p : ports.keySet()) if (degree.get(p)==0) queue.add(p);
    while (!queue.isEmpty()) {
        var p = queue.remove();
        var port = ports.get(p);
        var center = rears.get(p);
        if (!receivers.containsKey(p)
                && port.getBlockState().getValue(PhotosensitivePortBlock.MODE)==PhotosensitivePortBlock.Mode.PHOTOSENSITIVE) {
            var combined = center == null ? combine(inputs.get(p)) : center.host().measure(center.ports(),inputs,false);
            if (combined != null) {
                var beam = path(l,port,center!=null,combined.color(),combined.strength());
                outputs.put(p,beam.beams());
                for (var hit : beam.hits()) {
                    if (inputs.containsKey(hit.port())) inputs.get(hit.port()).add(hit);
                }
            }
        }
        var target = edges.get(p);
        if (target != null && degree.merge(target,-1,Integer::sum)==0) queue.add(target);
    }
    rears.forEach((p,center) -> {
        if (degree.get(p)>0) center.host().measure(center.ports(),inputs,true);
    });
    ports.forEach((p,port) -> {
        port.beams(outputs.get(p));
        port.received(rears.containsKey(p) ? null : combine(inputs.get(p)));
    });
    lasers.forEach((p,laser) -> laser.received(combine(inputs.get(p))));
 }
 private SpectrumNetwork(){}
}
