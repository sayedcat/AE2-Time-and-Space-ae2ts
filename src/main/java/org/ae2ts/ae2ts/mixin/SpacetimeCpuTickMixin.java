package org.ae2ts.ae2ts.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCpu;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

/** Compute the native scheduling budget without overflowing int at MAX co-processors. */
@Mixin(value=CraftingCpuLogic.class,remap=false)
public abstract class SpacetimeCpuTickMixin {
    @Shadow @Final private int[] usedOps;

    @ModifyVariable(method="tickCraftingLogic",at=@At(value="STORE",ordinal=0),ordinal=0)
    private int safeOperations(int original) {
        var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
        if(!((SpacetimeCpu)(Object)cpu).ae2ts$hasSpacetimeUnit())return original;
        long available=(long)Integer.MAX_VALUE-usedOps[0]-usedOps[1]-usedOps[2];
        // Bound actual work per tick while retaining native pause, cleanup and task lifecycle.
        return (int)Math.max(0L,Math.min(256L,available));
    }
}
