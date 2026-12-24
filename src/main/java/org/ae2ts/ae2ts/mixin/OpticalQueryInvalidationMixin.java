package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.lens.OpticalQueryCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class OpticalQueryInvalidationMixin {
    @Inject(method="setBlockState",at=@At("HEAD"))
    private void changing(BlockPos pos,BlockState state,boolean moving,CallbackInfoReturnable<BlockState> ci){
        var chunk=(LevelChunk)(Object)this;
        if(!OpticalQueryCache.equivalent(chunk.getBlockState(pos),state))OpticalQueryCache.invalidate(chunk.getLevel(),pos);
    }
    @Inject(method="setBlockState",at=@At("RETURN"))
    private void changed(BlockPos pos,BlockState state,boolean moving,CallbackInfoReturnable<BlockState> ci){
        var previous=ci.getReturnValue();
        if(previous!=null&&!OpticalQueryCache.equivalent(previous,state))
            OpticalQueryCache.invalidate(((LevelChunk)(Object)this).getLevel(),pos);
    }
}
