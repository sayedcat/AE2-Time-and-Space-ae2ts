package org.ae2ts.ae2ts.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.crafting.OptionalImmediateCpus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic",
        "com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic"}, remap = false)
public abstract class OptionalImmediateDispatchMixin {
    @WrapOperation(method = {"executeCrafting", "tryPushPattern"}, require = 0,
            at = @At(value = "INVOKE", target = "Lappeng/api/networking/crafting/ICraftingProvider;"
                    + "pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"))
    private boolean trackDispatch(ICraftingProvider provider, IPatternDetails pattern, KeyCounter[] inputs,
            Operation<Boolean> original) {
        return OptionalImmediateCpus.dispatch(this, provider, pattern, inputs,
                () -> original.call(provider, pattern, inputs));
    }
}
