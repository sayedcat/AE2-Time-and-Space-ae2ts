package org.ae2ts.ae2ts.crafting;

import java.util.UUID;
import java.util.function.Supplier;
import appeng.api.networking.IGrid;
import org.ae2ts.ae2ts.crafting.amount.ExactCpuJob;

/** Propagates ownership only during a synchronous, real CPU-to-provider handoff. */
public final class ImmediateOrderContext {
    private static final ThreadLocal<UUID> OWNER = new ThreadLocal<>();
    public static UUID owner(){return OWNER.get();}
    public static <T> T dispatch(UUID owner, Object provider, appeng.api.crafting.IPatternDetails pattern,
            appeng.api.stacks.KeyCounter[] unit, long copies, Supplier<T> action) {
        return dispatch(owner, () -> org.ae2ts.ae2ts.crafting.amount.PlannerDelivery.observe(
                owner, provider, pattern, unit, copies, action));
    }
    public static <T> T dispatch(UUID owner,Supplier<T> action){
        var previous=OWNER.get();
        try{if(owner==null)OWNER.remove();else OWNER.set(owner);return action.get();}
        finally{if(previous==null)OWNER.remove();else OWNER.set(previous);}
    }
    public static boolean requested(IGrid grid,UUID owner){
        return owner!=null&&requestedOwners(grid).contains(owner);
    }
    public static java.util.Set<UUID> requestedOwners(IGrid grid){
        var result=new java.util.HashSet<UUID>();
        if(grid==null)return result;
        for(var cpu:grid.getCraftingService().getCpus()){
            if(!ImmediateExecutionAccess.allowed(cpu))continue;
            var logic=ExactCpuJob.logic(cpu);
            if(!(logic instanceof ImmediateExecutionBridge bridge)||!bridge.ae2ts$isImmediateExecutionRequested())continue;
            var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(logic,"getLastLink");
            if(link!=null&&!link.isCanceled()
                    &&!(boolean)MachineReflection.call(logic,"isJobSuspended"))result.add(link.getCraftingID());
        }
        return result;
    }
    private ImmediateOrderContext(){}
}
