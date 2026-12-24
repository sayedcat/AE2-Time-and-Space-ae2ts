package org.ae2ts.ae2ts.crafting;

import appeng.api.config.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.*;
import appeng.crafting.execution.*;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.crafting.inv.ICraftingInventory;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.me.service.CraftingService;
import java.util.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.mixin.*;

/** Arithmetic handoffs to providers with an explicit bulk ownership contract. */
public final class EulerBatchDispatch {
    private EulerBatchDispatch(){}
    public interface Receiver extends ICraftingProvider {
        long capacity(IPatternDetails pattern);
        long pushCopies(IPatternDetails pattern,KeyCounter[] template,long copies);
    }
    private record Offer(KeyCounter[] slots,KeyCounter inputs,KeyCounter outputs,long copies,double power){}
    private static TimeArrayCraftingCpu host(CraftingCpuLogic logic){
        Object cluster=((CraftingCpuLogicAccessor)logic).ae2ts$getCluster();
        return cluster instanceof TimeArrayCpuBridge bridge?bridge.ae2ts$arrayHost():null;
    }
    private static boolean eligible(IPatternDetails pattern){
        return pattern.getClass()==AEProcessingPattern.class||org.ae2ts.ae2ts.compat.UselessEulerBatch.eligible(pattern);
    }
    private static Offer offer(IPatternDetails pattern,Map<AEKey,ExactCount> inventory,
            net.minecraft.world.level.Level level,long maximum){
        if(maximum<1||!(eligible(pattern)||org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.eligible(pattern,level)))return null;
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.reusable(pattern,level))return null;
        var scratch=new ListCraftingInventory(k->{});
        inventory.forEach((key,n)->scratch.list.set(key,n.max(ExactCount.ZERO).transferAmount(Long.MAX_VALUE)));
        return offer(pattern,scratch,level,maximum);
    }
    private static Offer offer(IPatternDetails pattern,ICraftingInventory inventory,
            net.minecraft.world.level.Level level,long maximum){
        if(maximum<1||!(eligible(pattern)||org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.eligible(pattern,level)))return null;
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.reusable(pattern,level))return null;
        var scratch=new CraftingInputSnapshot(inventory);
        var outputs=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,level,outputs,containers);
        if(slots==null||!containers.isEmpty())return null;
        var inputs=new KeyCounter();for(var slot:slots)inputs.addAll(slot);
        if(inputs.isEmpty()||outputs.isEmpty())return null;
        long copies=maximum;
        for(var in:inputs){
            long unit=in.getLongValue();if(unit<=0||outputs.get(in.getKey())>0)return null;
            copies=Math.min(copies,Long.MAX_VALUE/unit);
            copies=Math.min(copies,inventory.extract(in.getKey(),Long.MAX_VALUE,Actionable.SIMULATE)/unit);
        }
        for(var out:outputs){if(out.getLongValue()<=0)return null;copies=Math.min(copies,Long.MAX_VALUE/out.getLongValue());}
        double power=CraftingCpuHelper.calculatePatternPower(slots);
        return copies<1||!Double.isFinite(power)||power<=0?null:new Offer(slots,inputs,outputs,copies,power);
    }
    private static boolean receiver(ICraftingProvider provider){
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))return true;
        if(provider instanceof Receiver)return true;
        return ThunderboltContract.TYPE!=null&&ThunderboltContract.TYPE.isInstance(provider);
    }
    private static final class ThunderboltContract {
        static final Class<?> TYPE=find();
        private static Class<?> find(){
            if(!net.neoforged.fml.ModList.get().isLoaded("thunderbolt"))return null;
            try{return Class.forName("com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider");}
            catch(ClassNotFoundException unavailable){return null;}
        }
    }
    private static long capacity(ICraftingProvider provider,IPatternDetails pattern,long tick){
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))return org.ae2ts.ae2ts.compat.UselessEulerBatch.capacity(pattern);
        if(provider instanceof Receiver receiver)return receiver.capacity(pattern);
        MachineReflection.call(provider,"beginDispatchTick",tick);
        return ((Number)MachineReflection.call(provider,"getBatchCapacity",pattern)).longValue();
    }
    private static long push(ICraftingProvider provider,IPatternDetails pattern,KeyCounter[] slots,long copies){
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))return org.ae2ts.ae2ts.compat.UselessEulerBatch.push(provider,pattern,slots,copies);
        return provider instanceof Receiver receiver?receiver.pushCopies(pattern,slots,copies)
                :((Number)MachineReflection.call(provider,"pushBatch",pattern,slots,copies)).longValue();
    }
    private static long affordable(Offer offer,appeng.api.networking.IGrid grid,long cap){
        long copies=Math.min(cap,offer.copies());
        double requestedPower=offer.power()*copies;
        double available=grid.getEnergyService().extractAEPower(requestedPower,Actionable.SIMULATE,PowerMultiplier.CONFIG);
        if(!Double.isFinite(available)||available<offer.power())return 0;
        if(available>=requestedPower)return copies;
        return Math.min(copies,(long)Math.floor(available/offer.power()));
    }
    public static long integrated(Object logic,ExactCpuJob job,IPatternDetails pattern,ExactCount maximum,
            Map<AEKey,ExactCount> reserved){
        if(job.dispatchFailed||ImmediateExecution.holdExact(logic,pattern))return -1;
        long limit=maximum.min(job.tasks.getOrDefault(pattern,ExactCount.ZERO)).transferAmount(job.copyAllowance());
        if(limit<1)return -1;
        var grid=ExactCpuJob.grid(logic);var level=ExactCpuJob.level(logic);var source=ExactCpuJob.source(logic);
        var providers=com.google.common.collect.ImmutableList.copyOf(((CraftingService)grid.getCraftingService()).getProviders(pattern)).stream().map(p->org.ae2ts.ae2ts.compat.OmniBatchBridge.wrap(p,pattern)).toList();
        boolean supported=false;
        for(var provider:providers)if(provider instanceof Receiver p&&p.capacity(pattern)>0){supported=true;break;}
        if(!supported)return -1;
        var available=new LinkedHashMap<>(job.inventory);var storage=grid.getStorageService().getInventory();
        for(var key:job.infinite){
            long live=storage.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source);
            ExactCpuJob.add(available,key,ExactCount.of(Math.max(0,live)));
        }
        reserved.forEach((key,n)->{
            var left=available.getOrDefault(key,ExactCount.ZERO).subtract(n).max(ExactCount.ZERO);
            if(left.isZero())available.remove(key);else available.put(key,left);
        });
        var offer=offer(pattern,available,level,limit);if(offer==null)return -1;
        for(var provider:providers){
            if(!(provider instanceof Receiver receiver))continue;
            long proposed=AdaptiveBatchDispatch.request(ExactCpuJob.cpu(logic),provider,pattern,Math.min(offer.copies(),receiver.capacity(pattern)),level.getGameTime());
            long copies=affordable(offer,grid,proposed);if(copies<1)continue;
            var held=new KeyCounter();var drawn=new KeyCounter();boolean enough=true;
            for(var input:offer.inputs()){
                long need=input.getLongValue()*copies;
                long own=job.inventory.getOrDefault(input.getKey(),ExactCount.ZERO)
                        .subtract(reserved.getOrDefault(input.getKey(),ExactCount.ZERO)).max(ExactCount.ZERO).transferAmount(need);
                held.set(input.getKey(),own);
                long extracted=need==own||!job.infinite.contains(input.getKey())?0:storage.extract(input.getKey(),need-own,Actionable.MODULATE,source);
                drawn.set(input.getKey(),extracted);if(extracted!=need-own)enough=false;
            }
            if(!enough){refund(job,storage,source,drawn);ExactCpuJob.dirty(logic);return -1;}
            var snapshots=ImmediateExecution.beforePush(provider);
            var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(logic,"getLastLink");
            var id=link.getCraftingID();
            // Establish ownership before a receiver can synchronously return products or re-enter.
            for(var input:held)ExactCpuJob.add(job.inventory,input.getKey(),ExactCount.of(-input.getLongValue()));
            for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(copies));
            ExactCpuJob.add(job.tasks,pattern,ExactCount.of(-copies));ExactCpuJob.dirty(logic);
            long accepted=0;
            var array=ExactCpuJob.cpu(logic) instanceof TimeArrayCpuBridge bridge?bridge.ae2ts$arrayHost():null;
            if(array!=null)array.beginExternalHandoff();
            try{
                long left=ImmediateOrderContext.dispatch(id,()->receiver.pushCopies(pattern,ImmediateExecution.copyInputs(offer.slots()),copies));
                if(left<0||left>copies)throw new IllegalStateException("Invalid integrated batch remainder");
                // Refused copies return to CPU ownership, including any live-network extraction.
                for(var input:offer.inputs())ExactCpuJob.add(job.inventory,input.getKey(),ExactCount.of(input.getLongValue()).multiply(left));
                for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(-left));
                ExactCpuJob.add(job.tasks,pattern,ExactCount.of(left));accepted=copies-left;
                AdaptiveBatchDispatch.feedback(ExactCpuJob.cpu(logic),provider,pattern,copies,accepted,level.getGameTime());
                grid.getEnergyService().extractAEPower(offer.power()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
                ImmediateExecution.afterBatch(id,pattern,offer.slots(),accepted,snapshots);
            }catch(RuntimeException failure){
                job.dispatchFailed=true;MachineReflection.call(logic,"setJobSuspended",true);
                org.slf4j.LoggerFactory.getLogger(EulerBatchDispatch.class).error("Integrated batch stopped with uncertain provider ownership",failure);
            }finally{if(array!=null)array.endExternalHandoff();}
            for(var input:offer.inputs())ExactCpuJob.changed(logic,input.getKey());
            for(var out:offer.outputs())ExactCpuJob.changed(logic,out.getKey());
            ExactCpuJob.dirty(logic);return accepted;
        }
        return 0;
    }
    private static void refund(ExactCpuJob job,appeng.api.storage.MEStorage storage,
            appeng.api.networking.security.IActionSource source,KeyCounter drawn){
        for(var d:drawn){long returned=storage.insert(d.getKey(),d.getLongValue(),Actionable.MODULATE,source);
            if(returned<d.getLongValue())ExactCpuJob.add(job.inventory,d.getKey(),ExactCount.of(d.getLongValue()-returned));}
    }
    public static boolean exact(CraftingCpuLogic logic,ExactCpuJob job,IPatternDetails pattern){
        if(job.ordered())return false;
        return transfer(logic,job,pattern,false)>=0;
    }
    /** -1 means no handoff. Zero means a real refusal or uncertain ownership. */
    public static long ordered(CraftingCpuLogic logic,ExactCpuJob job,IPatternDetails pattern){
        if(!job.ordered()||pattern!=job.orderedPattern()||pattern.getClass()!=AEProcessingPattern.class)return -1;
        return transfer(logic,job,pattern,true);
    }
    private static long transfer(CraftingCpuLogic logic,ExactCpuJob job,IPatternDetails pattern,boolean ordered){
        var host=host(logic);if(host==null||!host.euler()||host.operationBudget()==0||job.dispatchFailed)return -1;
        if(!job.infinite.isEmpty()||ImmediateExecution.holdExact(logic,pattern))return -1;
        var grid=host.node().getGrid();
        var providers=com.google.common.collect.ImmutableList.copyOf(((CraftingService)grid.getCraftingService()).getProviders(pattern)).stream().map(p->org.ae2ts.ae2ts.compat.OmniBatchBridge.wrap(p,pattern)).toList();
        boolean bulk=false;for(var provider:providers)if(receiver(provider)){bulk=true;break;}
        if(!bulk)return -1;
        var limit=job.tasks.getOrDefault(pattern,ExactCount.ZERO);
        if(ordered)limit=limit.min(job.orderedCount());
        int minimum=ordered?1:2;
        if(limit.compareTo(ExactCount.of(minimum))<0)return -1;
        var offer=offer(pattern,job.inventory,host.port().getLevel(),
                limit.transferAmount(job.copyAllowance()));
        if(offer==null)return -1;
        for(var provider:providers){
            if(ordered&&!(provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic)&&!(provider instanceof Receiver))continue;
            if(pattern.getClass()!=AEProcessingPattern.class&&!(provider instanceof Receiver)&&!org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))continue;
            if(!receiver(provider)||provider.isBusy())continue;
            long proposed=AdaptiveBatchDispatch.request(host.cluster,provider,pattern,Math.min(offer.copies(),Math.max(0,capacity(provider,pattern,host.port().getLevel().getGameTime()))),host.port().getLevel().getGameTime());
            long copies=affordable(offer,grid,proposed);if(copies<minimum)continue;
            long accepted=0;
            var snapshots=ImmediateExecution.beforePush(provider);var id=logic.getLastLink().getCraftingID();
            // Reserve input ownership and expected outputs BEFORE the external callback (including re-entry).
            for(var in:offer.inputs())ExactCpuJob.add(job.inventory,in.getKey(),ExactCount.of(in.getLongValue()).multiply(-copies));
            for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(copies));
            ExactCpuJob.add(job.tasks,pattern,ExactCount.of(-copies));ExactCpuJob.dirty(logic);
            host.beginExternalHandoff();try{
                long left=ImmediateOrderContext.dispatch(logic.getLastLink()==null?null:logic.getLastLink().getCraftingID(),()->push(provider,pattern,ImmediateExecution.copyInputs(offer.slots()),copies));
                if(left<0||left>copies)throw new IllegalStateException("Invalid batch remainder: "+left);
                for(var in:offer.inputs())ExactCpuJob.add(job.inventory,in.getKey(),ExactCount.of(in.getLongValue()).multiply(left));
                for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(-left));
                ExactCpuJob.add(job.tasks,pattern,ExactCount.of(left));
                accepted=copies-left;
                AdaptiveBatchDispatch.feedback(host.cluster,provider,pattern,copies,accepted,host.port().getLevel().getGameTime());
                grid.getEnergyService().extractAEPower(offer.power()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
                ImmediateExecution.afterBatch(id,pattern,offer.slots(),accepted,snapshots);
            }catch(RuntimeException failure){
                // Ownership may already be external. Never refund or retry an ambiguous handoff.
                job.dispatchFailed=true;logic.setJobSuspended(true);
                org.slf4j.LoggerFactory.getLogger(EulerBatchDispatch.class).error("Euler batch stopped with uncertain provider ownership",failure);
            }finally{host.endExternalHandoff();}
            for(var in:offer.inputs())ExactCpuJob.changed(logic,in.getKey());
            for(var out:offer.outputs())ExactCpuJob.changed(logic,out.getKey());
            job.revision++;ExactCpuJob.dirty(logic);return job.dispatchFailed?0:accepted;
        }
        return -1;
    }
    public static int nativeDispatch(CraftingCpuLogic logic,CraftingService service,int maximum){
        var host=host(logic);
        if(host==null||host.operationBudget()==0||!host.active()||logic.isJobSuspended()||ExactCpuJob.get(logic)!=null)return 0;
        var access=(CraftingCpuLogicAccessor)logic;var job=access.ae2ts$getJob();if(job==null)return 0;
        var data=(ExecutingCraftingJobAccessor)job;int calls=0;
        for(var it=ArrayCraftingTasks.entries(logic,data.ae2ts$getTasks(),true).iterator();it.hasNext()&&calls<maximum&&ArrayDispatchWork.available(host);){
            var entry=it.next();var pattern=entry.getKey();var progress=(CraftingTaskProgressAccessor)entry.getValue();
            if(!(eligible(pattern)||org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.eligible(pattern,host.port().getLevel()))||progress.ae2ts$getValue()<2)continue;
            var providers=com.google.common.collect.ImmutableList.copyOf(service.getProviders(pattern)).stream().map(p->org.ae2ts.ae2ts.compat.OmniBatchBridge.wrap(p,pattern)).toList();
            boolean bulk=false;for(var provider:providers)if(receiver(provider)&&(host.euler()||provider instanceof Receiver)){bulk=true;break;}
            if(!bulk)continue;
            var offer=offer(pattern,logic.getInventory(),host.port().getLevel(),
                    progress.ae2ts$getValue());if(offer==null)continue;
            if(ImmediateExecution.holdDispatch(logic,pattern))continue;
            for(var provider:providers){
                if(!host.euler()&&!(provider instanceof Receiver))continue;
                if(pattern.getClass()!=AEProcessingPattern.class&&!(provider instanceof Receiver)&&!org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))continue;
                if(!receiver(provider)||provider.isBusy())continue;
                long cap=Math.max(0,capacity(provider,pattern,host.port().getLevel().getGameTime()));
                for(var out:offer.outputs())cap=Math.min(cap,(Long.MAX_VALUE-Math.max(0,data.ae2ts$getWaitingFor().list.get(out.getKey())))/out.getLongValue());
                long proposed=AdaptiveBatchDispatch.request(host.cluster,provider,pattern,Math.min(cap,offer.copies()),host.port().getLevel().getGameTime());
                long copies=affordable(offer,host.node().getGrid(),proposed);if(copies<2)continue;
                var id=logic.getLastLink().getCraftingID();var snapshots=ImmediateExecution.beforePush(provider);
                long original=progress.ae2ts$getValue();
                for(var in:offer.inputs())logic.getInventory().extract(in.getKey(),in.getLongValue()*copies,Actionable.MODULATE);
                for(var out:offer.outputs())data.ae2ts$getWaitingFor().insert(out.getKey(),out.getLongValue()*copies,Actionable.MODULATE);
                progress.ae2ts$setValue(original-copies);host.cluster.markDirty();calls++;
                host.beginExternalHandoff();try{
                    long left=ImmediateOrderContext.dispatch(logic.getLastLink()==null?null:logic.getLastLink().getCraftingID(),()->push(provider,pattern,ImmediateExecution.copyInputs(offer.slots()),copies));
                    if(left<0||left>copies)throw new IllegalStateException("Invalid batch remainder: "+left);
                    for(var in:offer.inputs())logic.getInventory().insert(in.getKey(),in.getLongValue()*left,Actionable.MODULATE);
                    for(var out:offer.outputs())data.ae2ts$getWaitingFor().extract(out.getKey(),out.getLongValue()*left,Actionable.MODULATE);
                    progress.ae2ts$setValue(original-copies+left);
                    AdaptiveBatchDispatch.feedback(host.cluster,provider,pattern,copies,copies-left,host.port().getLevel().getGameTime());
                    host.node().getGrid().getEnergyService().extractAEPower(offer.power()*(copies-left),Actionable.MODULATE,PowerMultiplier.CONFIG);
                    ImmediateExecution.afterBatch(id,pattern,offer.slots(),copies-left,snapshots);
                    if(progress.ae2ts$getValue()==0)it.remove();
                }catch(RuntimeException failure){
                    logic.setJobSuspended(true);host.cluster.markDirty();
                    org.slf4j.LoggerFactory.getLogger(EulerBatchDispatch.class).error("Euler native batch stopped with uncertain provider ownership",failure);
                    return calls;
                }finally{host.endExternalHandoff();}
                host.cluster.markDirty();break;
            }
        }
        return calls;
    }
}



