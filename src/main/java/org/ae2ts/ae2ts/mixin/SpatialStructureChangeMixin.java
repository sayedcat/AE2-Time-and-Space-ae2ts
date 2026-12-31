package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.spatial.SpatialInvalidation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class SpatialStructureChangeMixin {
    @Inject(method="setBlockState",at=@At("RETURN"))
    private void changed(BlockPos pos,BlockState state,boolean moving,CallbackInfoReturnable<BlockState> cir){
        if(cir.getReturnValue()!=null&&cir.getReturnValue()!=state)
            org.ae2ts.ae2ts.cosmiceye.CosmicEyeInvalidation.changed(((LevelChunk)(Object)this).getLevel(),pos);
        if(cir.getReturnValue()!=null&&cir.getReturnValue()!=state)
            org.ae2ts.ae2ts.factory.FactoryInvalidation.changed(((LevelChunk)(Object)this).getLevel(),pos);
        if(cir.getReturnValue()!=null&&cir.getReturnValue()!=state)
            org.ae2ts.ae2ts.hollow.HollowInvalidation.changed(((LevelChunk)(Object)this).getLevel(),pos);
        if(cir.getReturnValue()!=null&&cir.getReturnValue().getBlock()!=state.getBlock()) {
            org.ae2ts.ae2ts.block.UnificationStructure.changed(((LevelChunk)(Object)this).getLevel(),pos);
            SpatialInvalidation.changed(((LevelChunk)(Object)this).getLevel(),pos);
            org.ae2ts.ae2ts.block.TimeArrayImmediateInvalidation.changed(((LevelChunk)(Object)this).getLevel(),pos);
        }
    }
}
