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
    static boolean empty(BlockState s){return s.isAir()||s.is(LensRegistration.LIGHT.get());}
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
    // Survival defers destruction at unloaded chunk borders. Transport must instead
    // wait for the complete mount, otherwise a missing support could pass a beam.
    private static boolean ready(Level level,BlockPos pos,BlockState state) {
        var side=Direction.get(Direction.AxisDirection.POSITIVE,state.getValue(GravitationalLensBlock.AXIS));
        return level.hasChunkAt(pos.relative(side))
                && (state.getValue(GravitationalLensBlock.MOUNTED) || level.hasChunkAt(pos.relative(side.getOpposite())))
                && state.canSurvive(level,pos);
    }

    static Direction transmit(Level level,BlockPos pos,BlockState state,Direction incident) {
        return ready(level,pos,state) ? redirect(state,incident) : null;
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
        }else if(empty(s)){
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
        if(!lens(source))return 0;
        var incident=incidentFor(source,outgoing);
        if(incident==null||!ready(l,p,source))return 0;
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
            result=Math.max(result,path(l,p,direction,null,true,false));
            if(direction.getAxis()!=Direction.Axis.X && l.hasChunkAt(p.west()))
                result=Math.max(result,path(l,p.west(),direction,Direction.Axis.X,true,false));
            if(direction.getAxis()!=Direction.Axis.Z && l.hasChunkAt(p.north()))
                result=Math.max(result,path(l,p.north(),direction,Direction.Axis.Z,true,false));
        }
        frame.light(p,false,result);return result;
    }
    public static int receiverLightAt(Level l,BlockPos p){
        if(!l.isInWorldBounds(p)||!l.hasChunkAt(p))return 0;
        var frame=OpticalQueryCache.frame(l);int cached=frame.light(p,true);if(cached>=0)return cached;
        frame.watch(p,RANGE+1);
        int result=org.ae2ts.ae2ts.dimension.CollapseLight.receiverAt(l,p);
        for(var direction:Direction.values()) result=Math.max(result,facePower(l,p,direction,false));
        frame.light(p,true,result);return result;
    }
    /** An opaque receiver takes the remaining strength, once per incoming face. */
    public static int receiverStrength(Level level,BlockPos pos) {
        int strongest=0;
        for (var hit:receiverWhiteHits(level,pos)) strongest=Math.max(strongest,hit.strength());
        return strongest;
    }

    public static java.util.List<PrismSpectrum.Hit> receiverWhiteHits(Level level,BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos)) return java.util.List.of();
        var frame=OpticalQueryCache.frame(level);
        var cached=frame.white.get(pos.asLong());
        if (cached!=null) return cached;
        frame.watch(pos,RANGE+1);
        var state=level.getBlockState(pos);
        var hits=new java.util.ArrayList<PrismSpectrum.Hit>();
        for (var direction:Direction.values()) {
            if (!PrismSpectrum.accepts(state,direction.getOpposite())) continue;
            int strength=facePower(level,pos,direction,false);
            if (strength>0) hits.add(new PrismSpectrum.Hit(pos.immutable(),direction.getOpposite(),PrismSpectrum.WHITE,strength));
        }
        var result=java.util.List.copyOf(hits);
        if (frame.white.size()<OpticalQueryCache.LIMIT) frame.white.put(pos.asLong(),result);
        return result;
    }

    static int prismPower(Level level,BlockPos pos,Direction direction) {
        OpticalQueryCache.frame(level).watch(pos,RANGE+1);
        return facePower(level,pos,direction,true);
    }

    private static int facePower(Level level,BlockPos pos,Direction direction,boolean inherit) {
        int power=path(level,pos,direction,null,false,inherit);
        // A legacy lens lies on the seam between two posts. Either half may hit the receiver.
        if (direction.getAxis()!=Direction.Axis.X)
            power=Math.max(power,path(level,pos.west(),direction,Direction.Axis.X,false,inherit));
        if (direction.getAxis()!=Direction.Axis.Z)
            power=Math.max(power,path(level,pos.north(),direction,Direction.Axis.Z,false,inherit));
        return power;
    }

    // For centred optics a reverse scan has already tested the entire path.
    // A legacy beam also has to clear the parallel column of the support pair.
    private static int path(Level level,BlockPos pos,Direction direction,Direction.Axis partnerAxis,
                            boolean illuminate,boolean inherit) {
        var cursor=pos.mutable();
        boolean crossedPost=false;
        for (int distance=1;distance<RANGE;distance++) {
            cursor.move(direction.getOpposite());
            if (!level.isInWorldBounds(cursor) || !level.hasChunkAt(cursor)) return 0;
            var state=level.getBlockState(cursor);
            if (lens(state)) {
                boolean mounted=state.getValue(GravitationalLensBlock.MOUNTED);
                if (partnerAxis!=null && (!mounted || state.getValue(GravitationalLensBlock.AXIS)!=partnerAxis)) return 0;
                if (!mounted && crossedPost) return 0;
                int power=emitted(level,cursor,direction);
                if (power<=distance) return 0;
                if (mounted) {
                    int last=illuminate ? distance : distance-1;
                    for (int i=1;i<=last;i++) if (!pass(level,cursor.relative(direction,i),state)) return 0;
                } else if (illuminate && !empty(level,pos)) return 0;
                return inherit ? power : power-distance;
            }
            if (post(state)) crossedPost=true;
            else if (!empty(state)) return 0;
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
    static void clearCell(Level l,BlockPos p){
        var s=l.getBlockState(p);if(s.is(LensRegistration.LIGHT.get())||post(s))illuminate(l,p,lightAt(l,p));
    }
}
