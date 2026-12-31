package org.ae2ts.ae2ts.lens;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.block.PhotosensitivePortBlock;

/** Rebuild from real light sources each pass. No previous output can become stored energy. */
public final class SpectrumNetwork {
 private static final Map<Level,Set<BlockPos>> LOADED=new WeakHashMap<>();
 static void dirty(Level level) {
    if (level!=null && !level.isClientSide) OpticalQueryCache.frame(level).spectrumReady=false;
 }
 public static void add(Level l,BlockPos p){LOADED.computeIfAbsent(l,k->new HashSet<>()).add(p.immutable());dirty(l);}
 public static void remove(Level l,BlockPos p){var set=LOADED.get(l);if(set!=null)set.remove(p);dirty(l);}
 public record Combined(int color,int strength){
  public java.math.BigDecimal latticeEnergyJ(){return PrismSpectrum.latticeEnergyJ(color,strength);}
 }
 public static Combined combine(Collection<PrismSpectrum.Hit> hits){
  int color=6,strength=0;
  for(var h:hits)if(h.strength()>0){if(h.color()<color){color=h.color();strength=h.strength();}else if(h.color()==color)strength=(int)Math.min(Integer.MAX_VALUE,(long)strength+h.strength());}
  return color==6?null:new Combined(color,strength);
 }
 public static void update(Level l){
  if (!l.isClientSide && l.getGameTime()%5==0) refresh(l);
 }

 /** Machines must not process an old beam between a geometry change and the next visual update. */
 public static void refresh(Level level) {
    if (!level.isClientSide && !OpticalQueryCache.frame(level).spectrumReady) recalculate(level);
 }
 private record Center(WaveCenterEntity host, WaveCenterStructure.Ports ports) {}

 private static Direction output(PhotosensitivePortEntity port, boolean rear) {
    var front=port.getBlockState().getValue(PhotosensitivePortBlock.FACING);
    return rear ? front : front.getOpposite();
 }

 public static void recalculate(Level l) {
    if (l.isClientSide) return;
    var frame=OpticalQueryCache.frame(l);
    var loaded = LOADED.get(l);
    if (loaded == null || loaded.isEmpty()) { frame.spectrumReady=true; return; }
    var ports = new TreeMap<BlockPos,PhotosensitivePortEntity>(Comparator.comparingLong(BlockPos::asLong));
    var singles = new HashMap<BlockPos,WaveCenterEntity>();
    var outputs = new HashMap<BlockPos,List<PrismSpectrum.Segment>>();
    var lasers = new HashMap<BlockPos,LaserReceiverEntity>();
    var inputs = new HashMap<BlockPos,List<PrismSpectrum.Hit>>();
    var prisms = new ArrayList<PrismBlockEntity>();
    var candidates = new ArrayList<Center>();
    for (var p : List.copyOf(loaded)) {
        frame.watch(p,0);
        if (!l.hasChunkAt(p)) continue;
        var entity = l.getBlockEntity(p);
        if (entity == null || entity.isRemoved()) continue;
        if (entity instanceof WaveCenterEntity host) {
            frame.watch(p,6);
            host.reset();
            singles.put(p,host);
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
    candidates.sort(Comparator.comparingLong(c -> c.host().getBlockPos().asLong()));
    for (var center : candidates) {
        var shape = center.ports();
        if (!ports.containsKey(shape.rear()) || !ports.keySet().containsAll(shape.inputs())
                || claimed.contains(shape.rear()) || !Collections.disjoint(claimed,shape.inputs())) continue;
        singles.remove(center.host().getBlockPos());
        center.host().beams(List.of());
        claimed.addAll(shape.inputs());
        claimed.add(shape.rear());
        for (var p : shape.inputs()) receivers.put(p,shape.rear());
        rears.put(shape.rear(),center);
        inputs.remove(shape.rear());
    }
    for (var p : singles.keySet()) {
        inputs.put(p,new ArrayList<>());
        outputs.put(p,List.of());
    }
    inputs.forEach((p,hits) -> hits.addAll(LensBeam.receiverWhiteHits(l,p)));
    for (var prism : prisms) {
        var path = PrismSpectrum.tracePath(l,prism.getBlockPos());
        prism.beams(path.beams());
        for (var hit : path.hits()) {
            if (inputs.containsKey(hit.port())) inputs.get(hit.port()).add(hit);
        }
    }

    // With neither a live source nor a center reporting loop status there is no
    // reason to trace outgoing lines for an entire network of dark ports.
    if (rears.isEmpty() && inputs.values().stream().allMatch(List::isEmpty)) {
        ports.values().forEach(port -> {
            port.beams(List.of());
            port.received(null);
        });
        singles.values().forEach(host -> host.beams(List.of()));
        lasers.values().forEach(laser -> laser.received(null));
        frame.spectrumReady=true;
        return;
    }

    // Each node emits in at most one direction. Only a selected face can feed a
    // standalone converter. Monitoring another face must never create a feedback edge.
    var edges = new HashMap<BlockPos,BlockPos>();
    var degree = new HashMap<BlockPos,Integer>();
    var nodes = new ArrayList<>(ports.keySet());
    nodes.addAll(singles.keySet());
    var directions = new HashMap<BlockPos,Direction>();
    for (var p : nodes) {
        degree.put(p,0);
        var single = singles.get(p);
        if (single!=null) {
            if (single.inputFace()!=null && single.color()>=0)
                directions.put(p,single.inputFace().getOpposite());
        } else if (ports.get(p).getBlockState().getValue(PhotosensitivePortBlock.MODE)
                ==PhotosensitivePortBlock.Mode.PHOTOSENSITIVE) {
            directions.put(p,output(ports.get(p),rears.containsKey(p)));
        }
    }
    // Every active node can contribute at most three fresh white inputs (only one
    // for a single unit). Prisms can additionally supply five independent bands.
    int reach=(int)Math.min(Integer.MAX_VALUE,LensBeam.INITIAL_STRENGTH*(5L*prisms.size()+3L*directions.size()));
    for (var entry : directions.entrySet()) {
        var p = entry.getKey();
        BlockPos target = receivers.get(p);
        if (target == null) {
            var endpoint=PrismSpectrum.destination(l,p,entry.getValue(),!rears.containsKey(p),reach);
            if (endpoint==null || !degree.containsKey(endpoint.pos()) || rears.containsKey(endpoint.pos())) continue;
            target=endpoint.pos();
            var single=singles.get(target);
            if (single!=null && single.inputFace()!=endpoint.face()) continue;
        }
        edges.put(p,target);
        degree.merge(target,1,Integer::sum);
    }

    var queue = new ArrayDeque<BlockPos>();
    for (var p : nodes) if (degree.get(p)==0) queue.add(p);
    while (!queue.isEmpty()) {
        var p = queue.remove();
        var single = singles.get(p);
        var center = rears.get(p);
        Combined combined = null;
        if (single!=null) {
            combined = single.convert(inputs.get(p),false);
        } else if (!receivers.containsKey(p) && directions.containsKey(p)) {
            combined = center == null ? combine(inputs.get(p)) : center.host().measure(center.ports(),inputs,false);
        }
        if (combined != null) {
            var beam = PrismSpectrum.ray(l,p,directions.get(p),combined.color(),combined.strength(),center==null);
            outputs.put(p,beam.beams());
            for (var hit : beam.hits()) {
                if (inputs.containsKey(hit.port())) inputs.get(hit.port()).add(hit);
            }
        }
        var target = edges.get(p);
        if (target != null && degree.merge(target,-1,Integer::sum)==0) queue.add(target);
    }
    rears.forEach((p,center) -> {
        if (degree.get(p)>0) center.host().measure(center.ports(),inputs,true);
    });
    singles.forEach((p,host) -> {
        if (degree.get(p)>0) host.convert(inputs.get(p),true);
        else host.recordInputs(inputs.get(p));
        host.beams(outputs.get(p));
    });
    ports.forEach((p,port) -> {
        port.beams(outputs.get(p));
        port.received(rears.containsKey(p) ? null : combine(inputs.get(p)));
    });
    lasers.forEach((p,laser) -> laser.received(combine(inputs.get(p))));
    frame.spectrumReady=true;
 }
 private SpectrumNetwork(){}
}
