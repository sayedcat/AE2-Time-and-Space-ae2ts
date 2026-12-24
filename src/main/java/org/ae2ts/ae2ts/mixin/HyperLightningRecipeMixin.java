package org.ae2ts.ae2ts.mixin;
import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

@Pseudo @Mixin(targets="com.moakiee.ae2lt.machine.common.AbstractGridRecipeMachineLogic",remap=false)
public abstract class HyperLightningRecipeMixin {
    @Unique private Object ae2ts$host(){return OptionalWorkAdapters.field(this,"host");}
    @Inject(method="tickMachine",at=@At("HEAD"),require=1)
    private void ae2ts$buffer(CallbackInfoReturnable<appeng.api.networking.ticking.TickRateModulation> ci){
        Object host=ae2ts$host();
        if(MachineReflection.call(host,"getMachineEnergyStorage") instanceof org.ae2ts.ae2ts.upgrade.HyperEnergyCapacity buffer)
            buffer.ae2ts$hyperCapacity(HyperspacetimeCard.installed(host));
    }
    @Inject(method="getCurrentMaxEnergyPerTick",at=@At("HEAD"),cancellable=true,require=1)
    private void ae2ts$power(CallbackInfoReturnable<Long> ci){if(HyperspacetimeCard.installed(ae2ts$host()))ci.setReturnValue((long)Integer.MAX_VALUE);}
    @Inject(method="getMinDurationLimitedMaxEnergyPerTick",at=@At("HEAD"),cancellable=true,require=1)
    private void ae2ts$duration(long energy,int ticks,CallbackInfoReturnable<Long> ci){if(HyperspacetimeCard.installed(ae2ts$host()))ci.setReturnValue(energy);}
    @ModifyExpressionValue(method="tickActiveRecipe",at=@At(value="INVOKE",target="Lcom/moakiee/ae2lt/machine/common/AbstractGridRecipeMachineLogic;getMinProcessTicks()I"),require=1)
    private int ae2ts$minimum(int ticks){return HyperspacetimeCard.installed(ae2ts$host())?1:ticks;}
}
