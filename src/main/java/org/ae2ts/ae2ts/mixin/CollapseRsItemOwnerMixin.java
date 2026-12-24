package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets={"com.refinedmods.refinedstorage.common.support.energy.ItemEnergyStorage",
        "com.refinedmods.refinedstorage.common.support.energy.ItemBlockEnergyStorage"},remap=false)
public abstract class CollapseRsItemOwnerMixin implements CollapseRules.EnergyItemOwner {
    @Shadow(remap=false) public abstract ItemStack getStack();
}
