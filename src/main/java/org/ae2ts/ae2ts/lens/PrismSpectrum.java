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
    public static Input input(Level level,BlockPos prism){
        var state=level.getBlockState(prism);if(!(state.getBlock() instanceof TriangularPrismBlock))return null;
        // The prism's horizontal facing selects the outgoing direction; source is behind it.
        var direction=state.getValue(TriangularPrismBlock.FACING);
        for(int d=1;d<=LensBeam.RANGE;d++){
            var q=prism.relative(direction.getOpposite(),d);if(!level.isInWorldBounds(q)||!level.hasChunkAt(q))return null;
            var s=level.getBlockState(q);
            if(LensBeam.lens(s)){
                int power=LensBeam.emitted(level,q,direction);
                for(int n=1;n<d;n++)if(!LensBeam.pass(level,q.relative(direction,n),s))return null;
                return power>d?new Input(direction,power):null;
            }
            if(!s.isAir()&&!s.is(LensRegistration.LIGHT.get())&&!LensBeam.post(s))return null;
        }
        return null;
    }
    public static List<Segment> trace(Level level,BlockPos prism){
        var input=input(level,prism);return input==null?List.of():trace(level,prism,input);
    }
    public static List<Segment> trace(Level level,BlockPos prism,Input input){
        var result=new ArrayList<Segment>();
        for(int color=0;color<5;color++){
            var direction=input.direction();int strength=input.strength();
            var start=Vec3.atCenterOf(prism);
            // Short dispersion region opens into five different block rows, red highest.
            var lane=prism.relative(direction,2).above(2-color);
            var end=Vec3.atCenterOf(lane);
            var seen=new HashSet<BlockPos>();seen.add(prism);
            var previous=start;boolean stopped=false;
            int samples=(int)Math.ceil(start.distanceTo(end)*40);
            for(int i=1;i<=samples;i++){
                var point=start.lerp(end,(double)i/samples);var cell=BlockPos.containing(point);
                if(seen.add(cell)){
                    if(--strength<=0||!open(level,cell)){result.add(new Segment(start,previous,color,Math.max(1,strength)));stopped=true;break;}
                }
                previous=point;
            }
            if(stopped)continue;
            result.add(new Segment(start,end,color,strength));
            result.addAll(ray(level,lane,direction,color,strength).beams());
        }
        return List.copyOf(result);
    }
    public static Path ray(Level level,BlockPos origin,Direction direction,int color,int strength){
        return ray(level,origin,direction,color,strength,true);
    }
    static Path ray(Level level,BlockPos origin,Direction direction,int color,int strength,boolean reflect){
            var result=new ArrayList<Segment>();var hits=new ArrayList<Hit>();
            var at=origin;var from=Vec3.atCenterOf(origin);
            var visited=new HashSet<String>();
            while(strength>1&&visited.add(at.asLong()+":"+direction.ordinal())){
                var next=at.relative(direction);strength--;
                if(!level.isInWorldBounds(next)||!level.hasChunkAt(next))break;
                var state=level.getBlockState(next);
                if(state.getBlock() instanceof org.ae2ts.ae2ts.block.PhotosensitivePortBlock||state.getBlock() instanceof org.ae2ts.ae2ts.block.LaserEmitterBlock){
                    var face=direction.getOpposite();
                    if(accepts(state,face))hits.add(new Hit(next.immutable(),face,color,strength));
                    result.add(new Segment(from,Vec3.atCenterOf(next).subtract(Vec3.atLowerCornerOf(direction.getNormal()).scale(.501)),color,strength));break;
                }
                if(LensBeam.lens(state)){
                    var redirected=reflect&&state.canSurvive(level,next)?LensBeam.redirect(state,direction):null;
                    var to=Vec3.atCenterOf(next);
                    result.add(new Segment(from,to,color,strength));
                    if(redirected==null)break;
                    at=next;from=to;direction=redirected;continue;
                }
                if(!open(level,next)){
                    result.add(new Segment(from,Vec3.atCenterOf(next).subtract(Vec3.atLowerCornerOf(direction.getNormal()).scale(.501)),color,strength));break;
                }
                var to=Vec3.atCenterOf(next);result.add(new Segment(from,to,color,strength));at=next;from=to;
            }
        return new Path(List.copyOf(result),List.copyOf(hits));
    }
    public static boolean accepts(BlockState state,Direction face){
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
            var dir=Direction.getNearest(delta.x,delta.y,delta.z);
            if(Math.abs(delta.normalize().dot(Vec3.atLowerCornerOf(dir.getNormal())))<.999)continue;
            var pos=BlockPos.containing(beam.to().add(Vec3.atLowerCornerOf(dir.getNormal()).scale(.01)));
            if(level.hasChunkAt(pos)&&accepts(level.getBlockState(pos),dir.getOpposite()))hits.add(new Hit(pos,dir.getOpposite(),beam.color(),beam.strength()));
        }
        return List.copyOf(hits);
    }
    private static boolean open(Level level,BlockPos pos){
        if(!level.isInWorldBounds(pos)||!level.hasChunkAt(pos))return false;
        var s=level.getBlockState(pos);return s.isAir()||s.is(LensRegistration.LIGHT.get());
    }
    private PrismSpectrum(){}
}
