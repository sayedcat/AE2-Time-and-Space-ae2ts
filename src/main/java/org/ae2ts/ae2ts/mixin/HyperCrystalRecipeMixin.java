package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets={"io.github.lounode.ae2cs.common.block.entity.CircuitEtcherBlockEntity","io.github.lounode.ae2cs.common.block.entity.CrystalAggregatorBlockEntity","io.github.lounode.ae2cs.common.block.entity.CrystalPulverizerBlockEntity","io.github.lounode.ae2cs.common.block.entity.EntropyVariationReactionChamberBlockEntity"},remap=false)
public abstract class HyperCrystalRecipeMixin {
    @Inject(method="getEnergyPerTick",at=@At("HEAD"),cancellable=true,require=1)
    private void ae2ts$energy(CallbackInfoReturnable<Double> ci){if(HyperspacetimeCard.installed(this))ci.setReturnValue((double)Math.max(1,OptionalWorkAdapters.number(this,"activeRecipeEnergyCost",0)-OptionalWorkAdapters.number(this,"recipeProgress",0)));}
}
