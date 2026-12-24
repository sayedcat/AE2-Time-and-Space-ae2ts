package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.ae2ts.ae2ts.meinterface.TimeCropProduction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TreeGrower.class)
public class TimeTreeGrowerFreezeMixin {
    @Inject(method="growTree",at=@At("HEAD"),cancellable=true)
    private void freeze(ServerLevel level,ChunkGenerator generator,BlockPos pos,BlockState state,RandomSource random,CallbackInfoReturnable<Boolean> cir){
        if(TimeCropProduction.frozen(level,pos))cir.setReturnValue(false);
    }
}
