package org.ae2ts.ae2ts.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.api.stacks.AEKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = CraftingCpuLogic.class, remap = false)
public interface CraftingCpuLogicAccessor {
    @Accessor("job") ExecutingCraftingJob ae2ts$getJob();
    @Accessor("cluster") CraftingCPUCluster ae2ts$getCluster();
    @Invoker("postChange") void ae2ts$postChange(AEKey key);
}
