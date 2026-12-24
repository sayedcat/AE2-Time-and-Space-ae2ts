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
    private final Iterator<AEKey> keys;
    private final Map<AEKey,LinkedHashSet<IPatternDetails>> building=new LinkedHashMap<>();
    private Map<AEKey,List<IPatternDetails>> ready;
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
    boolean step(ICraftingService service,int maximumKeys){
        if(ready!=null)return true;
        if(keys.hasNext()){
            if(++scanned>maximumKeys)throw new ExactCraftingPlanner.BudgetExceeded("Time recipe catalog resource limit exceeded: "+maximumKeys);
            for(var pattern:service.getCraftingFor(keys.next()))for(var out:pattern.getOutputs())
                building.computeIfAbsent(out.what(),k->new LinkedHashSet<>()).add(pattern);
            return false;
        }
        var snapshot=new LinkedHashMap<AEKey,List<IPatternDetails>>();building.forEach((key,patterns)->snapshot.put(key,List.copyOf(patterns)));
        ready=Map.copyOf(snapshot);building.clear();return true;
    }
    List<IPatternDetails> patterns(AEKey key){return ready.getOrDefault(key,List.of());}
    int scanned(){return scanned;}
}
