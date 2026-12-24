package org.ae2ts.ae2ts.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets={"net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic",
        "com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic"},remap=false)
public abstract class EquivalentOptionalCpuMixin {
    @Inject(method="executeCrafting",at=@At("HEAD"),require=0)
    private void equivalent(CallbackInfoReturnable<Integer> cir){org.ae2ts.ae2ts.crafting.EquivalentOptionalCpu.tick(this);}
}
