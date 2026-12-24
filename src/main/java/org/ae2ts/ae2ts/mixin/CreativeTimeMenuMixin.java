package org.ae2ts.ae2ts.mixin;

import appeng.menu.guisync.GuiSync;
import appeng.menu.me.common.MEStorageMenu;
import org.ae2ts.ae2ts.storage.CreativeTimeDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MEStorageMenu.class, remap = false)
public abstract class CreativeTimeMenuMixin implements CreativeTimeDisplay {
    // Inherited by wired and wireless encoding menus. BatchCraft reserves
    // 30000..30008 on those subclasses, so the full hierarchy must stay unique.
    @Unique @GuiSync(28760) public boolean ae2ts$creativeTime;

    @Override public boolean ae2ts$hasCreativeTime() { return ae2ts$creativeTime; }

    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void ae2ts$updateCreativeTime(CallbackInfo ci) {
        var menu = (MEStorageMenu) (Object) this;
        if (menu.getPlayer().level().isClientSide()) return;
        var node = menu.getGridNode();
        ae2ts$creativeTime = menu.getHost().getLinkStatus().connected() && node != null
                && node.getGrid().getStorageService().getInventory() instanceof CreativeTimeDisplay display
                && display.ae2ts$hasCreativeTime();
    }
}
