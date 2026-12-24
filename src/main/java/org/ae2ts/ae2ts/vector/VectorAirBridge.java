package org.ae2ts.ae2ts.vector;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

public final class VectorAirBridge {
    public static boolean fuelTank(BlockEntity owner) {
        return ModList.get().isLoaded("pneumaticcraft") && Loaded.fuelTank(owner);
    }
    private long lastTick=Long.MIN_VALUE;
    private Loaded loaded;
    public static boolean connected(BlockEntity owner){
        return ModList.get().isLoaded("pneumaticcraft") && Loaded.connected(owner);
    }
    public static void unload(ServerLevel level){if(ModList.get().isLoaded("pneumaticcraft"))Loaded.ROUTES.remove(level);}
    public void clear(TimeTechInterfaceBlockEntity host){
        if(loaded!=null && host.getLevel() instanceof ServerLevel level)loaded.publish(level,host,List.of(),List.of());
    }
    public void tick(TimeTechInterfaceBlockEntity host){
        if(!ModList.get().isLoaded("pneumaticcraft") || !(host.getLevel() instanceof ServerLevel level)
                || host.isRemoved())return;
        if(host.getMainNode().isActive()){clear(host);return;}
        if(lastTick==level.getGameTime())return;
        lastTick=level.getGameTime();
        if(loaded==null)loaded=new Loaded();
        loaded.tick(level,host);
    }
    private static final class Loaded {
        private static boolean fuelTank(BlockEntity owner) {
            return owner instanceof me.desht.pneumaticcraft.common.block.entity.compressor.LiquidCompressorBlockEntity;
        }
        private record Address(BlockPos pos,Direction face){}
        private record End(VectorConnections.Port port,me.desht.pneumaticcraft.api.tileentity.IAirHandlerMachine air){}
        private record Route(java.lang.ref.WeakReference<TimeTechInterfaceBlockEntity> host,VectorConnections.Port input,VectorConnections.Port output){}
        private static final Map<net.minecraft.world.level.Level,Map<BlockPos,List<Route>>> ROUTES=new WeakHashMap<>();
        private final Set<BlockPos> published=new HashSet<>();
        private static boolean connected(BlockEntity owner){
            var level=owner.getLevel();if(level==null||level.isClientSide())return false;
            var routes=ROUTES.get(level);if(routes==null)return false;
            for(var route:routes.getOrDefault(owner.getBlockPos(),List.of())){
                var host=route.host().get();
                if(host==null || host.isRemoved() || host.getMainNode().isActive() || !level.hasChunkAt(host.getBlockPos()) || level.getBlockEntity(host.getBlockPos())!=host)continue;
                var links=host.vectorConnections();
                if(!route.input().equals(links.get(route.input().number())) || !route.output().equals(links.get(route.output().number())))continue;
                var in=links.settings(route.input());var out=links.settings(route.output());
                if(!in.inputEnabled()||in.input()==VectorResourceMode.REJECT||!out.outputEnabled()||!out.output().outputsResources())continue;
                if(!level.hasChunkAt(route.input().target())||!level.hasChunkAt(route.output().target()))continue;
                var a=level.getCapability(me.desht.pneumaticcraft.api.PNCCapabilities.AIR_HANDLER_MACHINE,route.input().target(),route.input().targetFace());
                var b=level.getCapability(me.desht.pneumaticcraft.api.PNCCapabilities.AIR_HANDLER_MACHINE,route.output().target(),route.output().targetFace());
                if(a!=null&&b!=null&&a!=b)return true;
            }
            return false;
        }
        private void publish(ServerLevel level,TimeTechInterfaceBlockEntity host,List<End> inputs,List<End> outputs){
            var routes=ROUTES.computeIfAbsent(level,k->new HashMap<>());
            for(var pos:published){var list=routes.get(pos);if(list!=null){list.removeIf(r->r.host().get()==null||r.host().get()==host);if(list.isEmpty())routes.remove(pos);}}
            published.clear();
            for(var input:inputs)for(var output:outputs){
                if(input.air()==output.air()||input.port().target().equals(output.port().target()))continue;
                var route=new Route(new java.lang.ref.WeakReference<>(host),input.port(),output.port());
                for(var pos:List.of(input.port().target(),output.port().target())){routes.computeIfAbsent(pos,k->new ArrayList<>()).add(route);published.add(pos);}
            }
        }
        private final Map<Address,BlockCapabilityCache<me.desht.pneumaticcraft.api.tileentity.IAirHandlerMachine,Direction>> caches=new LinkedHashMap<>(16,.75f,true);
        private int inputCursor,outputCursor;
        private me.desht.pneumaticcraft.api.tileentity.IAirHandlerMachine get(ServerLevel level,VectorConnections.Port port){
            var address=new Address(port.target(),port.targetFace());var cache=caches.get(address);
            if(cache==null){
                cache=BlockCapabilityCache.create(me.desht.pneumaticcraft.api.PNCCapabilities.AIR_HANDLER_MACHINE,level,address.pos(),address.face());
                caches.put(address,cache);if(caches.size()>64)caches.remove(caches.keySet().iterator().next());
            }
            return cache.getCapability();
        }
        private void tick(ServerLevel level,TimeTechInterfaceBlockEntity host){
            var inputs=new ArrayList<End>();var outputs=new ArrayList<End>();var links=host.vectorConnections();
            for(var port:links.ports()){
                if(!port.connected() || !level.hasChunkAt(port.target()) || level.getBlockState(port.target()).isAir())continue;
                var settings=links.settings(port);
                boolean in=settings.inputEnabled()&&settings.input()!=VectorResourceMode.REJECT;
                boolean out=settings.outputEnabled()&&settings.output().outputsResources();
                if(!in&&!out)continue;
                var air=get(level,port);if(air==null)continue;
                if(in)inputs.add(new End(port,air));if(out)outputs.add(new End(port,air));
            }
            publish(level,host,inputs,outputs);
            if(inputs.isEmpty()||outputs.isEmpty())return;
            int firstIn=Math.floorMod(inputCursor++,inputs.size()),firstOut=Math.floorMod(outputCursor++,outputs.size());
            for(int i=0;i<inputs.size();i++){
                var source=inputs.get((firstIn+i)%inputs.size());
                for(int j=0;j<outputs.size();j++){
                    var target=outputs.get((firstOut+j)%outputs.size());
                    if(source.air()==target.air() || source.port().target().equals(target.port().target()))continue;
                    transfer(level,source,target);
                }
            }
        }
        private static void transfer(ServerLevel level,End source,End target){
            var from=source.air();var to=target.air();
            long fv=from.getVolume(),tv=to.getVolume();if(fv<=0||tv<=0)return;
            // Same pressure equilibrium as a native tube, with long intermediates to avoid int overflow.
            long gradient=(long)from.getAir()*tv-(long)to.getAir()*fv;
            if(gradient<=0)return;
            long count=gradient/(fv+tv);
            count=Math.min(count,(long)Integer.MAX_VALUE-to.getAir());
            count=Math.min(count,(long)from.getAir()+fv); // native vacuum floor is -volume
            var sourceBE=level.getBlockEntity(source.port().target());var targetBE=level.getBlockEntity(target.port().target());
            if(sourceBE instanceof me.desht.pneumaticcraft.api.tileentity.IAirListener listener)
                count=Math.min(count,Math.max(0,listener.getMaxDispersion(from,source.port().targetFace())));
            if(targetBE instanceof me.desht.pneumaticcraft.api.tileentity.IAirListener listener)
                count=Math.min(count,Math.max(0,listener.getMaxDispersion(to,target.port().targetFace())));
            if(count<=0)return;
            int amount=(int)Math.min(Integer.MAX_VALUE,count),before=from.getAir();
            from.addAir(-amount);int taken=(int)((long)before-from.getAir());
            if(taken<=0)return;
            int old=to.getAir();to.addAir(taken);int accepted=(int)((long)to.getAir()-old);
            if(accepted<taken)from.addAir(taken-accepted);
            if(sourceBE!=null){sourceBE.setChanged();if(sourceBE instanceof me.desht.pneumaticcraft.api.tileentity.IAirListener l)l.onAirDispersion(from,source.port().targetFace(),accepted);}
            if(targetBE!=null){targetBE.setChanged();if(targetBE instanceof me.desht.pneumaticcraft.api.tileentity.IAirListener l)l.onAirDispersion(to,target.port().targetFace(),-accepted);}
        }
    }
}
