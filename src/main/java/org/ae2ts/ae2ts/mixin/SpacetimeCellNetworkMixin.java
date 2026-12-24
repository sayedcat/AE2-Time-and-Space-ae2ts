package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.me.storage.DriveWatcher;
import appeng.me.storage.NetworkStorage;
import java.util.List;
import java.util.NavigableMap;
import org.ae2ts.ae2ts.storage.SpacetimeCellInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Finite cells listed after a virtual long-max supply must not wrap its network count negative. */
@Mixin(value=NetworkStorage.class,remap=false)
public abstract class SpacetimeCellNetworkMixin {
    @Shadow @Final private NavigableMap<Integer,List<MEStorage>> priorityInventory;
    @Shadow private boolean mountsInUse;

    @Inject(method="getAvailableStacks",at=@At("RETURN"))
    private void ae2ts$restoreVirtualStock(KeyCounter out,CallbackInfo ci){
        // A recursive inventory query intentionally returns no contents.
        if(mountsInUse)return;
        for(var group:priorityInventory.values())for(var mounted:group){
            var cell=mounted instanceof DriveWatcher drive?drive.getCell():mounted;
            if(cell instanceof SpacetimeCellInventory virtual)virtual.getAvailableStacks(out);
        }
    }
}
