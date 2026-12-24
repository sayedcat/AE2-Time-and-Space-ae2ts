package org.ae2ts.ae2ts.mixin;

import appeng.helpers.InterfaceLogic;
import appeng.api.stacks.GenericStack;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceLogic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InterfaceLogic.class, remap = false)
public abstract class TimeInterfacePlanningMixin {
    @Shadow @Final private GenericStack[] plannedWork;

    @Inject(method = "updatePlan(I)V", at = @At("HEAD"), cancellable = true)
    private void ae2ts$skipVirtualStock(int slot, CallbackInfo ci) {
        if ((Object) this instanceof TimeTechInterfaceLogic logic && logic.isUnlimited(slot)) {
            plannedWork[slot] = null;
            ci.cancel();
        }
    }
}
