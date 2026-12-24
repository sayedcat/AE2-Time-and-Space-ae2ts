package org.ae2ts.ae2ts.mixin;

import java.util.Map;
import appeng.api.crafting.IPatternDetails;
import appeng.crafting.CraftingLink;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.crafting.execution.ElapsedTimeTracker;
import appeng.crafting.inv.ListCraftingInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ExecutingCraftingJob.class, remap = false)
public interface ExecutingCraftingJobAccessor {
    @Accessor("tasks") Map<IPatternDetails, Object> ae2ts$getTasks();
    @Accessor("waitingFor") ListCraftingInventory ae2ts$getWaitingFor();
    @Accessor("link") CraftingLink ae2ts$getLink();
    @Accessor("timeTracker") ElapsedTimeTracker ae2ts$getTimeTracker();
    @Accessor("remainingAmount") long ae2ts$getRemainingAmount();
}
