package org.ae2ts.ae2ts.cosmiceye;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

@EventBusSubscriber(modid="ae2ts")
public final class CosmicEyeInvalidation {
    private static final Map<Level,Set<CosmicEyeBlockEntity>> ACTIVE=new WeakHashMap<>();
    public static void register(CosmicEyeBlockEntity be){ACTIVE.computeIfAbsent(be.getLevel(),l->Collections.newSetFromMap(new WeakHashMap<>())).add(be);}
    public static void remove(CosmicEyeBlockEntity be){var set=ACTIVE.get(be.getLevel());if(set!=null)set.remove(be);}
    public static boolean preventsMonsterSpawn(Level level,BlockPos pos){
        var set=ACTIVE.get(level);if(set==null)return false;
        for(var be:set){
            var origin=be.getBlockPos();
            if(!be.isRemoved()&&Math.abs((long)pos.getX()-origin.getX())<=41&&Math.abs((long)pos.getZ()-origin.getZ())<=41
                    &&pos.getY()>=origin.getY()-23&&pos.getY()<=origin.getY()+43&&be.formed())return true;
        }
        return false;
    }
    public static void changed(Level level,BlockPos pos){
        if(level.isClientSide)return;var set=ACTIVE.get(level);if(set==null)return;
        for(var be:List.copyOf(set))if(!be.isRemoved()&&Math.abs(pos.getX()-be.getBlockPos().getX())<=31&&Math.abs(pos.getZ()-be.getBlockPos().getZ())<=31&&CosmicEyeStructure.contains(be.getBlockPos(),pos))be.invalidate();
    }
    @SubscribeEvent public static void load(ChunkEvent.Load e){
        if(e.getLevel() instanceof net.minecraft.server.level.ServerLevel&&e.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk){
            // Existing worlds may contain the formerly static eye without a saved entity.
            var sections=chunk.getSections();var pos=new BlockPos.MutableBlockPos();
            for(int i=0;i<sections.length;i++){
                var section=sections[i];if(!section.maybeHas(s->s.is(org.ae2ts.ae2ts.block.CosmicEyeRegistration.BLOCK.get())))continue;
                for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                    if(!section.getBlockState(x,y,z).is(org.ae2ts.ae2ts.block.CosmicEyeRegistration.BLOCK.get()))continue;
                    pos.set(chunk.getPos().getMinBlockX()+x,(chunk.getSectionYFromSectionIndex(i)<<4)+y,chunk.getPos().getMinBlockZ()+z);
                    if(chunk.getBlockEntity(pos,net.minecraft.world.level.chunk.LevelChunk.EntityCreationType.CHECK)==null){chunk.getBlockEntity(pos,net.minecraft.world.level.chunk.LevelChunk.EntityCreationType.IMMEDIATE);chunk.setUnsaved(true);}
                }
            }
        }
        chunk(e);
    }
    @SubscribeEvent public static void unload(ChunkEvent.Unload e){chunk(e);}
    private static void chunk(ChunkEvent e){if(e.getLevel() instanceof Level level&&!level.isClientSide){var set=ACTIVE.get(level);if(set!=null)for(var be:List.copyOf(set))if(Math.abs((be.getBlockPos().getX()>>4)-e.getChunk().getPos().x)<=3&&Math.abs((be.getBlockPos().getZ()>>4)-e.getChunk().getPos().z)<=3)be.invalidate();}}
    private CosmicEyeInvalidation(){}
}
