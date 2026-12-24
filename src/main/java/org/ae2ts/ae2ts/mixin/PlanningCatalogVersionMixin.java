package org.ae2ts.ae2ts.mixin;

import appeng.me.service.helpers.NetworkCraftingProviders;
import org.ae2ts.ae2ts.crafting.amount.PlanningCatalogVersion;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=NetworkCraftingProviders.class,remap=false)
public abstract class PlanningCatalogVersionMixin implements PlanningCatalogVersion {
    @Unique private long ae2ts$revision;
    @Override public long ae2ts$catalogVersion(){return ae2ts$revision;}
    @Inject(method="setLastModifiedOnTick",at=@At("HEAD"))
    private void changed(CallbackInfo ci){ae2ts$revision++;}
}
