package org.ae2ts.ae2ts.mixin;

import appeng.items.contents.NetworkToolMenuHost;
import appeng.menu.AEBaseMenu;
import appeng.menu.ToolboxMenu;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.ae2ts.ae2ts.BrainInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An inventory must let the player move their network tool, including the one in their offhand. */
@Mixin(value = ToolboxMenu.class, remap = false)
public abstract class BrainInventoryToolboxMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lappeng/items/tools/NetworkToolItem;findNetworkToolInv(Lnet/minecraft/world/entity/player/Player;)Lappeng/items/contents/NetworkToolMenuHost;"))
    private NetworkToolMenuHost<?> ae2ts$keepToolMovable(NetworkToolMenuHost<?> tool, @Local(argsOnly = true) AEBaseMenu menu) {
        return menu instanceof BrainInventoryMenu ? null : tool;
    }
}
