package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HopperBlockEntity.class)
public abstract class LargeDropHopperMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="addItem(Lnet/minecraft/world/Container;Lnet/minecraft/world/entity/item/ItemEntity;)Z",
            at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/item/ItemEntity;discard()V"))
    private static void extracted(ItemEntity entity,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
        if(entity.getItem().isEmpty())original.call(entity);
    }
}
