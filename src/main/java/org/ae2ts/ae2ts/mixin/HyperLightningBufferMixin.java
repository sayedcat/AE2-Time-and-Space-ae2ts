package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.ae2ts.ae2ts.upgrade.HyperEnergyCapacity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets={"com.moakiee.ae2lt.machine.lightningassembly.LightningAssemblyChamberEnergyStorage",
        "com.moakiee.ae2lt.machine.lightningchamber.LightningSimulationChamberEnergyStorage",
        "com.moakiee.ae2lt.machine.overloadfactory.OverloadProcessingFactoryEnergyStorage"},remap=false)
public abstract class HyperLightningBufferMixin implements HyperEnergyCapacity {
    @Shadow(remap=false) private long storedEnergy;
    @Shadow(remap=false) @Final private long capacity;
    @Unique private boolean ae2ts$expanded;
    @Override public void ae2ts$hyperCapacity(boolean enabled){ae2ts$expanded=enabled;}
    @Inject(method="loadStoredEnergy",at=@At("HEAD"),cancellable=true)
    private void ae2ts$restore(long amount,CallbackInfo ci){if(amount>capacity){storedEnergy=Math.min(amount,Math.max(capacity,Integer.MAX_VALUE));ci.cancel();}}
    // Keep excess stored energy after removal; new energy cannot exceed the native limit.
    @ModifyExpressionValue(method={"receiveEnergy","getCapacityLong","setStoredEnergy","loadStoredEnergy","getMaxEnergyStored"},at={
        @At(value="FIELD",target="Lcom/moakiee/ae2lt/machine/lightningassembly/LightningAssemblyChamberEnergyStorage;capacity:J",opcode=180),
        @At(value="FIELD",target="Lcom/moakiee/ae2lt/machine/lightningchamber/LightningSimulationChamberEnergyStorage;capacity:J",opcode=180),
        @At(value="FIELD",target="Lcom/moakiee/ae2lt/machine/overloadfactory/OverloadProcessingFactoryEnergyStorage;capacity:J",opcode=180)},require=1)
    private long ae2ts$capacity(long original){return Math.max(storedEnergy,ae2ts$expanded?Math.max(original,Integer.MAX_VALUE):original);}
}
