package org.ae2ts.ae2ts.spatial;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.AeUnitRegistration;

@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class SpatialModuleMigration {
    @SubscribeEvent public static void loaded(ChunkEvent.Load event){
        if(event.getLevel() instanceof ServerLevel&&event.getChunk() instanceof LevelChunk chunk)recover(chunk);
    }
    private static boolean upgraded(BlockState state){
        return state.is(AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get())
                ||state.is(AeUnitRegistration.INSTANT_EXECUTION.block().get());
    }
    public static int recover(LevelChunk chunk){
        int created=0;var sections=chunk.getSections();var origin=chunk.getPos();
        var pos=new BlockPos.MutableBlockPos();
        for(int i=0;i<sections.length;i++){
            var section=sections[i];if(!section.maybeHas(SpatialModuleMigration::upgraded))continue;
            int baseY=chunk.getSectionYFromSectionIndex(i)<<4;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                if(!upgraded(section.getBlockState(x,y,z)))continue;
                pos.set(origin.getMinBlockX()+x,baseY+y,origin.getMinBlockZ()+z);
                if(chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.CHECK)==null
                        &&chunk.getBlockEntity(pos,LevelChunk.EntityCreationType.IMMEDIATE) instanceof SpatialModuleBlockEntity)created++;
            }
        }
        if(created>0)chunk.setUnsaved(true);
        return created;
    }
    private SpatialModuleMigration(){}
}
