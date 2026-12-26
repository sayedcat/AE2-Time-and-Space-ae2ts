package org.ae2ts.ae2ts.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ItemEntityRenderer.class)
public abstract class ConveyorItemRendererMixin {
    @Inject(method="render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("HEAD"),cancellable=true)
    private void flat(ItemEntity item,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci) {
        var facing=org.ae2ts.ae2ts.block.ConveyorTransport.contact(item);
        if(facing==null)return;
        pose.pushPose();
        pose.translate(0,.035,0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        pose.scale(.55f,.55f,.55f);
        Minecraft.getInstance().getItemRenderer().renderStatic(item.getItem(),ItemDisplayContext.FIXED,
                light,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,pose,buffers,item.level(),item.getId());
        pose.popPose();
        ci.cancel();
    }
}
