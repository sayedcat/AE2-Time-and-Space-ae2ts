package org.ae2ts.ae2ts.crafting;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.spatial.EquivalentMatter;

public final class EquivalentOptionalCpu {
    private EquivalentOptionalCpu(){}
    public static void tick(Object logic){
        if(ExactCpuJob.get(logic)!=null)return;
        var cpu=new ImmediateCpu((ICraftingCPU)MachineReflection.get(logic,"cpu"),logic);
        if(cpu.job()==null||!cpu.active()||cpu.link()==null||cpu.link().isCanceled()
                ||(boolean)MachineReflection.call(logic,"isJobSuspended"))return;
        var grid=cpu.grid();if(grid==null||!EquivalentMatter.available(grid))return;
        var job=cpu.job();
        // The addon owns the closed-loop seed and cancellation ledger.
        if(cpu.timeWheel&&((boolean)MachineReflection.get(job,"closedLoopJob")||(boolean)MachineReflection.get(job,"softCancelling")))return;
        int steps=0;boolean progressed;
        do {
            progressed=false;
            for(var entry:new ArrayList<>(cpu.tasks(job).entrySet())){
                if(steps++>=512||cpu.job()!=job)return;
                var pattern=entry.getKey();long pending=cpu.count(entry.getValue());
                if(pending<=0||EquivalentMatter.route(grid,pattern)==null)continue;
                var stock=new LinkedHashMap<AEKey,ExactCount>();for(var e:cpu.inventory().list)stock.put(e.getKey(),ExactCount.of(e.getLongValue()));
                var step=EquivalentMatter.prepare(pattern,stock,Set.of(),cpu.level());if(step==null)continue;
                long count=EquivalentMatter.copies(step,stock,Set.of(),ExactCount.of(pending)).transferAmount(Long.MAX_VALUE);
                var primary=pattern.getPrimaryOutput().what();if(step.inputs().get(primary)>0)count=Math.min(count,1);
                for(var out:step.products()){
                    count=Math.min(count,(Long.MAX_VALUE-cpu.waiting(out.getKey()))/out.getLongValue());
                    count=Math.min(count,(Long.MAX_VALUE-cpu.inventory().list.get(out.getKey()))/out.getLongValue());
                }
                if(count<=0)continue;
                var after=EquivalentMatter.apply(step,stock,Set.of(),ExactCount.of(count));
                for(var key:stock.keySet())if(!key.equals(primary))cpu.inventory().list.set(key,after.getOrDefault(key,ExactCount.ZERO).asLong().orElseThrow());
                for(var out:step.products())if(!out.getKey().equals(primary)&&!stock.containsKey(out.getKey()))cpu.inventory().list.set(out.getKey(),after.get(out.getKey()).asLong().orElseThrow());
                if(stock.containsKey(primary))cpu.inventory().list.set(primary,stock.get(primary).subtract(ExactCount.of(step.inputs().get(primary)).multiply(count)).asLong().orElseThrow());
                cpu.inventory().list.removeZeros();
                cpu.count(entry.getValue(),pending-count);if(pending==count)cpu.tasks(job).remove(pattern);cpu.taskChanged(job,pattern,count);
                for(var out:step.products()){
                    long remainder=out.getLongValue()-(out.getKey().equals(primary)?pattern.getPrimaryOutput().amount():0);
                    if(remainder>0){cpu.addMaxItems(job,out.getKey(),remainder*count);
                        MachineReflection.call(MachineReflection.get(job,"timeTracker"),"decrementItems",remainder*count,out.getKey().getType());}
                }
                long produced=step.products().get(primary)*count;cpu.addWaiting(job,primary,produced);
                long rest=produced-cpu.insert(primary,produced);
                if(rest>0){var source=(IActionSource)MachineReflection.call(cpu.cpu,"getSrc");
                    long inserted=grid.getStorageService().getInventory().insert(primary,rest,Actionable.MODULATE,source);
                    if(inserted<rest)cpu.inventory().insert(primary,rest-inserted,Actionable.MODULATE);}
                for(var key:step.inputs().keySet())cpu.changed(key);for(var key:step.products().keySet())cpu.changed(key);
                cpu.dirty();progressed=true;
            }
        }while(progressed&&steps<512);
    }
}
