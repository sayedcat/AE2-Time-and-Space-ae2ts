package org.ae2ts.ae2ts.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Thunderbolt's bulk path bypasses CraftingCpuLogic.executeCrafting and needs its own ownership ledger. */
@Pseudo
@Mixin(targets = "com.moakiee.thunderbolt.core.crafting.batch.BatchExecutor", remap = false)
public abstract class ImmediateBatchDispatchMixin {
    // A bare method name selects an earlier delegating overload and never sees the actual dispatch.
    @WrapOperation(method = "runBatchOnly(ILcom/moakiee/thunderbolt/core/crafting/batch/BatchCpuAccounting$Mode;"
            + "Lappeng/me/service/CraftingService;Lappeng/api/networking/energy/IEnergyService;"
            + "Lcom/moakiee/thunderbolt/api/crafting/batch/BatchJobView;Lappeng/crafting/inv/ListCraftingInventory;"
            + "Ljava/util/Map;Ljava/lang/Runnable;Ljava/util/Map;IJZ"
            + "Lcom/moakiee/thunderbolt/core/crafting/batch/TickProviderDispatchSchedule;)"
            + "Lcom/moakiee/thunderbolt/core/crafting/batch/BatchExecutor$BatchRunResult;",
            require = 0, at = @At(value = "INVOKE", target =
            "Lcom/moakiee/thunderbolt/api/crafting/batch/IBatchCraftingProvider;pushBatch(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;JLcom/moakiee/thunderbolt/api/crafting/batch/BatchJobView;)J"))
    private static long trackBatch(@Coerce Object provider, IPatternDetails pattern, KeyCounter[] inputs,
            long copies, @Coerce Object view, Operation<Long> original) {
        var craftingProvider = (ICraftingProvider) provider;
        java.util.UUID job;
        java.util.List<ImmediateExecution.Snapshot> before;
        KeyCounter[] copy;
        try {
            job = ImmediateExecution.batchJobId(view);
            if (ImmediateExecution.holdBatch(job, craftingProvider, pattern)) return copies;
            before = ImmediateExecution.beforePush(craftingProvider);
            copy = ImmediateExecution.copyInputs(inputs);
        } catch (RuntimeException unsupported) {
            org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Unable to prepare immediate batch", unsupported);
            // An unknown addon version must keep its ordinary dispatch behavior.
            return original.call(provider, pattern, inputs, copies, view);
        }
        long leftover = org.ae2ts.ae2ts.crafting.ImmediateOrderContext.dispatch(job, provider, pattern, copy, copies,
                () -> original.call(provider, pattern, inputs, copies, view));
        if (leftover >= 0 && leftover <= copies)
            org.ae2ts.ae2ts.crafting.amount.PlannerDebug.route(job,provider,pattern,copies,copies-leftover,
                    leftover==0?"批量接收":leftover==copies?"供应器拒收":"部分接收");
        if (leftover >= 0 && leftover < copies)
            ImmediateExecution.afterBatch(job, pattern, copy, copies - leftover, before);
        return leftover;
    }
}
