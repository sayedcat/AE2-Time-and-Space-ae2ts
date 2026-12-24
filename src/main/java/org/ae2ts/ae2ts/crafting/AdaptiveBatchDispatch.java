package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingCPU;
import java.util.*;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;

public final class AdaptiveBatchDispatch {
    private static final Map<ICraftingCPU,Map<Object,Map<Object,State>>> CPUS=new WeakHashMap<>();
    static final class State {
        long base,target,blocked=Long.MIN_VALUE,last=Long.MIN_VALUE;
    }
    private static State state(ICraftingCPU cpu,Object receiver,Object pattern,long tick){
        var routes=CPUS.computeIfAbsent(cpu,k->new WeakHashMap<>());
        var patterns=routes.computeIfAbsent(receiver,k->new WeakHashMap<>());
        var s=patterns.computeIfAbsent(pattern,k->new State());
        long base=CpuDispatchCapacity.batchCopies(cpu);
        if(s.base!=base||tick<s.last||s.last!=Long.MIN_VALUE&&tick-s.last>200){
            s.base=base;s.target=base;s.blocked=Long.MIN_VALUE;
        }
        s.last=tick;return s;
    }
    private static boolean enabled(ICraftingCPU cpu){
        return cpu instanceof TimeArrayCpuBridge bridge&&bridge.ae2ts$arrayHost()!=null
                ||cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge brain&&brain.ae2ts$getHost()!=null;
    }
    public static long request(ICraftingCPU cpu,Object receiver,Object pattern,long available,long tick){
        if(available<=0)return 0;
        if(!enabled(cpu))return Math.min(available,CpuDispatchCapacity.batchCopies(cpu));
        return request(state(cpu,receiver,pattern,tick),available,tick);
    }
    static long request(State s,long available,long tick){return s.blocked==tick?0:Math.min(available,s.target);}
    public static void feedback(ICraftingCPU cpu,Object receiver,Object pattern,long offered,long accepted,long tick){
        if(!enabled(cpu)||offered<=0)return;
        if(accepted<0||accepted>offered)throw new IllegalArgumentException("Invalid adaptive batch acceptance");
        feedback(state(cpu,receiver,pattern,tick),offered,accepted,tick);
    }
    static void feedback(State s,long offered,long accepted,long tick){
        if(accepted<offered){
            s.target=Math.max(1,accepted==0?offered/2:accepted);s.blocked=tick;
        }else if(offered>=s.target){
            long ceiling=s.base>Long.MAX_VALUE/s.base?Long.MAX_VALUE:s.base*s.base;
            s.target=Math.min(ceiling,s.target>Long.MAX_VALUE/2?Long.MAX_VALUE:s.target*2);
        }
    }
    private AdaptiveBatchDispatch(){}
}
