package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.ItemStack;

@Pseudo
@Mixin(targets="com.refinedmods.refinedstorage.neoforge.support.energy.EnergyStorageAdapter",remap=false)
public abstract class CollapseRsAdapterMixin implements CollapseRules.NativeItemEnergyGuard {
    @Unique private ItemStack ae2ts$energyItem;
    @Override public void ae2ts$bindEnergyItem(ItemStack stack){ae2ts$energyItem=stack;}
    @Inject(method={"receiveEnergy","extractEnergy"},at=@At("HEAD"),cancellable=true,remap=false)
    private void transfer(int amount,boolean simulate,CallbackInfoReturnable<Integer> ci){
        if(ae2ts$energyItem!=null&&CollapseRules.itemBlocked(ae2ts$energyItem))ci.setReturnValue(0);
    }
    @Inject(method={"canReceive","canExtract"},at=@At("HEAD"),cancellable=true,remap=false)
    private void allowed(CallbackInfoReturnable<Boolean> ci){
        if(ae2ts$energyItem!=null&&CollapseRules.itemBlocked(ae2ts$energyItem))ci.setReturnValue(false);
    }
}
