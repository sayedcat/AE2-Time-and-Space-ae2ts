package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftingCPUScreen;
import appeng.menu.me.crafting.CraftingStatus;
import org.ae2ts.ae2ts.crafting.amount.ExactStatusEntry;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fixed snapshots already contain authoritative row identities and click-time ordering. */
@Mixin(value=CraftingCPUScreen.class,remap=false)
public abstract class ExactStatusScreenMixin {
    @Shadow private CraftingStatus status;
    @Shadow private net.minecraft.client.gui.components.Button suspend;
    @Inject(method="postUpdate",at=@At("HEAD"),cancellable=true)
    private void ae2ts$fixedSnapshot(CraftingStatus update,CallbackInfo ci){
        if(!update.isFullStatus()||update.getEntries().isEmpty()
                ||!update.getEntries().stream().allMatch(e->e instanceof ExactStatusEntry exact&&exact.fixedOrder))return;
        // Native merging reuses the old row's key for matching serials and can erase
        // ExactStatusEntry metadata. A full snapshot must replace both identity and values.
        status=update;
        suspend.setMessage((update.isSuspended()?appeng.core.localization.GuiText.Resume:appeng.core.localization.GuiText.Suspend).text());
        ci.cancel();
    }
}
