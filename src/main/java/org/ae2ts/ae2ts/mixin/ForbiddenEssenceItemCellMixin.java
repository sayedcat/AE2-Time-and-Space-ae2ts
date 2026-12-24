package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.me.cells.BasicCellInventory;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.compat.faa.EssenceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep native capacity, partitioning, upgrades and persisted GenericStack contents. */
@Mixin(value = BasicCellInventory.class, remap = false)
public abstract class ForbiddenEssenceItemCellMixin {
    @WrapOperation(method = "insert", at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/AEKeyType;contains(Lappeng/api/stacks/AEKey;)Z"))
    private boolean acceptNativeEssence(AEKeyType cellType, AEKey key, Operation<Boolean> original) {
        return cellType == AEKeyType.items() && key instanceof EssenceKey || original.call(cellType, key);
    }
}
