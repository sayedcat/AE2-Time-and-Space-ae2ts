package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.CraftingPlan;
import java.util.LinkedHashMap;
import java.util.Map;

public final class ExactPlanBridge {
    private ExactPlanBridge() {}
    /** Copy a finished AE result for local accounting, without searching for patterns again. */
    public static ExactCraftingPlan fromAePlan(ICraftingPlan plan) {
        var tasks = new LinkedHashMap<IPatternDetails, ExactCount>();
        plan.patternTimes().forEach((pattern, n) -> {
            if (n > 0) tasks.put(pattern, ExactCount.of(n));
        });
        return new ExactCraftingPlan(plan.finalOutput().what(), ExactCount.of(plan.finalOutput().amount()),
                ExactCount.of(plan.bytes()), counts(plan.usedItems()), counts(plan.missingItems()),
                counts(plan.emittedItems()), tasks, Map.of(), plan.multiplePaths());
    }
    private static Map<AEKey, ExactCount> counts(KeyCounter counter) {
        var counts = new LinkedHashMap<AEKey, ExactCount>();
        for (var entry : counter) {
            if (entry.getLongValue() > 0) counts.put(entry.getKey(), ExactCount.of(entry.getLongValue()));
        }
        return counts;
    }
    public static boolean compatible(ExactCraftingPlan plan) {
        try { toAePlan(plan);return true; } catch(IllegalArgumentException unavailable){return false;}
    }
    public static ICraftingPlan toAePlan(ExactCraftingPlan plan) {
        if(!plan.schedule().isEmpty())throw new IllegalArgumentException("Seeded cycles require the ordered exact CPU ledger");
        return nativeView(plan);
    }
    /** Long-valued metadata carried only by TimePlan; ordered plans must never execute this view. */
    static ICraftingPlan nativeView(ExactCraftingPlan plan) {
        var times = new LinkedHashMap<IPatternDetails, Long>();
        plan.tasks().forEach((pattern,n) -> times.put(pattern, exactLong(n)));
        // Also validate aggregate monitoring and waiting quantities before touching real inventory.
        var outputs = new LinkedHashMap<AEKey, ExactCount>();
        plan.tasks().forEach((pattern,n) -> pattern.getOutputs().forEach(output ->
                outputs.merge(output.what(), n.multiply(output.amount()), ExactCount::add)));
        outputs.values().forEach(ExactPlanBridge::exactLong);
        plan.surplus().values().forEach(ExactPlanBridge::exactLong);
        return new CraftingPlan(new GenericStack(plan.output(), exactLong(plan.amount())), exactLong(plan.bytes()),
                plan.simulation(), plan.multiplePaths(), counter(plan.used()), counter(plan.emitted()), counter(plan.missing()), times);
    }
    private static KeyCounter counter(Map<AEKey, ExactCount> exact) {
        var result = new KeyCounter();
        exact.forEach((key,n) -> result.set(key, exactLong(n)));
        return result;
    }
    private static long exactLong(ExactCount n) {
        long value = n.asLong().orElseThrow(() -> new IllegalArgumentException("Plan quantity exceeds the selected CPU execution interface"));
        if (value < 0) throw new IllegalArgumentException("Negative plan quantity");
        return value;
    }
}
