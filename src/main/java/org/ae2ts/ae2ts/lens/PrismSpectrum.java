package org.ae2ts.ae2ts.lens;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.TriangularPrismBlock;

/** Colored paths never place light blocks or feed the white-light illumination queries. */
public final class PrismSpectrum {
    public static final int WHITE=5;
    public static final int[] COLORS={0xff493e,0xffdb45,0x59e477,0x489eff,0xb76cff,0xfff3ce};
    /** Game-defined frequencies, ordered red/yellow/green/blue/violet. */
    public static final java.math.BigInteger FREQUENCY_UNIT_KHZ=java.math.BigInteger.TEN.pow(15);
    public static final java.math.BigDecimal LATTICE_H=new java.math.BigDecimal("0.01");
    /** Uses frequency in the defined 10^15 kHz game unit, rather than raw Hz. */
    public static java.math.BigDecimal latticeEnergyJ(int color,int strength){
        if(strength<0)throw new IllegalArgumentException("Negative light strength");
        return LATTICE_H.multiply(java.math.BigDecimal.valueOf(frequency(color)))
                .multiply(java.math.BigDecimal.valueOf(strength));
    }
    public static int frequency(int color){
        return switch(color){case 0->800;case 1->700;case 2->600;case 3->500;case 4->400;default->throw new IllegalArgumentException("Unknown spectrum color: "+color);};
    }
    public static java.math.BigInteger frequencyKHz(int color){return FREQUENCY_UNIT_KHZ.multiply(java.math.BigInteger.valueOf(frequency(color)));}
    public record Segment(Vec3 from,Vec3 to,int color,int strength){
        public int frequency(){return PrismSpectrum.frequency(color);}
        public java.math.BigInteger frequencyKHz(){return PrismSpectrum.frequencyKHz(color);}
        public java.math.BigDecimal latticeEnergyJ(){return PrismSpectrum.latticeEnergyJ(color,strength);}
    }
    public record Input(Direction direction,int strength){}
    public record Hit(BlockPos port,Direction face,int color,int strength){
        public java.math.BigDecimal latticeEnergyJ(){return PrismSpectrum.latticeEnergyJ(color,strength);}
    }
    public record Path(List<Segment> beams,List<Hit> hits){}
    public static Input input(Level level,BlockPos prism) {
        if (!level.isInWorldBounds(prism) || !level.hasChunkAt(prism)) return null;
        var state=level.getBlockState(prism);
        if (!(state.getBlock() instanceof TriangularPrismBlock)) return null;
        var direction=state.getValue(TriangularPrismBlock.FACING);
        // A prism inherits the last lens's power, but the incident beam must reach its back face.
        int power=LensBeam.prismPower(level,prism,direction);
        return power>0 ? new Input(direction,power) : null;
    }

    public static List<Segment> trace(Level level,BlockPos prism) {
        return tracePath(level,prism).beams();
    }

    public static Path tracePath(Level level,BlockPos prism) {
        var input=input(level,prism);
        return input==null ? new Path(List.of(),List.of()) : split(level,prism,input);
    }

    public static List<Segment> trace(Level level,BlockPos prism,Input input) {
        return split(level,prism,input).beams();
    }

    private static Path split(Level level,BlockPos prism,Input input) {
        OpticalQueryCache.frame(level).watch(prism,3);
        var trace=new Trace();
        var direction=input.direction();
        var start=Vec3.atCenterOf(prism);
        for (int color=0;color<WHITE;color++) {
            int rise=2-color;
            int strength=input.strength();
            if (rise==0) {
                walk(level,prism,direction,color,strength,true,trace);
                continue;
            }
            // Centre-to-centre over two horizontal blocks. At a corner the two
            // coordinate changes are simultaneous, so the diagonal costs one cell.
            var lane=prism.relative(direction,2).above(rise);
            var end=Vec3.atCenterOf(lane);
            boolean steep=Math.abs(rise)==2;
            var first=prism.relative(direction).above(steep ? Integer.signum(rise) : 0);
            var second=prism.relative(direction).above(Integer.signum(rise));
            if (--strength<=0) continue;
            if (!open(level,first)) {
                trace.segment(start,start.lerp(end,.2495),color,strength);
                continue;
            }
            if (!steep) {
                if (--strength<=0) {
                    trace.segment(start,start.lerp(end,.499),color,1);
                    continue;
                }
                if (!open(level,second)) {
                    trace.segment(start,start.lerp(end,.499),color,strength);
                    continue;
                }
            }
            if (--strength<=0) {
                trace.segment(start,start.lerp(end,.7495),color,1);
                continue;
            }
            if (!level.isInWorldBounds(lane) || !level.hasChunkAt(lane)) continue;
            var state=level.getBlockState(lane);
            // The lane starts here, including a mirror or receiver placed in this very cell.
            if (!LensBeam.empty(state) && !LensBeam.lens(state)) {
                trace.segment(start,face(lane,direction),color,strength);
                trace.receive(lane,state,direction,color,strength);
                continue;
            }
            trace.segment(start,end,color,strength);
            var out=LensBeam.lens(state) ? LensBeam.transmit(level,lane,state,direction) : direction;
            if (out!=null) walk(level,lane,out,color,strength,true,trace);
        }
        return trace.path();
    }

    private static final class Trace {
        final List<Segment> beams=new ArrayList<>();
        final List<Hit> hits=new ArrayList<>();
        void segment(Vec3 from,Vec3 to,int color,int strength) {
            beams.add(new Segment(from,to,color,strength));
        }
        void receive(BlockPos cell,BlockState state,Direction direction,int color,int strength) {
            var face=direction.getOpposite();
            if (accepts(state,face)) hits.add(new Hit(cell.immutable(),face,color,strength));
        }
        Path path() { return new Path(List.copyOf(beams),List.copyOf(hits)); }
    }

    private static Vec3 face(BlockPos cell,Direction direction) {
        return Vec3.atCenterOf(cell).subtract(Vec3.atLowerCornerOf(direction.getNormal()).scale(.501));
    }

    public static Path ray(Level level,BlockPos origin,Direction direction,int color,int strength) {
        return ray(level,origin,direction,color,strength,true);
    }

    static Path ray(Level level,BlockPos origin,Direction direction,int color,int strength,boolean reflect) {
        var trace=new Trace();
        walk(level,origin,direction,color,strength,reflect,trace);
        return trace.path();
    }

    record Endpoint(BlockPos pos, Direction face) {}

    /** Connectivity must include feedback paths even when their current source is dark. */
    static Endpoint destination(Level level,BlockPos origin,Direction direction,boolean reflect,int reach) {
        return walk(level,origin,direction,0,reach,reflect,null);
    }

    private record Turn(long pos,Direction incident) {}

    // Probes and real rays share the same occlusion, entry face and reflection tests.
    // A straight line cannot revisit a cell. Only mirrors need cycle tracking.
    private static Endpoint walk(Level level,BlockPos origin,Direction direction,int color,int strength,
                                 boolean reflect,Trace trace) {
        var frame=OpticalQueryCache.frame(level);
        var cursor=origin.mutable();
        Vec3 from=trace==null ? null : Vec3.atCenterOf(origin);
        Set<Turn> turns=null;
        long chunk=Long.MIN_VALUE;
        while (strength>1) {
            cursor.move(direction);
            strength--;
            if (!level.isInWorldBounds(cursor)) break;
            long nextChunk=net.minecraft.world.level.ChunkPos.asLong(cursor);
            if (nextChunk!=chunk) {
                if (!level.hasChunkAt(cursor)) break;
                frame.watch(cursor,0);
                chunk=nextChunk;
            }
            var state=level.getBlockState(cursor);
            if (LensBeam.empty(state)) {
                if (trace!=null) {
                    var to=Vec3.atCenterOf(cursor);
                    trace.segment(from,to,color,strength);
                    from=to;
                }
                continue;
            }
            if (!LensBeam.lens(state)) {
                if (trace!=null) {
                    trace.segment(from,face(cursor,direction),color,strength);
                    trace.receive(cursor,state,direction,color,strength);
                }
                var entry=direction.getOpposite();
                return trace==null && accepts(state,entry) ? new Endpoint(cursor.immutable(),entry) : null;
            }
            if (trace!=null) {
                var to=Vec3.atCenterOf(cursor);
                trace.segment(from,to,color,strength);
                from=to;
            }
            if (!reflect) break;
            frame.watch(cursor,1);
            var out=LensBeam.transmit(level,cursor,state,direction);
            if (out==null) break;
            if (turns==null) turns=new HashSet<>();
            if (!turns.add(new Turn(cursor.asLong(),direction))) break;
            direction=out;
        }
        return null;
    }
    public static boolean accepts(BlockState state,Direction face){
        if(state.getBlock() instanceof WaveCenterBlock) return true;
        if(state.getBlock() instanceof org.ae2ts.ae2ts.block.LaserEmitterBlock)
            return face==state.getValue(org.ae2ts.ae2ts.block.LaserEmitterBlock.FACING).getOpposite();
        if(!(state.getBlock() instanceof org.ae2ts.ae2ts.block.PhotosensitivePortBlock)
            ||state.getValue(org.ae2ts.ae2ts.block.PhotosensitivePortBlock.MODE)!=org.ae2ts.ae2ts.block.PhotosensitivePortBlock.Mode.PHOTOSENSITIVE)return false;
        var front=state.getValue(org.ae2ts.ae2ts.block.PhotosensitivePortBlock.FACING);
        return face!=front.getOpposite()&&(face==front||face==Direction.UP||face==Direction.DOWN);
    }
    /** Extract terminal receiver hits from the white-prism traces, whose endpoints stop at a block face. */
    public static List<Hit> hits(Level level,List<Segment> beams){
        var hits=new ArrayList<Hit>();
        for(var beam:beams){
            var delta=beam.to().subtract(beam.from());if(delta.lengthSqr()<1e-8)continue;
            var dir=delta.x==0 && delta.z==0 ? Direction.getNearest(0,delta.y,0)
                    : Direction.getNearest(delta.x,0,delta.z);
            var pos=BlockPos.containing(beam.to().add(Vec3.atLowerCornerOf(dir.getNormal()).scale(.01)));
            if(beam.to().distanceToSqr(face(pos,dir))<1e-10 && level.isInWorldBounds(pos)
                    && level.hasChunkAt(pos)&&accepts(level.getBlockState(pos),dir.getOpposite()))
                hits.add(new Hit(pos,dir.getOpposite(),beam.color(),beam.strength()));
        }
        return List.copyOf(hits);
    }
    private static boolean open(Level level,BlockPos pos){
        if(!level.isInWorldBounds(pos)||!level.hasChunkAt(pos))return false;
        return LensBeam.empty(level.getBlockState(pos));
    }
    private PrismSpectrum(){}
}
