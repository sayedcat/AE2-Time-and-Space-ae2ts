package org.ae2ts.ae2ts.dimension;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalBlockEntity;
import org.ae2ts.ae2ts.lens.*;

@EventBusSubscriber(modid="ae2ts")
public final class CollapseLight {
    public static final int APPROACH=50, POST_ORIGIN_RANGE=15;
    public record Ray(Direction direction,int brightness,int axis) {
        public BlockPos focus(){return direction.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO;}
        public BlockPos origin(){return focus().relative(direction.getOpposite(),APPROACH);}
        public BlockState shape(){return LensRegistration.LENS.get().defaultBlockState()
                .setValue(GravitationalLensBlock.MOUNTED,axis>=0)
                .setValue(GravitationalLensBlock.AXIS,axis==2?Direction.Axis.Z:Direction.Axis.X);}
    }
    private static final class Loaded {
        final Set<BlockPos> fields=new HashSet<>(),lenses=new HashSet<>();
        List<Ray> rays=List.of();
    }
    private static final Map<Level,Loaded> LOADED=Collections.synchronizedMap(new WeakHashMap<>());
    private static List<Map.Entry<Level,Loaded>> snapshot(){synchronized(LOADED){return new ArrayList<>(LOADED.entrySet());}}
    private static Loaded state(Level l){return LOADED.computeIfAbsent(l,k->new Loaded());}
    public static void lens(Level l,BlockPos p,boolean add){if(l.isClientSide)return;if(add)state(l).lenses.add(p.immutable());else state(l).lenses.remove(p);}
    public static void field(Level l,BlockPos p,boolean add){if(l.isClientSide)return;if(add)state(l).fields.add(p.immutable());else state(l).fields.remove(p);}
    public static List<Ray> rays(Level l){var s=LOADED.get(l);return s==null?List.of():s.rays;}
    public static void clientRays(Level l,List<Ray> rays){var next=List.copyOf(rays);if(!rays(l).equals(next)){state(l).rays=next;OpticalQueryCache.invalidate(l);}}
    public static double intersection(Vec3 start,Direction direction,Vec3 center,double radius){
        var delta=start.subtract(center);var axis=Vec3.atLowerCornerOf(direction.getNormal());
        double b=delta.dot(axis),disc=b*b-delta.lengthSqr()+radius*radius;
        if(disc<0||delta.lengthSqr()<=radius*radius)return -1;
        double t=-b-Math.sqrt(disc);return t>=0&&t<=LensBeam.RANGE?t:-1;
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event){
        var server=event.getServer();if(server.getTickCount()%5!=0)return;
        var destination=server.getLevel(TimeCollapseDimension.KEY);if(destination==null)return;
        Map<String,Ray> merged=new TreeMap<>();
        for(var entry:snapshot()){
            if(!(entry.getKey() instanceof ServerLevel level)||level.getServer()!=server||level==destination)continue;
            var loaded=entry.getValue();Map<BlockPos,Boolean> excited=new HashMap<>();
            Map<Long,List<TimeCollapsePortalBlockEntity>> fieldChunks=new HashMap<>();
            for(var p:loaded.fields)if(level.hasChunkAt(p)&&level.getBlockEntity(p) instanceof TimeCollapsePortalBlockEntity f&&f.isFormed()){
                fieldChunks.computeIfAbsent(ChunkPos.asLong(p),key->new ArrayList<>()).add(f);excited.put(p,false);
            }
            if(fieldChunks.isEmpty())continue;
            for(var p:loaded.lenses){
                List<TimeCollapsePortalBlockEntity> fields=new ArrayList<>();
                // A finite beam can reach only nearby sphere centres. Avoid lenses x all fields.
                for(int x=(p.getX()-LensBeam.RANGE-5)>>4;x<=(p.getX()+LensBeam.RANGE+5)>>4;x++)for(int z=(p.getZ()-LensBeam.RANGE-5)>>4;z<=(p.getZ()+LensBeam.RANGE+5)>>4;z++){
                    var candidates=fieldChunks.get(ChunkPos.asLong(x,z));
                    if(candidates!=null)for(var f:candidates)if(f.getBlockPos().distSqr(p)<(LensBeam.RANGE+5)*(LensBeam.RANGE+5))fields.add(f);
                }
                if(fields.isEmpty())continue;
                if(!level.hasChunkAt(p))continue;var shape=level.getBlockState(p);if(!LensBeam.lens(shape))continue;
                for(var dir:Direction.values()){
                int input=LensBeam.emitted(level,p,dir);if(input<=0)continue;
                Vec3 start=Vec3.atCenterOf(p);
                int axis=-1;if(shape.getValue(GravitationalLensBlock.MOUNTED)){
                    var a=shape.getValue(GravitationalLensBlock.AXIS);axis=a==Direction.Axis.X?0:2;
                    start=start.add(a==Direction.Axis.X?.5:0,0,a==Direction.Axis.Z?.5:0);
                }
                TimeCollapsePortalBlockEntity nearest=null;double distance=Double.MAX_VALUE;
                for(var f:fields){double t=intersection(start,dir,Vec3.atCenterOf(f.getBlockPos()),TimeCollapsePortalBlockEntity.RADIUS);
                    if(t>=0&&t<distance){nearest=f;distance=t;}}
                if(nearest==null)continue;int cost=Math.max(1,(int)Math.ceil(distance));if(input<=cost)continue;
                boolean clear=true;
                for(int d=1;d<distance;d++){var q=p.relative(dir,d);
                    if(!level.hasChunkAt(q)||!LensBeam.pass(level,q,shape)){clear=false;break;}}
                if(!clear)continue;
                excited.put(nearest.getBlockPos(),true);var ray=new Ray(dir,input-cost,axis);String key=dir+":"+axis;
                merged.merge(key,ray,(a,b)->a.brightness()>=b.brightness()?a:b);
                }
            }
            for(var bucket:fieldChunks.values())for(var f:bucket)f.setExcited(excited.get(f.getBlockPos()));
        }
        List<Ray> next=List.copyOf(merged.values());boolean changed=!rays(destination).equals(next);
        state(destination).rays=next;
        if(changed)OpticalQueryCache.invalidate(destination);
        if(changed)for(var player:server.getPlayerList().getPlayers())if(player.level()==destination)CollapseLightNetwork.send(player,next);
        for(var ray:next)illuminate(destination,ray);
    }
    public static boolean clearTo(Level l,Ray ray,int distance,boolean receiver){
        var frame=OpticalQueryCache.frame(l);var blocked=frame.blocker(ray);
        if(blocked==null){
            var shape=ray.shape();blocked=APPROACH+POST_ORIGIN_RANGE;
            for(int d=0;d<APPROACH+POST_ORIGIN_RANGE;d++){
                var q=ray.origin().relative(ray.direction(),d);
                frame.watch(q,1);
                if(!l.isInWorldBounds(q)||!l.hasChunkAt(q)||!LensBeam.pass(l,q,shape)){blocked=d;break;}
            }
            frame.blocker(ray,blocked);
        }
        return receiver?blocked>=distance:blocked>distance;
    }
    private static void illuminate(ServerLevel l,Ray ray){
        var shape=ray.shape();
        if(!clearTo(l,ray,APPROACH,true))return;
        for(int d=0;d<POST_ORIGIN_RANGE;d++){
            var p=ray.focus().relative(ray.direction(),d);if(!l.hasChunkAt(p))break;
            if(!LensBeam.pass(l,p,shape)){
                LuxSeedGrowth.illuminate(l,p);
                if(ray.axis()>=0){var other=LensBeam.partner(p,shape);LuxSeedGrowth.illuminate(l,other);}
                break;
            }
            LensBeam.illuminate(l,p,LensBeam.lightAt(l,p));
            if(ray.axis()>=0){var other=LensBeam.partner(p,shape);LensBeam.illuminate(l,other,LensBeam.lightAt(l,other));}
        }
    }
    public static int at(Level l,BlockPos p,BlockState receiver){return at(l,p,receiver,null);}
    public static int receiverAt(Level l,BlockPos p){
        if(!CollapseRules.inside(l))return 0;
        int result=0;
        for(var ray:rays(l)){
            int d=distance(ray,p,true);
            if(d>=0&&clearTo(l,ray,APPROACH+d,true))result=Math.max(result,POST_ORIGIN_RANGE-d);
        }
        return result;
    }
    public static int at(Level l,BlockPos p,BlockState receiver,Direction incident){
        if(!l.dimension().equals(TimeCollapseDimension.KEY))return 0;
        int result=0;
        for(var ray:rays(l)){
            if(incident!=null&&ray.direction()!=incident)continue;
            var shape=ray.shape();int distance=distance(ray,p,receiver==null);
            if(distance<0||receiver!=null&&!LensBeam.sameLens(shape,receiver))continue;
            if(clearTo(l,ray,APPROACH+distance,receiver!=null))result=Math.max(result,POST_ORIGIN_RANGE-distance);
        }
        return result;
    }
    private static int distance(Ray ray,BlockPos p,boolean partner){
        var focus=ray.focus();var dir=ray.direction();
        int dx=p.getX()-focus.getX(),dy=p.getY()-focus.getY(),dz=p.getZ()-focus.getZ();
        int result=axialDistance(dir,dx,dy,dz);
        if(partner&&ray.axis()>=0){
            int other=axialDistance(dir,dx-(ray.axis()==0?1:0),dy,dz-(ray.axis()==2?1:0));
            if(other>=0&&(result<0||other<result))result=other;
        }
        return result;
    }
    private static int axialDistance(Direction dir,int x,int y,int z){
        int d=x*dir.getStepX()+y*dir.getStepY()+z*dir.getStepZ();
        return d>=0&&d<POST_ORIGIN_RANGE&&x==d*dir.getStepX()&&y==d*dir.getStepY()&&z==d*dir.getStepZ()?d:-1;
    }
    private CollapseLight(){}
}
