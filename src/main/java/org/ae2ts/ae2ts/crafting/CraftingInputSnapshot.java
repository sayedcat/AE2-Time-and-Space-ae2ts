package org.ae2ts.ae2ts.crafting;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.crafting.inv.ICraftingInventory;
import java.util.HashMap;
import java.util.Map;

public final class CraftingInputSnapshot implements ICraftingInventory {
    private final ICraftingInventory source;
    private final Map<AEKey,Long> amounts=new HashMap<>();

    public CraftingInputSnapshot(ICraftingInventory source){this.source=source;}

    private long amount(AEKey key){
        return amounts.computeIfAbsent(key,k->Math.max(0,source.extract(k,Long.MAX_VALUE,Actionable.SIMULATE)));
    }
    @Override public long extract(AEKey key,long requested,Actionable mode){
        long available=amount(key),taken=Math.min(available,Math.max(0,requested));
        if(mode==Actionable.MODULATE)amounts.put(key,available-taken);
        return taken;
    }
    @Override public void insert(AEKey key,long count,Actionable mode){
        if(mode==Actionable.MODULATE)amounts.put(key,Math.addExact(amount(key),count));
    }
    @Override public Iterable<AEKey> findFuzzyTemplates(AEKey key){
        // CraftingCpuHelper only reinserts keys previously extracted from this source.
        // Keep AE's original fuzzy index and ordering, including component variants.
        return source.findFuzzyTemplates(key);
    }
}
