package org.ae2ts.ae2ts.mixin;

import Item.ModItem;
import appeng.menu.AEBaseMenu;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AEBaseMenu.class, remap = false)
public abstract class MolecularScissorsMenuMixin {
    @Shadow public abstract void lockPlayerInventorySlot(int slot);

    @Inject(method = "createPlayerInventorySlots", at = @At("HEAD"))
    private void protectScissors(Inventory inventory, CallbackInfo ci) {
        for (int slot = 0; slot < inventory.items.size(); slot++) {
            if (inventory.getItem(slot).is(ModItem.MOLECULAR_SCISSORS.get())) {
                lockPlayerInventorySlot(slot);
            }
        }
    }
}
