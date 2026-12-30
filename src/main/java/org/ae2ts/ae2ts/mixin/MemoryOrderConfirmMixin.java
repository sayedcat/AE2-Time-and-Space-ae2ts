package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.crafting.ICraftingPlan;
import appeng.menu.me.crafting.CraftConfirmMenu;
import appeng.menu.me.crafting.CraftingPlanSummary;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.crafting.memory.MemoryOrderAssist;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftConfirmMenu.class, remap = false, priority = 1100)
public class MemoryOrderConfirmMixin {
    @Shadow private ICraftingPlan result;

    @Inject(method = "planJob", at = @At("HEAD"))
    private void resetAssistance(CallbackInfoReturnable<Boolean> ci) {
        var menu = (CraftConfirmMenu) (Object) this;
        if (!menu.isClientSide()) MemoryOrderAssist.discard(menu);
    }

    @Inject(method = {"setJob", "removed"}, at = @At("HEAD"))
    private void clearAssistance(CallbackInfo ci) {
        var menu = (CraftConfirmMenu) (Object) this;
        if (!menu.isClientSide()) MemoryOrderAssist.discard(menu);
    }

    // Let AE store and send the final summary once. Explicit exact orders build their own summary.
    @ModifyExpressionValue(method = "broadcastChanges", at = @At(value = "INVOKE",
            target = "Lappeng/menu/me/crafting/CraftingPlanSummary;fromJob(Lappeng/api/networking/IGrid;Lappeng/api/networking/security/IActionSource;Lappeng/api/networking/crafting/ICraftingPlan;)Lappeng/menu/me/crafting/CraftingPlanSummary;"))
    private CraftingPlanSummary assist(CraftingPlanSummary original) {
        return MemoryOrderAssist.summary((CraftConfirmMenu) (Object) this, result, original);
    }

}
