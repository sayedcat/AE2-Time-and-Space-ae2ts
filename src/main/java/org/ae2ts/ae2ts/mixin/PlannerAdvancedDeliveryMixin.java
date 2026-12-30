package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.stacks.*;
import appeng.helpers.patternprovider.PatternProviderTarget;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Direction;
import org.ae2ts.ae2ts.crafting.amount.PlannerDelivery;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** AdvancedAE has a separate provider implementation for per-ingredient side overrides. */
@Pseudo
@Mixin(targets = "net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic", remap = false)
public abstract class PlannerAdvancedDeliveryMixin {
    @Unique private PlannerDelivery.Pending ae2ts$pendingDelivery;

    @WrapOperation(method = "pushPattern", require = 0, at = @At(value = "INVOKE", target =
            "Lappeng/api/implementations/blockentities/ICraftingMachine;pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;Lnet/minecraft/core/Direction;)Z"))
    private boolean ae2ts$machine(ICraftingMachine machine, IPatternDetails pattern, KeyCounter[] inputs,
                                   Direction face, Operation<Boolean> original) {
        boolean accepted = original.call(machine, pattern, inputs, face);
        if (accepted) PlannerDelivery.adjacent(this, face.getOpposite(), false);
        return accepted;
    }

    @WrapOperation(method = {"pushPattern", "pushInputsDirectionally"}, require = 0, at = @At(value = "INVOKE",
            target = "Lnet/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogic;sendStacksOut()Z"))
    private boolean ae2ts$inventory(@Coerce Object provider, Operation<Boolean> original) {
        Direction direction = PlannerDelivery.advancedDirection(provider);
        ae2ts$pendingDelivery = null;
        boolean result = original.call(provider);
        ae2ts$pendingDelivery = PlannerDelivery.adjacent(provider, direction, true);
        return result;
    }

    @WrapOperation(method = "sendStacksOut", require = 0, at = @At(value = "INVOKE", target =
            "Lappeng/helpers/patternprovider/PatternProviderTarget;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;)J"))
    private long ae2ts$retry(PatternProviderTarget target, AEKey key, long offered, Actionable mode, Operation<Long> original) {
        long sent = original.call(target, key, offered, mode);
        if (ae2ts$pendingDelivery != null && mode == Actionable.MODULATE) ae2ts$pendingDelivery.sent(key, sent);
        return sent;
    }
}
