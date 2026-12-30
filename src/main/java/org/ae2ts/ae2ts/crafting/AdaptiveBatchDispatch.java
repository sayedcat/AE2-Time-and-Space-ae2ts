package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingCPU;
import java.util.*;

public final class AdaptiveBatchDispatch {
    private static final Map<ICraftingCPU,Map<Object,Map<Object,State>>> CPUS=new WeakHashMap<>();
    static final class State {
        long base,target,blocked=Long.MIN_VALUE,last=Long.MIN_VALUE;
    }
    private static State state(ICraftingCPU cpu,Object receiver,Object pattern,long tick){
        var routes=CPUS.computeIfAbsent(cpu,k->new WeakHashMap<>());
        var key=receiver instanceof EulerBatchDispatch.Receiver r?r.routeKey():receiver;
        var patterns=routes.computeIfAbsent(key,k->new WeakHashMap<>());
        var s=patterns.computeIfAbsent(pattern,k->new State());
        long base=CpuDispatchCapacity.batchCopies(cpu);
        if(s.base!=base||tick<s.last||s.last!=Long.MIN_VALUE&&tick-s.last>200){
            s.base=base;s.target=base;s.blocked=Long.MIN_VALUE;
        }
        s.last=tick;return s;
    }
    public static boolean enabled(ICraftingCPU cpu){
        return CpuDispatchCapacity.isAe2tsCpu(cpu);
    }
    public static boolean blocked(ICraftingCPU cpu,Object receiver,Object pattern,long tick){
        var routes=CPUS.get(cpu);
        if(routes==null)return false;
        var key=receiver instanceof EulerBatchDispatch.Receiver r?r.routeKey():receiver;
        var patterns=routes.get(key);
        var s=patterns==null?null:patterns.get(pattern);
        return s!=null&&s.blocked==tick&&s.base==CpuDispatchCapacity.batchCopies(cpu);
    }
    public static long request(ICraftingCPU cpu,Object receiver,Object pattern,long available,long tick){
        if(available<=0)return 0;
        if(!enabled(cpu))return blocked(cpu,receiver,pattern,tick)?0:Math.min(available,CpuDispatchCapacity.batchCopies(cpu));
        return request(state(cpu,receiver,pattern,tick),available,tick);
    }
    static long request(State s,long available,long tick){return s.blocked==tick?0:Math.min(available,s.target);}
    public static void feedback(ICraftingCPU cpu,Object receiver,Object pattern,long offered,long accepted,long tick){
        if(offered<=0)return;
        if(accepted<0||accepted>offered)throw new IllegalArgumentException("Invalid adaptive batch acceptance");
        if(enabled(cpu))feedback(state(cpu,receiver,pattern,tick),offered,accepted,tick);
        else if(accepted==0)state(cpu,receiver,pattern,tick).blocked=tick;
    }
    static void feedback(State s,long offered,long accepted,long tick){
        if(accepted<offered){
            s.target=Math.max(1,accepted==0?offered/2:accepted);
            // A partial handoff made progress. Only a zero-progress route must wait.
            if(accepted==0)s.blocked=tick;
        }else if(offered>=s.target){
            long ceiling=s.base>Long.MAX_VALUE/s.base?Long.MAX_VALUE:s.base*s.base;
            s.target=Math.min(ceiling,s.target>Long.MAX_VALUE/2?Long.MAX_VALUE:s.target*2);
        }
    }
    private AdaptiveBatchDispatch(){}
}
