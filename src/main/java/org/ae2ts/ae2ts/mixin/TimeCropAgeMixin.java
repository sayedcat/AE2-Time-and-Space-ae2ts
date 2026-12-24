package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.meinterface.TimeCropProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public class TimeCropAgeMixin {
    @Inject(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),cancellable=true)
    private void freeze(BlockPos pos, BlockState next, int flags, int recursion, CallbackInfoReturnable<Boolean> cir) {
        if (TimeCropProduction.blocksGrowth((Level)(Object)this,pos,next)) cir.setReturnValue(false);
    }
}
