package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.ae2ts.ae2ts.meinterface.TimeCropProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class TimeCropGrowthMixin {
    @Inject(method="randomTick",at=@At("HEAD"),cancellable=true)
    private void freeze(ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (TimeCropProduction.frozen(level,pos)) ci.cancel();
    }
}
