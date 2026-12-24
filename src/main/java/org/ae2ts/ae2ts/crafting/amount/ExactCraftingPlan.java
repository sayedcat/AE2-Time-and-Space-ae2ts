package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ExactCraftingPlan(AEKey output, ExactCount amount, ExactCount bytes,
        Map<AEKey, ExactCount> used, Map<AEKey, ExactCount> missing,
        Map<AEKey, ExactCount> emitted, Map<IPatternDetails, ExactCount> tasks,
        Map<AEKey, ExactCount> surplus, boolean multiplePaths,
        Map<AEKey, ExactCount> infiniteCompletion, java.util.Set<AEKey> infiniteKeys,
        java.util.List<ExactSchedule.Part> schedule) {
    public ExactCraftingPlan {
        used = immutable(used); missing = immutable(missing); emitted = immutable(emitted);
        tasks = immutable(tasks); surplus = immutable(surplus);
        infiniteCompletion = immutable(infiniteCompletion); infiniteKeys = java.util.Set.copyOf(infiniteKeys);
        schedule=java.util.List.copyOf(schedule);
    }
    public ExactCraftingPlan(AEKey output,ExactCount amount,ExactCount bytes,Map<AEKey,ExactCount> used,
            Map<AEKey,ExactCount> missing,Map<AEKey,ExactCount> emitted,Map<IPatternDetails,ExactCount> tasks,
            Map<AEKey,ExactCount> surplus,boolean multiplePaths,Map<AEKey,ExactCount> completion,java.util.Set<AEKey> infinite){
        this(output,amount,bytes,used,missing,emitted,tasks,surplus,multiplePaths,completion,infinite,java.util.List.of());
    }
    public ExactCraftingPlan(AEKey output, ExactCount amount, ExactCount bytes,
            Map<AEKey,ExactCount> used, Map<AEKey,ExactCount> missing, Map<AEKey,ExactCount> emitted,
            Map<IPatternDetails,ExactCount> tasks, Map<AEKey,ExactCount> surplus, boolean multiplePaths) {
        this(output,amount,bytes,used,missing,emitted,tasks,surplus,multiplePaths,Map.of(),java.util.Set.of());
    }
    private static <K> Map<K, ExactCount> immutable(Map<K, ExactCount> map) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(map));
    }
    public boolean simulation() { return missing.values().stream().anyMatch(n -> n.signum() > 0); }
}
