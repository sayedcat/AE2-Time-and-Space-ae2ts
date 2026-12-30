package org.ae2ts.ae2ts.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ItemEntityRenderer.class)
public abstract class LargeDropRendererMixin extends EntityRenderer<ItemEntity> {
    protected LargeDropRendererMixin(EntityRendererProvider.Context context){super(context);}
    @Inject(method="render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At("TAIL"))
    private void label(ItemEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light,CallbackInfo ci){
        if(!org.ae2ts.ae2ts.ClientConfig.SHOW_DROPPED_ITEM_INFO.get())return;
        if(this.entityRenderDispatcher.distanceToSqr(entity)>4096)return;
        long count=((LargeDrop)entity).ae2ts$count();
        if(count<=LargeDrop.VANILLA_LIMIT)return;
        renderNameTag(entity,Component.literal("x("+count+")"),pose,buffers,light,partial);
    }
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/item/ItemEntity;getItem()Lnet/minecraft/world/item/ItemStack;"))
    private net.minecraft.world.item.ItemStack icon(net.minecraft.world.item.ItemStack stack,ItemEntity entity){
        return ((LargeDrop)entity).ae2ts$count()>LargeDrop.VANILLA_LIMIT?stack.copyWithCount(1):stack;
    }
}
