package org.ae2ts.ae2ts.provider;

import net.minecraft.world.level.block.state.BlockState;

public final class StructureProviders {
    /** Never wait for a FULL chunk during removal or world shutdown. */
    public static net.minecraft.world.level.block.entity.BlockEntity loadedEntity(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos){
        if(!(level instanceof net.minecraft.server.level.ServerLevel server)||!server.getServer().isRunning())return null;
        var chunk=server.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);
        return chunk==null?null:chunk.getBlockEntity(pos,net.minecraft.world.level.chunk.LevelChunk.EntityCreationType.CHECK);
    }
    public static boolean isProvider(BlockState state){
        return state.is(ConjugatePatternProviderRegistration.BLOCK.get())
            ||state.is(ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
    }
    private StructureProviders(){}
}
