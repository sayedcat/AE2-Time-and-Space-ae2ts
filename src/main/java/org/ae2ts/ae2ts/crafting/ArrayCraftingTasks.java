package org.ae2ts.ae2ts.crafting;

import java.util.*;
import appeng.api.crafting.IPatternDetails;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;
import org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor;

public final class ArrayCraftingTasks {
    private static final int PROBES_PER_PASS=64;
    private static final Map<ExecutingCraftingJob,Scan> SCANS=new WeakHashMap<>();
    private static final Map<ExecutingCraftingJob,Scan> BULK_SCANS=new WeakHashMap<>();
    private static final class Scan {
        List<IPatternDetails> keys;int cursor;
        Scan(Map<IPatternDetails,?> tasks){keys=List.copyOf(tasks.keySet());}
    }
    private ArrayCraftingTasks(){}
    public static <V> Set<Map.Entry<IPatternDetails,V>> entries(CraftingCpuLogic logic,Map<IPatternDetails,V> tasks){
        return entries(logic,tasks,false);
    }
    public static <V> Set<Map.Entry<IPatternDetails,V>> entries(CraftingCpuLogic logic,Map<IPatternDetails,V> tasks,boolean bulk){
        var access=(CraftingCpuLogicAccessor)logic;
        var host=((TimeArrayCpuBridge)(Object)access.ae2ts$getCluster()).ae2ts$arrayHost();
        var job=access.ae2ts$getJob();if(job==null||!bulk&&host==null)return tasks.entrySet();
        var scan=(bulk?BULK_SCANS:SCANS).computeIfAbsent(job,j->new Scan(tasks));
        // Native jobs only remove completed tasks; compact a mostly stale snapshot.
        if(tasks.size()>scan.keys.size()||tasks.size()<scan.keys.size()/2){scan.keys=List.copyOf(tasks.keySet());scan.cursor=0;}
        return new AbstractSet<>(){
            public int size(){return tasks.size();}
            public Iterator<Map.Entry<IPatternDetails,V>> iterator(){return new Iterator<>(){
                int probes;IPatternDetails next,last;V lastValue;
                private void advance(){
                    while(next==null&&probes<Math.min(PROBES_PER_PASS,scan.keys.size())&&ArrayDispatchWork.available(host)){
                        var key=scan.keys.get(Math.floorMod(scan.cursor++,scan.keys.size()));probes++;
                        if(tasks.containsKey(key))next=key;
                    }
                }
                public boolean hasNext(){advance();return next!=null;}
                public Map.Entry<IPatternDetails,V> next(){
                    advance();if(next==null)throw new NoSuchElementException();last=next;next=null;lastValue=tasks.get(last);
                    return new AbstractMap.SimpleImmutableEntry<>(last,lastValue);
                }
                public void remove(){if(last==null)throw new IllegalStateException();tasks.remove(last,lastValue);last=null;}
            };}
        };
    }
}
