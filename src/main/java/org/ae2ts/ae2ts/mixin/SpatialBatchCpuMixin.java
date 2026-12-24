package org.ae2ts.ae2ts.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import appeng.api.networking.energy.IEnergyService;
import appeng.me.service.CraftingService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=CraftingCpuLogic.class,remap=false)
public abstract class SpatialBatchCpuMixin {
    @Inject(method="tickCraftingLogic",at=@At("HEAD"))
    private void dispatch(IEnergyService energy,CraftingService service,CallbackInfo ci){
        org.ae2ts.ae2ts.spatial.EquivalentMatter.nativeTick((CraftingCpuLogic)(Object)this,service);
        org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.nativeTick((CraftingCpuLogic)(Object)this,service);
    }
}
