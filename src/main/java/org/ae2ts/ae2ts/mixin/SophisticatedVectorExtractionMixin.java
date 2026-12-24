package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Native slot permission, partition, callbacks and persistence continue to execute. */
@Pseudo
@Mixin(targets="net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler", remap=false)
public abstract class SophisticatedVectorExtractionMixin {
    @ModifyExpressionValue(method="extractItemInternal", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"), remap=false)
    private int ae2ts$bulkRequest(int original) {
        return org.ae2ts.ae2ts.vector.VectorBulkExtraction.active() ? Integer.MAX_VALUE : original;
    }
}
