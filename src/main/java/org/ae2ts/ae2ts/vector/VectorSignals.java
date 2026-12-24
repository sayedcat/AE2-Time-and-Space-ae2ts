package org.ae2ts.ae2ts.vector;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

@EventBusSubscriber(modid="ae2ts")
public final class VectorSignals {
    private record Power(int redstone,int light) {
        static final Power ZERO=new Power(0,0);
        Power max(Power other){return new Power(Math.max(redstone,other.redstone),Math.max(light,other.light));}
    }
    private static final class State {
        final Set<TimeTechInterfaceBlockEntity> hosts=Collections.newSetFromMap(new IdentityHashMap<>());
        volatile Map<BlockPos,Power> outputs=Map.of();
    }
    private static final Map<Level,State> LEVELS=Collections.synchronizedMap(new WeakHashMap<>());
    private static State state(Level level){return LEVELS.computeIfAbsent(level,k->new State());}
    public static void add(TimeTechInterfaceBlockEntity host){if(host.getLevel() instanceof ServerLevel level)state(level).hosts.add(host);}
    public static void remove(TimeTechInterfaceBlockEntity host){
        host.airBridge().clear(host);
        if(host.getLevel() instanceof ServerLevel level){var state=LEVELS.get(level);if(state!=null){state.hosts.remove(host);refresh(level,state);}}
    }
    public static int redstone(BlockGetter getter,BlockPos pos){var s=getter instanceof Level level?LEVELS.get(level):null;return s==null?0:s.outputs.getOrDefault(pos,Power.ZERO).redstone();}
    public static int light(BlockGetter getter,BlockPos pos){var s=getter instanceof Level level?LEVELS.get(level):null;return s==null?0:s.outputs.getOrDefault(pos,Power.ZERO).light();}
    @SubscribeEvent public static void tick(LevelTickEvent.Post event){if(event.getLevel() instanceof ServerLevel level){var state=LEVELS.get(level);if(state!=null){
        for(var host:List.copyOf(state.hosts))if(!host.isRemoved()&&level.hasChunkAt(host.getBlockPos())&&level.getBlockEntity(host.getBlockPos())==host){host.energyBridge().tick(host);host.airBridge().tick(host);}
        refresh(level,state);
    }else {VectorKinetics.refresh(level,List.of());VectorChannels.refresh(level,List.of());}}}
    @SubscribeEvent public static void unload(LevelEvent.Unload event){LEVELS.remove(event.getLevel());if(event.getLevel() instanceof ServerLevel level){VectorChannels.unload(level);VectorKinetics.unload(level);VectorAirBridge.unload(level);}}
    private static void refresh(ServerLevel level,State state){
        VectorChannels.refresh(level,List.copyOf(state.hosts));
        VectorKinetics.refresh(level,List.copyOf(state.hosts));
        var next=new HashMap<BlockPos,Power>();
        for(var host:List.copyOf(state.hosts)){
            if(host.isRemoved()||!level.hasChunkAt(host.getBlockPos())||level.getBlockEntity(host.getBlockPos())!=host||host.getMainNode().isActive())continue;
            Power power=Power.ZERO;
            var links=host.vectorConnections();
            for(var port:links.ports()){
                var settings=links.settings(port);
                if(!port.connected()||!settings.inputEnabled()||settings.input()==VectorResourceMode.REJECT||!level.hasChunkAt(port.target()))continue;
                var block=level.getBlockState(port.target());
                // Read native source emission, not ambient/relayed power; loops cannot latch themselves on.
                int redstone=block.getSignal(level,port.target(),port.targetFace().getOpposite());
                int light=block.getLightEmission(level,port.target());
                power=power.max(new Power(Math.clamp(redstone,0,15),Math.clamp(light,0,15)));
            }
            if(power.equals(Power.ZERO))continue;
            for(var port:links.ports()){
                var settings=links.settings(port);
                if(port.connected()&&settings.outputEnabled()&&settings.output().outputsResources()&&level.hasChunkAt(port.target())&&!level.getBlockState(port.target()).isAir())
                    next.merge(port.target(),power,Power::max);
            }
        }
        var changed=new HashSet<BlockPos>(state.outputs.keySet());changed.addAll(next.keySet());
        changed.removeIf(pos->Objects.equals(state.outputs.get(pos),next.get(pos)));
        state.outputs=Map.copyOf(next);
        for(var pos:changed){
            if(!level.hasChunkAt(pos))continue;
            level.getChunkSource().getLightEngine().checkBlock(pos);
            level.neighborChanged(pos,Blocks.REDSTONE_BLOCK,pos);
            level.updateNeighborsAt(pos,Blocks.REDSTONE_BLOCK);
        }
    }
    private VectorSignals(){}
}
