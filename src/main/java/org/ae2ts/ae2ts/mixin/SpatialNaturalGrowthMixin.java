package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.crystal.SpatialMotherRockBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class SpatialNaturalGrowthMixin {
    @WrapOperation(method="tickChunk",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/block/state/BlockState;randomTick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V"))
    private void natural(BlockState state,ServerLevel level,BlockPos pos,RandomSource random,Operation<Void> original){
        if(state.getBlock() instanceof SpatialMotherRockBlock)
            SpatialMotherRockBlock.naturalTick(level,pos,()->original.call(state,level,pos,random));
        else original.call(state,level,pos,random);
    }
}
