package org.ae2ts.ae2ts.crafting.amount;

import java.util.LinkedHashMap;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.crafting.execution.CraftingCpuHelper;
import appeng.crafting.inv.ListCraftingInventory;
import org.ae2ts.ae2ts.crafting.MachineReflection;

public final class ExactImmediate {
    private ExactImmediate(){}
    public static boolean pending(Object logic,IPatternDetails pattern){
        return pending(logic,pattern,false,null);
    }
    public static boolean pendingInternal(Object logic,IPatternDetails pattern,
            java.util.function.BiPredicate<IPatternDetails,KeyCounter[]> paidQueue){
        return pending(logic,pattern,true,paidQueue);
    }
    private static boolean pending(Object logic,IPatternDetails pattern,boolean internal,
            java.util.function.BiPredicate<IPatternDetails,KeyCounter[]> paidQueue){
        if(!internal&&pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern)return false;
        if(!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(ExactCpuJob.cpu(logic)))return false;
        var job=ExactCpuJob.get(logic);if(job==null||job.recovering)return false;
        boolean ordered=job.ordered();
        if(ordered&&(!job.waiting.isEmpty()||!pattern.equals(job.orderedPattern())||!internal&&!job.infinite.isEmpty()
                ||job.dispatchFailed||(boolean)MachineReflection.call(logic,"isJobSuspended")))return false;
        var times=job.tasks.getOrDefault(pattern,ExactCount.ZERO);
        if(ordered)times=times.min(job.orderedCount());
        if(times.isZero())return false;
        var grid=ExactCpuJob.grid(logic);if(grid==null)return false;
        var source=ExactCpuJob.source(logic);
        var storage=grid.getStorageService().getInventory();
        var validInfinite=new java.util.HashSet<AEKey>();
        var scratch=new ListCraftingInventory(k->{});
        job.inventory.forEach((k,n)->scratch.list.set(k,ExactCpuJob.display(n)));
        for(var k:job.infinite)if(storage.extract(k,Long.MAX_VALUE,Actionable.SIMULATE,source)==Long.MAX_VALUE){
            validInfinite.add(k);scratch.list.set(k,Long.MAX_VALUE);
        }
        var outputs=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,ExactCpuJob.level(logic),outputs,containers);
        if(slots==null)return false;
        var inputs=new KeyCounter();for(var slot:slots)inputs.addAll(slot);
        if(internal&&pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern){
            var step=org.ae2ts.ae2ts.spatial.EquivalentMatter.prepare(pattern,job.inventory,validInfinite,ExactCpuJob.level(logic));
            if(step==null)return false;
            inputs=step.inputs();outputs=step.products();containers.clear();
        }
        if(inputs.isEmpty())return false;
        for(var in:inputs){
            if(in.getLongValue()<=0)return false;
            // Missing infinite sources pause this step, even if an old display projection remains.
            if(job.infinite.contains(in.getKey())&&!validInfinite.contains(in.getKey()))return false;
            if(!validInfinite.contains(in.getKey())){
                var held=job.inventory.getOrDefault(in.getKey(),ExactCount.ZERO);
                if(held.compareTo(ExactCount.of(in.getLongValue()))<0)return false;
                long net=internal?in.getLongValue()-outputs.get(in.getKey())-containers.get(in.getKey()):in.getLongValue();
                if(net>0)times=times.min(held.subtract(in.getLongValue()).divideFloor(net).add(1));
            }
        }
        if(times.isZero())return false;
        outputs.addAll(containers);
        // Paid nucleus/cube equations move into a CPU-owned native ledger; they retain all fees.
        if(internal&&paidQueue!=null&&org.ae2ts.ae2ts.crafting.InternalCpuSettlement.paidPattern(logic,pattern)){
            long copies=times.transferAmount(Long.MAX_VALUE);
            for(var in:inputs)copies=Math.min(copies,Long.MAX_VALUE/in.getLongValue());
            if(copies<=0)return false;
            var actual=new KeyCounter();for(var in:inputs)actual.add(in.getKey(),Math.multiplyExact(copies,in.getLongValue()));
            if(!paidQueue.test(pattern,new KeyCounter[]{actual}))return false;
            var count=ExactCount.of(copies);
            for(var in:inputs)if(!validInfinite.contains(in.getKey()))ExactCpuJob.add(job.inventory,in.getKey(),count.multiply(-in.getLongValue()));
            ExactCpuJob.add(job.tasks,pattern,count.multiply(-1));if(ordered)job.orderedDispatched(count);
            for(var out:pattern.getOutputs())ExactCpuJob.add(job.waiting,out.what(),count.multiply(out.amount()));
            job.revision++;ExactCpuJob.dirty(logic);return true;
        }
        var inventory=new LinkedHashMap<>(job.inventory);
        var keys=new java.util.LinkedHashSet<>(inputs.keySet());keys.addAll(outputs.keySet());
        for(var key:keys){long cost=validInfinite.contains(key)?0:inputs.get(key);ExactCpuJob.add(inventory,key,times.multiply(outputs.get(key)-cost));}
        var remaining=job.remaining;
        // Validate all arithmetic before committing; generated intermediate counts never enter KeyCounter.
        for(var out:outputs){
            if(out.getLongValue()<=0)return false;
            var count=times.multiply(out.getLongValue());
            if(!ordered&&out.getKey().equals(job.output))remaining=remaining.subtract(count.min(remaining));
        }
        var taskLeft=job.tasks.get(pattern).subtract(times);
        job.inventory.clear();job.inventory.putAll(inventory);
        if(taskLeft.isZero())job.tasks.remove(pattern);else job.tasks.put(pattern,taskLeft);
        if(ordered)job.orderedDispatched(times);
        job.remaining=remaining;
        for(var in:inputs)ExactCpuJob.changed(logic,in.getKey());
        for(var out:outputs)ExactCpuJob.changed(logic,out.getKey());
        if(!remaining.isZero())MachineReflection.call(ExactCpuJob.cpu(logic),"updateOutput",new GenericStack(job.output,ExactCpuJob.display(remaining)));
        ExactCpuJob.dirty(logic);return true;
    }
    public static void finishIfComplete(Object logic){
        var job=ExactCpuJob.get(logic);
        if(job!=null&&!job.recovering&&job.ordered()){job.completeOrdered(logic);return;}
        if(job!=null&&!job.recovering&&job.remaining.isZero()){
            MachineReflection.call(logic,"finishJob",true);
            MachineReflection.call(ExactCpuJob.cpu(logic),"updateOutput",(Object)null);
        }
    }
}
