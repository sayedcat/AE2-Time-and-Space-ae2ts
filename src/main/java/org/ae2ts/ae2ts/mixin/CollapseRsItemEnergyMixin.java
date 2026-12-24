package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Protect inherited native receive/extract as well as FE adapters, without changing reads or NBT. */
@Pseudo
@Mixin(targets="com.refinedmods.refinedstorage.api.network.impl.energy.AbstractListeningEnergyStorage",remap=false)
public abstract class CollapseRsItemEnergyMixin {
    @Inject(method={"receive(JLcom/refinedmods/refinedstorage/api/core/Action;)J",
            "extract(JLcom/refinedmods/refinedstorage/api/core/Action;)J"},at=@At("HEAD"),cancellable=true,remap=false)
    private void transfer(long amount,@Coerce Object action,CallbackInfoReturnable<Long> ci){
        if((Object)this instanceof CollapseRules.EnergyItemOwner owner&&CollapseRules.itemBlocked(owner.getStack()))ci.setReturnValue(0L);
    }
}
