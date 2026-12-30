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
    /** User-selected direct settlement: encoded pattern is the equation, real CPU stock pays it. */
    public static boolean direct(Object logic,IPatternDetails pattern){
        if(!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(ExactCpuJob.cpu(logic)))return false;
        var job=ExactCpuJob.get(logic);
        if(job==null||!job.internallyReady()||(boolean)MachineReflection.call(logic,"isJobSuspended"))return false;
        if(job.ordered()&&(!job.waiting.isEmpty()||!pattern.equals(job.orderedPattern())))return false;
        var times=job.tasks.getOrDefault(pattern,ExactCount.ZERO);if(job.ordered())times=times.min(job.orderedCount());
        if(times.isZero())return false;
        var grid=ExactCpuJob.grid(logic);if(grid==null)return false;
        var storage=grid.getStorageService().getInventory();var source=ExactCpuJob.source(logic);
        var scratch=new ListCraftingInventory(k->{});job.inventory.forEach((k,n)->scratch.list.set(k,ExactCpuJob.display(n)));
        var live=new java.util.HashSet<AEKey>();
        for(var key:job.infinite)if(storage.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source)==Long.MAX_VALUE){live.add(key);scratch.list.set(key,Long.MAX_VALUE);}
        var outputs=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,ExactCpuJob.level(logic),outputs,containers);
        if(slots==null)return false;
        var inputs=new KeyCounter();for(var slot:slots)inputs.addAll(slot);if(inputs.isEmpty())return false;
        if(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.finalStep(job,pattern)){
            if(pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern){
                var verified=org.ae2ts.ae2ts.spatial.EquivalentMatter.prepare(pattern,job.inventory,live,ExactCpuJob.level(logic));
                if(verified==null)return false;
                inputs=verified.inputs();outputs=verified.products();containers.clear();
            }else{
                if(org.ae2ts.ae2ts.crafting.ServerInstantRecipes.match(ExactCpuJob.level(logic),pattern).kind()!=org.ae2ts.ae2ts.crafting.ServerInstantRecipes.Kind.INTERNAL
                        ||!org.ae2ts.ae2ts.crafting.ServerInstantRecipes.samePatternInputs(pattern,inputs))return false;
            }
        }
        outputs.addAll(containers);if(outputs.isEmpty())return false;
        for(var in:inputs){
            if(in.getLongValue()<=0)return false;
            if(job.infinite.contains(in.getKey())&&!live.contains(in.getKey()))return false;
            if(!live.contains(in.getKey())){
                var held=job.inventory.getOrDefault(in.getKey(),ExactCount.ZERO);if(held.compareTo(ExactCount.of(in.getLongValue()))<0)return false;
                long net=in.getLongValue()-outputs.get(in.getKey());
                if(net>0)times=times.min(held.subtract(in.getLongValue()).divideFloor(net).add(1));
            }else times=times.min(ExactCount.of(Long.MAX_VALUE/in.getLongValue()));
        }
        if(times.isZero())return false;
        var inventory=new LinkedHashMap<>(job.inventory);var keys=new java.util.LinkedHashSet<>(inputs.keySet());keys.addAll(outputs.keySet());
        for(var key:keys){
            var cost=times.multiply(inputs.get(key));
            if(live.contains(key))cost=cost.min(job.inventory.getOrDefault(key,ExactCount.ZERO));
            ExactCpuJob.add(inventory,key,times.multiply(outputs.get(key)).subtract(cost));
        }
        var remaining=job.remaining;
        for(var out:outputs){if(out.getLongValue()<=0)return false;if(!job.ordered()&&out.getKey().equals(job.output))remaining=remaining.subtract(times.multiply(out.getLongValue()).min(remaining));}
        var drawn=new KeyCounter();
        for(var key:live)if(inputs.get(key)>0){
            long needed=times.multiply(inputs.get(key)).transferAmount(Long.MAX_VALUE);
            long held=job.inventory.getOrDefault(key,ExactCount.ZERO).transferAmount(needed);long amount=needed-held;
            long got=amount==0?0:storage.extract(key,amount,Actionable.MODULATE,source);
            if(got>0)drawn.add(key,got);
            if(got!=amount){refund(job,storage,source,drawn);return false;}
        }
        job.inventory.clear();job.inventory.putAll(inventory);ExactCpuJob.add(job.tasks,pattern,times.multiply(-1));
        if(job.ordered())job.orderedDispatched(times);job.remaining=remaining;job.revision++;
        for(var key:keys)ExactCpuJob.changed(logic,key);
        if(!remaining.isZero())ExactCpuJob.updateOutput(logic,new GenericStack(job.output,ExactCpuJob.display(remaining)));
        ExactCpuJob.dirty(logic);return true;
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
        if(internal&&paidQueue!=null&&!(pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern)){
            if(!org.ae2ts.ae2ts.crafting.ServerInstantRecipes.samePatternInputs(pattern,inputs))return false;
            long copies=times.transferAmount(Long.MAX_VALUE);
            for(var in:inputs)copies=Math.min(copies,Long.MAX_VALUE/in.getLongValue());
            if(copies<=0)return false;
            var actual=new KeyCounter();for(var in:inputs)actual.add(in.getKey(),Math.multiplyExact(copies,in.getLongValue()));
            // A simulated infinite source is availability, never ownership. Draw real stock
            // before transferring this batch, refund a short extraction without committing.
            var drawn=new KeyCounter();boolean enough=true;
            for(var in:actual)if(validInfinite.contains(in.getKey())){
                long held=job.inventory.getOrDefault(in.getKey(),ExactCount.ZERO).transferAmount(in.getLongValue());
                long need=in.getLongValue()-held;
                long got=need==0?0:storage.extract(in.getKey(),need,Actionable.MODULATE,source);
                if(got>0)drawn.add(in.getKey(),got);if(got!=need){enough=false;break;}
            }
            if(!enough){refund(job,storage,source,drawn);return false;}
            if(!paidQueue.test(pattern,new KeyCounter[]{actual})){
                refund(job,storage,source,drawn);
                return false;
            }else{
            var count=ExactCount.of(copies);
            for(var in:inputs){var debit=count.multiply(in.getLongValue()).subtract(drawn.get(in.getKey()));if(!debit.isZero())ExactCpuJob.add(job.inventory,in.getKey(),debit.multiply(-1));}
            ExactCpuJob.add(job.tasks,pattern,count.multiply(-1));if(ordered)job.orderedDispatched(count);
            for(var out:pattern.getOutputs())ExactCpuJob.add(job.waiting,out.what(),count.multiply(out.amount()));
            job.revision++;ExactCpuJob.dirty(logic);return true;
            }
        }
        // Native crafting was validated by EquivalentMatter.prepare above. Paid machine queues
        // validate their own recipe in accept(). All other processing needs real recipe proof.
        if(!(internal&&pattern instanceof appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern)
                &&!org.ae2ts.ae2ts.crafting.ImmediateExecution.validInternalProcessing(grid,pattern))return false;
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
    private static void refund(ExactCpuJob job,appeng.api.storage.MEStorage storage,appeng.api.networking.security.IActionSource source,KeyCounter drawn){
        for(var e:drawn){long back=storage.insert(e.getKey(),e.getLongValue(),Actionable.MODULATE,source);if(back<e.getLongValue())ExactCpuJob.add(job.inventory,e.getKey(),ExactCount.of(e.getLongValue()-back));}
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
