package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.ae2ts.ae2ts.wormhole.WormholeInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({Player.class, ServerPlayer.class})
public abstract class WormholeMenuMixin {
    @WrapOperation(method="tick", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/inventory/AbstractContainerMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean ae2ts$checkThroughWormhole(AbstractContainerMenu menu, Player player, Operation<Boolean> original) {
        return WormholeInteraction.inMenu(menu,player,()->original.call(menu,player));
    }
}
