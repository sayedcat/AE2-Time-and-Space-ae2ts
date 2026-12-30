package org.ae2ts.ae2ts.lens;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.block.ShimmeringSupportBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public final class LensBeam {
    public static final int INITIAL_STRENGTH=16;
    public static final int RANGE=INITIAL_STRENGTH;
    public static int attenuate(int strength,int distance){return Math.max(0,strength-Math.max(0,distance));}
    private LensBeam() {}
    public static boolean empty(Level l,BlockPos p) {
        return empty(l.getBlockState(p));
    }
    private static boolean empty(BlockState s){return s.isAir()||s.is(LensRegistration.LIGHT.get());}
    public static int incoming(Level l,BlockPos p) {
        int result=0;
        for(var direction:Direction.values())result=Math.max(result,emitted(l,p,direction));
        return result;
    }
    public static boolean lens(BlockState s){return s.is(LensRegistration.LENS.get())||s.is(LensRegistration.SHIMMERING.get());}
    public static Direction output(BlockState s){return s.is(LensRegistration.SHIMMERING.get())?s.getValue(GravitationalLensBlock.FACING):Direction.DOWN;}
    public static net.minecraft.world.phys.Vec3 normal(BlockState s){
        return net.minecraft.world.phys.Vec3.atLowerCornerOf(output(s).getNormal()).add(0,1,0).normalize();
    }
    public static net.minecraft.world.phys.Vec3 reflect(net.minecraft.world.phys.Vec3 incident,net.minecraft.world.phys.Vec3 normal){
        return incident.subtract(normal.scale(2*incident.dot(normal)));
    }
    public static Direction redirect(BlockState s,Direction incident){
        if(!s.is(LensRegistration.SHIMMERING.get()))return incident==Direction.DOWN?Direction.DOWN:null;
        var facing=output(s);
        if(incident==Direction.DOWN)return facing;
        if(incident==Direction.UP)return facing.getOpposite();
        if(incident==facing)return Direction.DOWN;
        if(incident==facing.getOpposite())return Direction.UP;
        return null; // Along the hinge: parallel to the mirror plane.
    }
    public static Direction incidentFor(BlockState s,Direction outgoing){
        return redirect(s,outgoing); // Specular reflection is its own inverse.
    }
    public static int emitted(Level l,BlockPos p,Direction outgoing){return emitted(l,p,outgoing,INITIAL_STRENGTH);}
    public static boolean post(BlockState s){return s.is(ShimmeringSupportRegistration.BLOCK.get());}
    public static BlockPos partner(BlockPos p,BlockState s){return p.relative(Direction.get(Direction.AxisDirection.POSITIVE,s.getValue(GravitationalLensBlock.AXIS)));}
    public static boolean pass(Level l,BlockPos p,BlockState source){
        var s=l.getBlockState(p);
        if(!source.getValue(GravitationalLensBlock.MOUNTED))return empty(s);
        var q=partner(p,source);if(!l.hasChunkAt(q))return false;
        var other=l.getBlockState(q);
        return (empty(s)||post(s))&&(empty(other)||post(other));
    }
    public static boolean sameLens(BlockState a,BlockState b){return lens(b)
            && a.getValue(GravitationalLensBlock.MOUNTED)==b.getValue(GravitationalLensBlock.MOUNTED)
            && (!a.getValue(GravitationalLensBlock.MOUNTED)||a.getValue(GravitationalLensBlock.AXIS)==b.getValue(GravitationalLensBlock.AXIS));}
    public static void illuminate(Level l,BlockPos p,int n){
        n=Math.clamp(n,0,15);
        var s=l.getBlockState(p);
        if(post(s)){
            if(s.getValue(ShimmeringSupportBlock.LIGHT)!=n)l.setBlock(p,s.setValue(ShimmeringSupportBlock.LIGHT,n),3);
            if(n>0)l.scheduleTick(p,s.getBlock(),5);
        }else if(empty(l,p)){
            var next=n>0?LensRegistration.LIGHT.get().defaultBlockState().setValue(GravitationalLensBlock.LIGHT,n):Blocks.AIR.defaultBlockState();
            if(!s.equals(next))l.setBlock(p,next,3);
        }
    }
    private static int emitted(Level l,BlockPos p,Direction outgoing,int budget) {
        if(budget<=0 || !l.isInWorldBounds(p) || !l.hasChunkAt(p))return 0;
        var frame=OpticalQueryCache.frame(l);int cached=frame.emitted(p,outgoing,budget);
        if(cached>=0)return cached;
        frame.watch(p,RANGE+1);
        int result=computeEmitted(l,p,outgoing,budget);
        frame.emitted(p,outgoing,budget,result);return result;
    }
    private static int computeEmitted(Level l,BlockPos p,Direction outgoing,int budget) {
        var source=l.getBlockState(p);
        if(!lens(source)||!source.canSurvive(l,p))return 0;
        var incident=incidentFor(source,outgoing);if(incident==null)return 0;
        boolean sun=l.dimensionType().hasSkyLight()&&l.isDay();
        if(sun&&source.is(LensRegistration.LENS.get())&&outgoing==Direction.DOWN){
            if(source.getValue(GravitationalLensBlock.MOUNTED)){
                var end=partner(p,source);if(!l.hasChunkAt(end))return 0;
                int top=Math.max(l.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ()),l.getHeight(Heightmap.Types.WORLD_SURFACE,end.getX(),end.getZ()));
                boolean open=true;
                for(int y=p.getY()+1;y<top;y++)if(!pass(l,new BlockPos(p.getX(),y,p.getZ()),source)){open=false;break;}
                if(open)return INITIAL_STRENGTH;
            }else {
                int top=l.getHeight(Heightmap.Types.WORLD_SURFACE,p.getX(),p.getZ());boolean open=true;
                for(int y=p.getY()+1;y<top;y++)if(!empty(l,new BlockPos(p.getX(),y,p.getZ()))){open=false;break;}
                if(open)return INITIAL_STRENGTH;
            }
        }
        int received=org.ae2ts.ae2ts.dimension.CollapseLight.at(l,p,source,incident);
        // Reflection is reversible. Search backwards along the one physical input for this output.
        // Each edge consumes budget, so opposed mirrors can never create a source or sustain a loop.
        for(int d=1;d<=Math.min(RANGE,budget);d++){
            var q=p.relative(incident.getOpposite(),d);if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))break;
            var state=l.getBlockState(q);
            if(sameLens(source,state)){
                received=Math.max(received,attenuate(emitted(l,q,incident,budget-d),d));break;
            }
            if(!pass(l,q,source))break;
        }
        return Math.max(0,received);
    }
    public static int lightAt(Level l,BlockPos p) {
        if(!l.isInWorldBounds(p)||!l.hasChunkAt(p))return 0;
        var frame=OpticalQueryCache.frame(l);int cached=frame.light(p,false);if(cached>=0)return cached;
        frame.watch(p,RANGE+1);
        int result=org.ae2ts.ae2ts.dimension.CollapseLight.at(l,p,null);
        for(var direction:Direction.values()){
            result=Math.max(result,pathLight(l,p,direction,null));
            for(var offset:new Direction[]{Direction.WEST,Direction.NORTH}){
                var q=p.relative(offset);if(l.hasChunkAt(q))result=Math.max(result,pathLight(l,q,direction,offset.getAxis()));
            }
        }
        frame.light(p,false,result);return result;
    }
    public static int receiverLightAt(Level l,BlockPos p){
        if(!l.isInWorldBounds(p)||!l.hasChunkAt(p))return 0;
        var frame=OpticalQueryCache.frame(l);int cached=frame.light(p,true);if(cached>=0)return cached;
        frame.watch(p,RANGE+1);
        int result=org.ae2ts.ae2ts.dimension.CollapseLight.receiverAt(l,p);
        for(var direction:Direction.values()){
            result=Math.max(result,receiverPath(l,p,direction,null));
            for(var offset:new Direction[]{Direction.WEST,Direction.NORTH})
                result=Math.max(result,receiverPath(l,p.relative(offset),direction,offset.getAxis()));
        }
        frame.light(p,true,result);return result;
    }
    /** Real lens-beam strength at an opaque receiver, respecting its input faces. */
    public static int receiverStrength(Level level,BlockPos pos){
        if(!level.isInWorldBounds(pos)||!level.hasChunkAt(pos))return 0;
        var state=level.getBlockState(pos);int strength=0;
        for(var direction:Direction.values())if(PrismSpectrum.accepts(state,direction.getOpposite())){
            strength=Math.max(strength,receiverPath(level,pos,direction,null));
            for(var offset:new Direction[]{Direction.WEST,Direction.NORTH})
                strength=Math.max(strength,receiverPath(level,pos.relative(offset),direction,offset.getAxis()));
        }
        return strength;
    }
    /** Count one physical beam bundle per incoming face, not its decorative strands. */
    public static java.util.List<PrismSpectrum.Hit> receiverWhiteHits(Level level,BlockPos pos){
        var hits=new java.util.ArrayList<PrismSpectrum.Hit>();
        if(!level.isInWorldBounds(pos)||!level.hasChunkAt(pos))return hits;
        var state=level.getBlockState(pos);
        for(var direction:Direction.values())if(PrismSpectrum.accepts(state,direction.getOpposite())){
            int strength=receiverPath(level,pos,direction,null);
            for(var offset:new Direction[]{Direction.WEST,Direction.NORTH})
                strength=Math.max(strength,receiverPath(level,pos.relative(offset),direction,offset.getAxis()));
            if(strength>0)hits.add(new PrismSpectrum.Hit(pos,direction.getOpposite(),PrismSpectrum.WHITE,strength));
        }
        return java.util.List.copyOf(hits);
    }
    private static int receiverPath(Level l,BlockPos p,Direction direction,Direction.Axis partnerAxis){
        for(int d=1;d<=RANGE;d++){
            var q=p.relative(direction.getOpposite(),d);if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))return 0;
            var s=l.getBlockState(q);
            if(lens(s)){
                if(partnerAxis!=null&&(!s.getValue(GravitationalLensBlock.MOUNTED)||s.getValue(GravitationalLensBlock.AXIS)!=partnerAxis))return 0;
                for(int i=1;i<d;i++)if(!pass(l,q.relative(direction,i),s))return 0;
                return attenuate(emitted(l,q,direction),d);
            }
            if(!empty(l,q)&&!post(s))return 0;
        }
        return 0;
    }
    private static int pathLight(Level l,BlockPos p,Direction direction,Direction.Axis partnerAxis){
        for(int d=1;d<=RANGE;d++){
            var q=p.relative(direction.getOpposite(),d);if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))return 0;
            var s=l.getBlockState(q);
            if(lens(s)){
                if(partnerAxis!=null&&(!s.getValue(GravitationalLensBlock.MOUNTED)||s.getValue(GravitationalLensBlock.AXIS)!=partnerAxis))return 0;
                for(int i=1;i<=d;i++)if(!pass(l,q.relative(direction,i),s))return 0;
                return attenuate(emitted(l,q,direction),d);
            }
            if(!empty(l,q)&&!post(s))return 0;
        }
        return 0;
    }
    public static void clearBelow(Level l,BlockPos p) {
        for(int d=1;d<=RANGE;d++) {
            var q=p.below(d);if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))break;
            if(l.getBlockState(q).is(LensRegistration.LIGHT.get()) && lightAt(l,q)==0)l.setBlock(q,Blocks.AIR.defaultBlockState(),3);
        }
    }
    public static void clearOutput(Level l,BlockPos p,BlockState source){
        for(var direction:Direction.values())for(int d=1;d<=RANGE;d++){
            var q=p.relative(direction,d);if(!l.isInWorldBounds(q)||!l.hasChunkAt(q))break;
            clearCell(l,q);
            if(source.getValue(GravitationalLensBlock.MOUNTED)){
                var other=partner(q,source);if(l.hasChunkAt(other))clearCell(l,other);
            }
        }
    }
    private static void clearCell(Level l,BlockPos p){
        var s=l.getBlockState(p);if(s.is(LensRegistration.LIGHT.get())||post(s))illuminate(l,p,lightAt(l,p));
    }
}
