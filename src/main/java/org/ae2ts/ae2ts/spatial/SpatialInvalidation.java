package org.ae2ts.ae2ts.spatial;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

@EventBusSubscriber(modid=org.ae2ts.ae2ts.Ae2ts.MOD_ID)
public final class SpatialInvalidation {
    private static final Map<Level,Set<SpatialCraftingEngine>> ENGINES=new WeakHashMap<>();
    public static void register(SpatialCraftingEngine engine){ENGINES.computeIfAbsent(engine.host().getLevel(),l->Collections.newSetFromMap(new WeakHashMap<>())).add(engine);}
    public static void remove(SpatialCraftingEngine engine){var set=ENGINES.get(engine.host().getLevel());if(set!=null)set.remove(engine);}
    public static boolean preventsMonsterSpawn(Level level,BlockPos pos){
        var engines=ENGINES.get(level);if(engines==null)return false;
        for(var engine:engines){
            var host=engine.host();var origin=host.getBlockPos();
            if(!host.isRemoved()&&pos.getX()>=origin.getX()+SpatialStructure.MIN_OFFSET-10&&pos.getX()<=origin.getX()+SpatialStructure.MAX_OFFSET+10
                    &&pos.getY()>=origin.getY()+SpatialStructure.MIN_OFFSET-10&&pos.getY()<=origin.getY()+SpatialStructure.MAX_OFFSET+10
                    &&pos.getZ()>=origin.getZ()+SpatialStructure.MIN_Z-10&&pos.getZ()<=origin.getZ()+SpatialStructure.MAX_Z+10
                    &&engine.formed()&&SpatialStructure.loaded(level,origin))return true;
        }
        return false;
    }
    public static void changed(Level level,BlockPos pos){
        if(level.isClientSide)return;
        var set=ENGINES.get(level);if(set==null)return;
        for(var engine:set){
            var offset=pos.subtract(engine.host().getBlockPos());
            if(SpatialStructure.withinBounds(offset)
                    && SpatialStructure.relevant(offset))engine.invalidate();
        }
    }
    @SubscribeEvent public static void chunkLoaded(ChunkEvent.Load event){chunkChanged(event);}
    @SubscribeEvent public static void chunkUnloaded(ChunkEvent.Unload event){chunkChanged(event);}
    private static void chunkChanged(ChunkEvent event){
        if(!(event.getLevel() instanceof Level level)||level.isClientSide)return;
        var set=ENGINES.get(level);if(set==null)return;
        var chunk=event.getChunk().getPos();
        for(var engine:set){var origin=engine.host().getBlockPos();
            if(chunk.x>=((origin.getX()+SpatialStructure.MIN_OFFSET)>>4)&&chunk.x<=((origin.getX()+SpatialStructure.MAX_OFFSET)>>4)&&chunk.z>=((origin.getZ()+SpatialStructure.MIN_Z)>>4)&&chunk.z<=((origin.getZ()+SpatialStructure.MAX_Z)>>4))engine.invalidate();
        }
    }
    private SpatialInvalidation(){}
}

