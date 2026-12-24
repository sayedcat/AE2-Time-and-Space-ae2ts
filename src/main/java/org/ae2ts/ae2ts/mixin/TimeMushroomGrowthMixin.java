package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.meinterface.TimeCropProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MushroomBlock.class)
public class TimeMushroomGrowthMixin {
    @Inject(method="growMushroom",at=@At("HEAD"),cancellable=true)
    private void freeze(ServerLevel level,BlockPos pos,BlockState state,RandomSource random,CallbackInfoReturnable<Boolean> cir){
        if(TimeCropProduction.frozen(level,pos))cir.setReturnValue(false);
    }
}
