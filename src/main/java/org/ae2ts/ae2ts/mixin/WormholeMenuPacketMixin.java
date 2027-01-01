package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.ae2ts.ae2ts.wormhole.WormholeInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class WormholeMenuPacketMixin {
    @WrapOperation(method={"handleContainerClick","handleContainerButtonClick","handlePlaceRecipe","handleSetBeaconPacket"}, at=@At(value="INVOKE",
            target="Lnet/minecraft/world/inventory/AbstractContainerMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean ae2ts$checkThroughWormhole(AbstractContainerMenu menu, Player player, Operation<Boolean> original) {
        return WormholeInteraction.inMenu(menu,player,()->original.call(menu,player));
    }

    // Some machine menus repeat their host/distance check inside clicked().
    @WrapOperation(method="handleContainerClick", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/inventory/AbstractContainerMenu;clicked(IILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V"))
    private void ae2ts$clickThroughWormhole(AbstractContainerMenu menu,int slot,int button,ClickType type,
                                          Player player, Operation<Void> original) {
        WormholeInteraction.inMenu(menu,player,()->{
            original.call(menu,slot,button,type,player);
            return true;
        });
    }

    @WrapOperation(method="handleContainerButtonClick", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/inventory/AbstractContainerMenu;clickMenuButton(Lnet/minecraft/world/entity/player/Player;I)Z"))
    private boolean ae2ts$buttonThroughWormhole(AbstractContainerMenu menu, Player player, int button, Operation<Boolean> original) {
        return WormholeInteraction.inMenu(menu,player,()->original.call(menu,player,button));
    }
}
