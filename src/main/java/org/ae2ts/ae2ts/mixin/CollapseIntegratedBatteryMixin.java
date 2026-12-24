package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="org.cyclops.integrateddynamics.capability.energystorage.EnergyStorageItemBlockEnergyContainer",remap=false)
public abstract class CollapseIntegratedBatteryMixin implements CollapseRules.NativeEnergyGuard {
    @Shadow(remap=false) @Final private ItemStack itemStack;
    @Inject(method={"receiveEnergy","extractEnergy"},at=@At("HEAD"),cancellable=true,remap=false)
    private void transfer(int amount,boolean simulate,CallbackInfoReturnable<Integer> ci){
        if(CollapseRules.itemBlocked(itemStack))ci.setReturnValue(0);
    }
    @Inject(method={"canReceive","canExtract"},at=@At("HEAD"),cancellable=true,remap=false)
    private void allowed(CallbackInfoReturnable<Boolean> ci){
        if(CollapseRules.itemBlocked(itemStack))ci.setReturnValue(false);
    }
}
