package org.ae2ts.ae2ts.factory;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration;

@EventBusSubscriber(modid="ae2ts")
public final class FactoryInvalidation {
    private static final Map<Level,Set<FactoryBlockEntity>> CONTROLLERS=new WeakHashMap<>();
    public static void register(FactoryBlockEntity be){CONTROLLERS.computeIfAbsent(be.getLevel(),l->Collections.newSetFromMap(new WeakHashMap<>())).add(be);}
    public static void remove(FactoryBlockEntity be){var set=CONTROLLERS.get(be.getLevel());if(set!=null)set.remove(be);}
    public static void changed(Level level,BlockPos pos){
        if(level.isClientSide)return;var set=CONTROLLERS.get(level);if(set==null)return;
        for(var be:List.copyOf(set))if(!be.isRemoved()&&FactoryStructure.contains(be.getBlockPos(),be.facing(),pos)){
            be.invalidate();be.refreshProviders();
        }
    }
    @SubscribeEvent public static void loaded(ChunkEvent.Load event){
        if(event.getLevel() instanceof ServerLevel&&event.getChunk() instanceof LevelChunk chunk)recover(chunk);
        invalidate(event);
    }
    @SubscribeEvent public static void unloaded(ChunkEvent.Unload event){invalidate(event);}
    private static void invalidate(ChunkEvent event){
        if(!(event.getLevel() instanceof Level level)||level.isClientSide)return;
        var set=CONTROLLERS.get(level);if(set==null)return;
        var chunk=event.getChunk().getPos();for(var be:List.copyOf(set)){
            var origin=be.getBlockPos();if(Math.abs((origin.getX()>>4)-chunk.x)<=1&&Math.abs((origin.getZ()>>4)-chunk.z)<=1)be.invalidate();
        }
    }
    /** Recover pre-upgrade nuclei without loading neighboring chunks. */
    public static int recover(LevelChunk chunk){
        int count=0;var sections=chunk.getSections();var pos=new BlockPos.MutableBlockPos();
        for(int i=0;i<sections.length;i++){
            var section=sections[i];if(!section.maybeHas(s->s.is(SpacetimeFactoryNucleusRegistration.BLOCK.get())))continue;
            int baseY=chunk.getSectionYFromSectionIndex(i)<<4;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                if(!section.getBlockState(x,y,z).is(SpacetimeFactoryNucleusRegistration.BLOCK.get()))continue;
                pos.set(chunk.getPos().getMinBlockX()+x,baseY+y,chunk.getPos().getMinBlockZ()+z);
                if(chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.CHECK)==null&&chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.IMMEDIATE) instanceof FactoryBlockEntity)count++;
            }
        }
        if(count>0)chunk.setUnsaved(true);return count;
    }
    private FactoryInvalidation(){}
}
