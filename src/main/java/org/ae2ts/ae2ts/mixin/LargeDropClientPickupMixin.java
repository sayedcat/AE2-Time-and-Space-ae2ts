package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.item.ItemEntity;
import org.ae2ts.ae2ts.entity.LargeDrop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
public abstract class LargeDropClientPickupMixin {
    // Keep the sound and particles but let the server sync the refilled stack. Otherwise the
    // client removes the entire entity when the pickup packet consumes all visible items.
    @ModifyExpressionValue(method="handleTakeItemEntity", at=@At(value="INVOKE",
            target="Lnet/minecraft/network/protocol/game/ClientboundTakeItemEntityPacket;getAmount()I"))
    private int ae2ts$remaining(int amount, @Local ItemEntity entity) {
        return ((LargeDrop)entity).ae2ts$hasReserve() ? 0 : amount;
    }
}
