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
import org.ae2ts.ae2ts.storage.TimeCraftingAccess;
import org.ae2ts.ae2ts.spatial.SpatialCraftingEngine;

/** Arithmetic handoffs to providers with an explicit bulk ownership contract. */
public final class EulerBatchDispatch {
    private EulerBatchDispatch(){}
    public interface Receiver extends ICraftingProvider {
        default Object routeKey(){return this;}
        long capacity(IPatternDetails pattern);
        long pushCopies(IPatternDetails pattern,KeyCounter[] template,long copies);
    }
    private record Offer(KeyCounter[] slots,KeyCounter inputs,KeyCounter outputs,KeyCounter containers,long copies,double power){}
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
        return offer(pattern,scratch,level,maximum,false);
    }
    private static Offer offer(IPatternDetails pattern,ICraftingInventory inventory,
            net.minecraft.world.level.Level level,long maximum,boolean spatial){
        if(maximum<1||!(eligible(pattern)||org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.eligible(pattern,level)))return null;
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.reusable(pattern,level))return null;
        var scratch=new CraftingInputSnapshot(inventory);
        var outputs=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,level,outputs,containers);
        if(slots==null||!spatial&&!containers.isEmpty())return null;
        for(var out:containers){
            long n=out.getLongValue();
            if(n<=0||n>Long.MAX_VALUE-outputs.get(out.getKey()))return null;
            outputs.add(out.getKey(),n);
        }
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
        return copies<1||!Double.isFinite(power)||power<=0?null:new Offer(slots,inputs,outputs,containers,copies,power);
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
        if(ProcessingBatch.supports(provider,pattern))return ProcessingBatch.push(provider,pattern,slots,copies);
        if(org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))return org.ae2ts.ae2ts.compat.UselessEulerBatch.push(provider,pattern,slots,copies);
        return provider instanceof Receiver receiver?receiver.pushCopies(pattern,slots,copies)
                :((Number)MachineReflection.call(provider,"pushBatch",pattern,slots,copies)).longValue();
    }
    private static long affordable(Offer offer,appeng.api.networking.IGrid grid,long cap){
        long copies=Math.min(cap,offer.copies());
        if(copies<=0)return 0;
        return affordable(grid,copies,offer.power());
    }
    private static long affordable(appeng.api.networking.IGrid grid,long copies,double unit){
        double requestedPower=unit*copies;
        double available=grid.getEnergyService().extractAEPower(requestedPower,Actionable.SIMULATE,PowerMultiplier.CONFIG);
        if(!Double.isFinite(available)||available<unit)return 0;
        if(available>=requestedPower)return copies;
        return Math.min(copies,(long)Math.floor(available/unit));
    }
    /** Fixed processing cards only need their own input keys. Keep the original fuzzy
     * search order for crafting recipes, alternative inputs and component-agnostic injectors. */
    public static Map<AEKey,ExactCount> inputStock(IPatternDetails pattern,Map<AEKey,ExactCount> inventory){
        if(pattern.getClass()!=AEProcessingPattern.class||inventory.size()<=pattern.getInputs().length)return inventory;
        var subset=new LinkedHashMap<AEKey,ExactCount>();
        for(var input:pattern.getInputs()){
            var options=input.getPossibleInputs();
            if(options.length!=1||org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.injector(options[0].what()))
                return inventory;
            var key=options[0].what();
            var n=inventory.get(key);
            if(n!=null)subset.put(key,n);
        }
        return subset;
    }

    // Do not inspect every infinite source in a large plan for each attempted recipe.
    public static boolean needs(IPatternDetails pattern, AEKey key) {
        if (pattern.getClass() != AEProcessingPattern.class) return true;
        for (var in : pattern.getInputs()) {
            for(var option:in.getPossibleInputs()){
                var expected=option.what();
                if(expected.equals(key)||org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching.same(key,expected))return true;
            }
        }
        return false;
    }

    private static long receiverCapacity(ICraftingProvider provider, IPatternDetails pattern, long limit,
                                         long tick, boolean standard) {
        if (standard) return ProcessingBatch.capacity((appeng.helpers.patternprovider.PatternProviderLogic)provider,
                (AEProcessingPattern)pattern, limit);
        return capacity(provider,pattern,tick);
    }

    public static long integrated(Object logic,ExactCpuJob job,IPatternDetails pattern,ExactCount maximum,
            Map<AEKey,ExactCount> reserved){
        if(job.dispatchFailed||ImmediateExecution.holdExact(logic,pattern))return -1;
        long limit=maximum.min(job.tasks.getOrDefault(pattern,ExactCount.ZERO)).transferAmount(job.copyAllowance());
        if(limit<1)return -1;
        var grid=ExactCpuJob.grid(logic);var level=ExactCpuJob.level(logic);var source=ExactCpuJob.source(logic);
        var cpu=ExactCpuJob.cpu(logic);long tick=level.getGameTime();
        var array=cpu instanceof TimeArrayCpuBridge bridge?bridge.ae2ts$arrayHost():null;
        var link=(appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(logic,"getLastLink");
        if(link==null||link.isCanceled())return -1;
        var id=link.getCraftingID();
        ICraftingProvider first=null;long proposed=0;
        var providers=com.google.common.collect.ImmutableList.copyOf(((CraftingService)grid.getCraftingService()).getProviders(pattern));
        for(var raw:providers){
            var provider=org.ae2ts.ae2ts.compat.OmniBatchBridge.wrap(raw,pattern);
            boolean standard=AdaptiveBatchDispatch.enabled(cpu)&&ProcessingBatch.supports(provider,pattern);
            if(AdaptiveBatchDispatch.blocked(cpu,provider,pattern,tick))continue;
            if(!(provider instanceof Receiver)&&!standard){
                if(job.ordered()||array==null||!array.euler()||array.operationBudget()<1||!receiver(provider)
                        ||!eligible(pattern))continue;
                if(provider.isBusy()){PlannerDebug.route(id,provider,pattern,0,0,"供应器忙");continue;}
            }
            long capacity=receiverCapacity(provider,pattern,limit,tick,standard);
            if(capacity<0)continue;
            if(capacity==0) {
                PlannerDebug.route(id,provider,pattern,0,0,provider.isBusy()?"供应器忙":"无可用接收容量");
                continue;
            }
            proposed=AdaptiveBatchDispatch.request(cpu,provider,pattern,Math.min(limit,capacity),tick);
            if(proposed>0){first=provider;break;}
        }
        if(first==null)return -1;
        var stock=inputStock(pattern,job.inventory);
        var available=stock==job.inventory&&(!job.infinite.isEmpty()||!reserved.isEmpty())?new LinkedHashMap<>(stock):stock;
        var storage=grid.getStorageService().getInventory();
        for(var key:job.infinite){
            if(!needs(pattern,key))continue;
            long live=TimeCraftingAccess.call(key,source,()->storage.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source));
            ExactCpuJob.add(available,key,ExactCount.of(Math.max(0,live)));
        }
        reserved.forEach((key,n)->{
            var left=available.getOrDefault(key,ExactCount.ZERO).subtract(n).max(ExactCount.ZERO);
            if(left.isZero())available.remove(key);else available.put(key,left);
        });
        var offer=offer(pattern,available,level,proposed);
        if(offer==null){PlannerDebug.route(id,first,pattern,0,0,"材料不足或需单份处理");return -1;}
        var receiver=first;
        long copies=affordable(offer,grid,proposed);
        if(copies<1){PlannerDebug.route(id,receiver,pattern,0,0,"AE 能量不足");return -1;}
        var held=new KeyCounter();var drawn=new KeyCounter();boolean enough=true;
        for(var input:offer.inputs()){
            long need=input.getLongValue()*copies;
            long own=job.inventory.getOrDefault(input.getKey(),ExactCount.ZERO)
                    .subtract(reserved.getOrDefault(input.getKey(),ExactCount.ZERO)).max(ExactCount.ZERO).transferAmount(need);
            held.set(input.getKey(),own);
            long extracted=need==own||!job.infinite.contains(input.getKey())?0:TimeCraftingAccess.call(input.getKey(),source,()->storage.extract(input.getKey(),need-own,Actionable.MODULATE,source));
            drawn.set(input.getKey(),extracted);if(extracted!=need-own){enough=false;break;}
        }
        if(!enough){
            refund(job,storage,source,drawn);ExactCpuJob.dirty(logic);
            PlannerDebug.route(id,receiver,pattern,0,0,"网络实抽不足，已退回");return -1;
        }
        var snapshots=ImmediateExecution.beforePush(receiver);
        // The CPU reserves inputs, recipe count and expected outputs before any external callback.
        for(var input:held)ExactCpuJob.add(job.inventory,input.getKey(),ExactCount.of(-input.getLongValue()));
        for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(copies));
        ExactCpuJob.add(job.tasks,pattern,ExactCount.of(-copies));ExactCpuJob.dirty(logic);
        long accepted=0;
        if(array!=null)array.beginExternalHandoff();
        try{
            long left=ImmediateOrderContext.dispatch(id,receiver,pattern,offer.slots(),copies,
                    ()->push(receiver,pattern,ImmediateExecution.copyInputs(offer.slots()),copies));
            if(left<0||left>copies)throw new IllegalStateException("Invalid integrated batch remainder");
            // Refused copies return to CPU ownership, including any live-network extraction.
            for(var input:offer.inputs())ExactCpuJob.add(job.inventory,input.getKey(),ExactCount.of(input.getLongValue()).multiply(left));
            for(var out:offer.outputs())ExactCpuJob.add(job.waiting,out.getKey(),ExactCount.of(out.getLongValue()).multiply(-left));
            ExactCpuJob.add(job.tasks,pattern,ExactCount.of(left));accepted=copies-left;
            AdaptiveBatchDispatch.feedback(cpu,receiver,pattern,copies,accepted,tick);
            PlannerDebug.route(id,receiver,pattern,copies,accepted,left==0?"批量接收":accepted==0?"供应器拒收":"部分接收");
            if(accepted>0){
                grid.getEnergyService().extractAEPower(offer.power()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
                ImmediateExecution.afterBatch(id,pattern,offer.slots(),accepted,snapshots);
            }
        }catch(RuntimeException failure){
            job.dispatchFailed=true;MachineReflection.call(logic,"setJobSuspended",true);
            PlannerDebug.route(id,receiver,pattern,0,0,"交接异常，已暂停");
            org.slf4j.LoggerFactory.getLogger(EulerBatchDispatch.class).error("Integrated batch stopped with uncertain provider ownership",failure);
        }finally{if(array!=null)array.endExternalHandoff();}
        for(var input:offer.inputs())ExactCpuJob.changed(logic,input.getKey());
        for(var out:offer.outputs())ExactCpuJob.changed(logic,out.getKey());
        job.revision++;ExactCpuJob.dirty(logic);return accepted;
    }
    private static void refund(ExactCpuJob job,appeng.api.storage.MEStorage storage,
            appeng.api.networking.security.IActionSource source,KeyCounter drawn){
        for(var d:drawn){long returned=TimeCraftingAccess.call(d.getKey(),source,()->storage.insert(d.getKey(),d.getLongValue(),Actionable.MODULATE,source));
            if(returned<d.getLongValue())ExactCpuJob.add(job.inventory,d.getKey(),ExactCount.of(d.getLongValue()-returned));}
    }
    private static boolean takeInputs(ICraftingInventory inventory,KeyCounter inputs,long copies){
        var taken=new KeyCounter();
        for(var in:inputs){
            long need=in.getLongValue()*copies;
            long n=inventory.extract(in.getKey(),need,Actionable.MODULATE);
            if(n>0)taken.set(in.getKey(),n);
            if(n!=need){
                for(var refund:taken)inventory.insert(refund.getKey(),refund.getLongValue(),Actionable.MODULATE);
                return false;
            }
        }
        return true;
    }

    /** One fair pass. AE repeats while the CPU has operations left. External AE CPUs
     * spend a lane per copy, our own CPUs spend one operation per physical call. */
    public static int nativeDispatch(CraftingCpuLogic logic,CraftingService service,int maximum){
        var access=(CraftingCpuLogicAccessor)logic;
        var job=access.ae2ts$getJob();
        if(maximum<=0||job==null||logic.isJobSuspended()||logic.getLastLink().isCanceled()
                ||ExactCpuJob.get(logic)!=null)return 0;
        var cpu=access.ae2ts$getCluster();
        boolean adaptive=AdaptiveBatchDispatch.enabled(cpu);
        if(!adaptive&&maximum<2)return 0;
        var host=host(logic);
        if(host!=null&&(host.operationBudget()==0||!host.active()))return 0;
        var grid=cpu.getGrid();
        if(grid==null||!cpu.isActive())return 0;
        var level=cpu.getLevel();long tick=level.getGameTime();
        var data=(ExecutingCraftingJobAccessor)job;
        var waiting=data.ae2ts$getWaitingFor();
        int used=0;
        var it=ArrayCraftingTasks.entries(logic,data.ae2ts$getTasks(),true).iterator();
        while(used<maximum&&access.ae2ts$getJob()==job&&ArrayDispatchWork.available(host)&&it.hasNext()){
            var entry=it.next();var pattern=entry.getKey();
            var progress=(CraftingTaskProgressAccessor)entry.getValue();
            long original=progress.ae2ts$getValue();
            if(original<2||ImmediateExecution.holdDispatch(logic,pattern))continue;
            long limit=adaptive?original:Math.min(original,maximum-used);
            if(limit<2)break;
            Offer offer=null;
            for(var raw:com.google.common.collect.ImmutableList.copyOf(service.getProviders(pattern))){
                var spatial=raw instanceof SpatialCraftingEngine engine?engine:null;
                // Only use external batch APIs on the CPUs that opted into them.
                var provider=adaptive?org.ae2ts.ae2ts.compat.OmniBatchBridge.wrap(raw,pattern):raw;
                boolean standard=adaptive&&ProcessingBatch.supports(provider,pattern);
                if(spatial==null&&!standard){
                    if(!(provider instanceof Receiver)){
                        if(host==null||!host.euler()||!receiver(provider)||provider.isBusy())continue;
                        if(pattern.getClass()!=AEProcessingPattern.class&&!org.ae2ts.ae2ts.compat.UselessEulerBatch.supports(provider))continue;
                    }else if(!adaptive&&!(provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic))continue;
                }else if(spatial!=null&&!org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.eligible(pattern,level))continue;
                if(AdaptiveBatchDispatch.blocked(cpu,provider,pattern,tick))continue;
                long cap=spatial!=null?spatial.room():receiverCapacity(provider,pattern,limit,tick,standard);
                if(cap<1){
                    if(cap==0)PlannerDebug.route(logic.getLastLink().getCraftingID(),provider,pattern,0,0,provider.isBusy()?"供应器忙":"无可用接收容量");
                    continue;
                }
                if(offer==null){
                    offer=offer(pattern,logic.getInventory(),level,limit,spatial!=null);
                    if(offer==null)break;
                }
                if(spatial==null&&!offer.containers().isEmpty())continue;
                for(var out:offer.outputs()){
                    long pending=Math.max(0,waiting.list.get(out.getKey()));
                    cap=Math.min(cap,(Long.MAX_VALUE-pending)/out.getLongValue());
                }
                long proposed=AdaptiveBatchDispatch.request(cpu,provider,pattern,Math.min(cap,offer.copies()),tick);
                if(proposed<1)continue;
                long copies=affordable(grid,proposed,offer.power()+(spatial==null?0:100));
                if(copies<1||!adaptive&&copies<2)continue;
                var id=logic.getLastLink().getCraftingID();
                var snapshots=ImmediateExecution.beforePush(provider);
                var template=ImmediateExecution.copyInputs(offer.slots());
                if(!takeInputs(logic.getInventory(),offer.inputs(),copies))return used;
                for(var out:offer.outputs())waiting.insert(out.getKey(),out.getLongValue()*copies,Actionable.MODULATE);
                progress.ae2ts$setValue(original-copies);
                cpu.markDirty();
                if(host!=null)host.beginExternalHandoff();
                try{
                    long left=ImmediateOrderContext.dispatch(id,provider,pattern,template,copies,()->spatial==null
                            ?push(provider,pattern,template,copies):copies-spatial.pushCopies(pattern,template,copies));
                    if(left<0||left>copies)throw new IllegalStateException("Invalid batch remainder: "+left);
                    long accepted=copies-left;
                    if(left>0){
                        for(var in:offer.inputs())logic.getInventory().insert(in.getKey(),in.getLongValue()*left,Actionable.MODULATE);
                        for(var out:offer.outputs())waiting.extract(out.getKey(),out.getLongValue()*left,Actionable.MODULATE);
                        progress.ae2ts$setValue(original-accepted);
                    }
                    AdaptiveBatchDispatch.feedback(cpu,provider,pattern,copies,accepted,tick);
                    PlannerDebug.route(id,provider,pattern,copies,accepted,left==0?"批量接收":accepted==0?"供应器拒收":"部分接收");
                    if(accepted>0){
                        for(var out:offer.containers())((ElapsedTimeTrackerAccessor)data.ae2ts$getTimeTracker())
                                .ae2ts$addMaxItems(out.getLongValue()*accepted,out.getKey().getType());
                        grid.getEnergyService().extractAEPower(offer.power()*accepted,Actionable.MODULATE,PowerMultiplier.CONFIG);
                        ImmediateExecution.afterBatch(id,pattern,offer.slots(),accepted,snapshots);
                        if(progress.ae2ts$getValue()==0)it.remove();
                    }
                    used+=adaptive?1:(int)Math.max(1,accepted);
                }catch(RuntimeException failure){
                    logic.setJobSuspended(true);cpu.markDirty();
                    org.slf4j.LoggerFactory.getLogger(EulerBatchDispatch.class).error("Native batch stopped with uncertain provider ownership",failure);
                    return used+1;
                }finally{if(host!=null)host.endExternalHandoff();}
                cpu.markDirty();break;
            }
        }
        return used;
    }
}
