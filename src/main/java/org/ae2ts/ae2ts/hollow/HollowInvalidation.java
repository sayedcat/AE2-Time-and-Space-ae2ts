package org.ae2ts.ae2ts.hollow;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;

@EventBusSubscriber(modid="ae2ts")
public final class HollowInvalidation {
    private static final Map<Level,Set<HollowBlockEntity>> ACTIVE=new WeakHashMap<>();
    public static void register(HollowBlockEntity be){ACTIVE.computeIfAbsent(be.getLevel(),l->Collections.newSetFromMap(new WeakHashMap<>())).add(be);}
    public static void remove(HollowBlockEntity be){var set=ACTIVE.get(be.getLevel());if(set!=null)set.remove(be);}
    public static boolean preventsMonsterSpawn(Level level,BlockPos pos){
        var set=ACTIVE.get(level);if(set==null)return false;
        for(var be:set){
            if(be.isRemoved())continue;
            var a=new HollowStructure.Cell(-24,0,0,net.minecraft.world.level.block.Blocks.AIR).at(be.getBlockPos(),be.facing());
            var b=new HollowStructure.Cell(24,48,48,net.minecraft.world.level.block.Blocks.AIR).at(be.getBlockPos(),be.facing());
            if(pos.getX()>=Math.min(a.getX(),b.getX())-10&&pos.getX()<=Math.max(a.getX(),b.getX())+10
                    &&pos.getY()>=a.getY()-10&&pos.getY()<=b.getY()+10
                    &&pos.getZ()>=Math.min(a.getZ(),b.getZ())-10&&pos.getZ()<=Math.max(a.getZ(),b.getZ())+10&&be.formed())return true;
        }
        return false;
    }
    public static void changed(Level level,BlockPos pos){
        if(level.isClientSide)return;var set=ACTIVE.get(level);if(set==null)return;
        for(var be:List.copyOf(set))if(!be.isRemoved()&&HollowStructure.contains(be.getBlockPos(),be.facing(),pos)){be.invalidate();}
    }
    @SubscribeEvent public static void load(ChunkEvent.Load event){
        if(event.getLevel() instanceof ServerLevel&&event.getChunk() instanceof LevelChunk chunk)recover(chunk);
        invalidate(event);
    }
    @SubscribeEvent public static void unload(ChunkEvent.Unload event){invalidate(event);}
    private static void invalidate(ChunkEvent event){
        if(!(event.getLevel() instanceof Level level)||level.isClientSide)return;var set=ACTIVE.get(level);if(set==null)return;
        var chunk=event.getChunk().getPos();for(var be:List.copyOf(set))if(Math.abs((be.getBlockPos().getX()>>4)-chunk.x)<=4&&Math.abs((be.getBlockPos().getZ()>>4)-chunk.z)<=4)be.invalidate();
    }
    public static int recover(LevelChunk chunk){
        int count=0;var sections=chunk.getSections();var pos=new BlockPos.MutableBlockPos();
        for(int i=0;i<sections.length;i++){
            var section=sections[i];if(!section.maybeHas(s->s.is(GeometricDeconstructionCubeRegistration.BLOCK.get())))continue;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                if(!section.getBlockState(x,y,z).is(GeometricDeconstructionCubeRegistration.BLOCK.get()))continue;
                pos.set(chunk.getPos().getMinBlockX()+x,(chunk.getSectionYFromSectionIndex(i)<<4)+y,chunk.getPos().getMinBlockZ()+z);
                if(chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.CHECK)==null&&chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.IMMEDIATE) instanceof HollowBlockEntity)count++;
            }
        }
        if(count>0)chunk.setUnsaved(true);return count;
    }
    private HollowInvalidation(){}
}
