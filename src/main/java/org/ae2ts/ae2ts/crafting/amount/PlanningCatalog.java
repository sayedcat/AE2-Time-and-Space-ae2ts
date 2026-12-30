package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.stacks.AEKey;
import appeng.me.service.CraftingService;
import appeng.me.service.helpers.NetworkCraftingProviders;
import java.util.*;
import org.ae2ts.ae2ts.mixin.CraftingServiceAccessor;

/** Server-thread recipe metadata only. Never caches material quantities, permissions or providers to dispatch to. */
final class PlanningCatalog {
    private static final Map<NetworkCraftingProviders,PlanningCatalog> CACHE=new WeakHashMap<>();
    private final long version;
    private Iterator<AEKey> keys;
    // Most outputs have one producer. Allocate a deduplicating set only for alternatives.
    private final Map<AEKey,Collection<IPatternDetails>> index=new HashMap<>();
    private int scanned;
    static PlanningCatalog open(ICraftingService service){
        if(service instanceof CraftingService nativeService){
            var providers=((CraftingServiceAccessor)nativeService).ae2ts$getProviders();
            long version=((PlanningCatalogVersion)providers).ae2ts$catalogVersion();
            var catalog=CACHE.get(providers);
            if(catalog==null||catalog.version!=version){catalog=new PlanningCatalog(service,version);CACHE.put(providers,catalog);}
            return catalog;
        }
        return new PlanningCatalog(service,0);
    }
    private PlanningCatalog(ICraftingService service,long version){
        this.version=version;keys=List.copyOf(service.getCraftables(k->true)).iterator();
    }
    boolean current(ICraftingService service){
        if(!(service instanceof CraftingService nativeService))return true;
        var providers=((CraftingServiceAccessor)nativeService).ae2ts$getProviders();
        return version==((PlanningCatalogVersion)providers).ae2ts$catalogVersion();
    }
    private void add(AEKey key,IPatternDetails pattern){
        var existing=index.get(key);
        if(existing==null){index.put(key,List.of(pattern));return;}
        if(existing instanceof List<?>){
            if(existing.contains(pattern))return;
            existing=new LinkedHashSet<>(existing);
            index.put(key,existing);
        }
        existing.add(pattern);
    }
    boolean step(ICraftingService service,int maximumKeys){
        if(keys==null)return true;
        if(keys.hasNext()){
            if(++scanned>maximumKeys)throw new ExactCraftingPlanner.BudgetExceeded("Time recipe catalog resource limit exceeded: "+maximumKeys);
            for(var pattern:service.getCraftingFor(keys.next()))for(var out:pattern.getOutputs())
                add(out.what(),pattern);
            return false;
        }
        // Release the scan keys without copying every output on a single server tick.
        keys=null;return true;
    }
    List<IPatternDetails> patterns(AEKey key){
        var patterns=index.get(key);
        if(patterns==null)return List.of();
        if(patterns instanceof List<IPatternDetails> list)return list;
        var frozen=List.copyOf(patterns);
        index.put(key,frozen);
        return frozen;
    }
    int scanned(){return scanned;}
}
