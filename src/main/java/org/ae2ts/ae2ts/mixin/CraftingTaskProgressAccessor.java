package org.ae2ts.ae2ts.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "appeng.crafting.execution.ExecutingCraftingJob$TaskProgress", remap = false)
public interface CraftingTaskProgressAccessor {
    @Accessor("value") long ae2ts$getValue();
    @Accessor("value") void ae2ts$setValue(long value);
}
