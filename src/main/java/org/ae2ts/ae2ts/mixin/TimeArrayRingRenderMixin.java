package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.client.TimeArrayMovingRings;
import org.ae2ts.ae2ts.block.client.UnificationMovingRings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockRenderDispatcher.class)
public abstract class TimeArrayRingRenderMixin {
    @Inject(method="renderBatched(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZLnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V",at=@At("HEAD"),cancellable=true)
    private void ae2ts$movingRing(BlockState state,BlockPos pos,net.minecraft.world.level.BlockAndTintGetter level,
            com.mojang.blaze3d.vertex.PoseStack poses,com.mojang.blaze3d.vertex.VertexConsumer consumer,
            boolean cull,net.minecraft.util.RandomSource random,net.neoforged.neoforge.client.model.data.ModelData data,
            net.minecraft.client.renderer.RenderType type,CallbackInfo ci){
        if(UnificationMovingRings.hides(pos,state)||TimeArrayMovingRings.hides(pos,state)||org.ae2ts.ae2ts.block.client.SpatialMovingStructure.hides(pos,state)||org.ae2ts.ae2ts.hollow.HollowRenderer.hides(pos,state)){ci.cancel();return;}
        if(org.ae2ts.ae2ts.block.client.SpatialMovingStructure.showsPort(pos)){
            // Keep the real oriented model and layer, but bypass both neighbor culling and enclosed-world AO/light.
            var model=((BlockRenderDispatcher)(Object)this).getBlockModel(state);
            var modelData=model.getModelData(level,pos,state,data);
            org.ae2ts.ae2ts.block.client.SpatialPortLighting.render(model,state,poses.last(),consumer,random,modelData,type);
            ci.cancel();
        }
    }
}
