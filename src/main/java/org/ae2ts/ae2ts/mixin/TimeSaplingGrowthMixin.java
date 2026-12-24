package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.meinterface.TimeCropProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SaplingBlock.class)
public class TimeSaplingGrowthMixin {
    @Inject(method="advanceTree",at=@At("HEAD"),cancellable=true)
    private void freeze(ServerLevel level,BlockPos pos,BlockState state,RandomSource random,CallbackInfo ci){
        if(TimeCropProduction.frozen(level,pos))ci.cancel();
    }
}
