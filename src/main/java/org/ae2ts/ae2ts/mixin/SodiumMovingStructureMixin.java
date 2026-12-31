package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.client.TimeArrayMovingRings;
import org.ae2ts.ae2ts.block.client.UnificationMovingRings;
import org.ae2ts.ae2ts.block.client.SpatialMovingStructure;
import org.ae2ts.ae2ts.hollow.HollowRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockRenderer", remap=false)
public abstract class SodiumMovingStructureMixin {
    @Inject(method="renderModel(Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)V",
            at=@At("HEAD"), cancellable=true, require=0)
    private void ae2ts$movingStructure(BakedModel model, BlockState state, BlockPos worldPos,
            BlockPos sectionPos, CallbackInfo ci) {
        if(UnificationMovingRings.hides(worldPos,state)||TimeArrayMovingRings.hides(worldPos,state)||SpatialMovingStructure.hides(worldPos,state)
                ||HollowRenderer.hides(worldPos,state))ci.cancel();
    }
}
