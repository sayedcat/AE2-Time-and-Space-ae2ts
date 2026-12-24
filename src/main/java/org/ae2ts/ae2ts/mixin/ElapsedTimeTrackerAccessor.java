package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKeyType;
import appeng.crafting.execution.ElapsedTimeTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = ElapsedTimeTracker.class, remap = false)
public interface ElapsedTimeTrackerAccessor {
    @Invoker("decrementItems") void ae2ts$decrementItems(long amount, AEKeyType type);
    @Invoker("addMaxItems") void ae2ts$addMaxItems(long amount, AEKeyType type);
}
