package org.ae2ts.ae2ts.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.crafting.OptionalImmediateCpus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic",
        "com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic"},remap=false)
public abstract class OptionalImmediateQueueMixin {
    @Inject(method="writeToNBT",at=@At("TAIL"),require=0)
    private void saveQueue(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        OptionalImmediateCpus.save(this,data,registries);
    }
    @Inject(method="readFromNBT",at=@At("TAIL"),require=0)
    private void loadQueue(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        OptionalImmediateCpus.load(this,data);
    }
    @Inject(method="finishJob",at=@At("HEAD"),require=0)
    private void finishQueue(boolean success,CallbackInfo ci) { OptionalImmediateCpus.finish(this); }
}
