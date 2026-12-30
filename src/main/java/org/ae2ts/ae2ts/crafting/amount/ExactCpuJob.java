package org.ae2ts.ae2ts.crafting.amount;

import java.util.*;
import appeng.api.config.Actionable;
import org.ae2ts.ae2ts.storage.TimeCraftingAccess;
import appeng.api.config.PowerMultiplier;
import appeng.api.crafting.*;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.crafting.CraftingPlan;
import appeng.crafting.execution.CraftingCpuHelper;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;

/** One native CPU link with an exact task/inventory ledger, never a queue of child jobs. */
public final class ExactCpuJob {
    public final AEKey output;
    public final ExactCount requested;
    public ExactCount remaining;
    public final Map<IPatternDetails,ExactCount> tasks = new LinkedHashMap<>();
    public final Map<AEKey,ExactCount> inventory = new LinkedHashMap<>(), waiting = new LinkedHashMap<>();
    public final Set<AEKey> infinite = new LinkedHashSet<>();
    public long elapsed;
    public long revision;
    private final Map<AEKey,Long> statusSerials=new LinkedHashMap<>();
    public long statusSerial(AEKey key){return statusSerials.computeIfAbsent(key,k->(long)statusSerials.size());}

    public boolean recovering;
    public boolean dispatchFailed;
    public boolean internalSettlement;
    /** Move a native reservation into the persistent exact ledger without reserving it twice. */
    public static ExactCpuJob internalize(appeng.crafting.execution.CraftingCpuLogic logic) {
        var current=get(logic);if(current!=null){current.internalSettlement=true;return current;}
        var nativeJob=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)logic).ae2ts$getJob();
        if(nativeJob==null||logic.getFinalJobOutput()==null)return null;
        var output=logic.getFinalJobOutput();
        var access=(org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)nativeJob;
        var job=new ExactCpuJob(output.what(),ExactCount.of(output.amount()),ExactCount.of(access.ae2ts$getRemainingAmount()));
        access.ae2ts$getTasks().forEach((p,n)->job.tasks.put(p,ExactCount.of(((org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor)n).ae2ts$getValue())));
        logic.getInventory().list.forEach(e->add(job.inventory,e.getKey(),ExactCount.of(e.getLongValue())));
        access.ae2ts$getWaitingFor().list.forEach(e->add(job.waiting,e.getKey(),ExactCount.of(e.getLongValue())));
        job.internalSettlement=true;
        ((ExactCpuState)logic).ae2ts$exactJob(job);
        logic.getInventory().clear();access.ae2ts$getTasks().clear();access.ae2ts$getWaitingFor().clear();
        dirty(logic);return job;
    }
    public boolean internallyReady(){return internalSettlement&&!recovering&&!dispatchFailed&&!scheduleUnavailable&&unresolvedTasks.isEmpty();}
    public void finishInternal(Object logic) {
        if(!internallyReady()||!tasks.isEmpty()||!waiting.isEmpty())return;
        if(ordered()){completeOrdered(logic);return;}
        if(!remaining.isZero())return;
        var held=inventory.getOrDefault(output,ExactCount.ZERO);
        long offered=held.transferAmount(Long.MAX_VALUE);
        var link=(appeng.crafting.CraftingLink)MachineReflection.call(logic,"getLastLink");
        long delivered=link.insert(output,offered,Actionable.MODULATE);
        if(delivered<0||delivered>offered)throw new IllegalStateException("Invalid requester acceptance");
        if(delivered>0)add(inventory,output,ExactCount.of(-delivered));
        MachineReflection.call(logic,"finishJob",true);updateOutput(logic,null);
    }
    private final org.ae2ts.ae2ts.compat.UselessDynamicOutputs uselessOutputs=new org.ae2ts.ae2ts.compat.UselessDynamicOutputs();
    private final List<CompoundTag> unresolvedTasks=new ArrayList<>();
    private int cursor;
    private boolean dispatching;
    private long copyAllowance=Long.MAX_VALUE,lastDispatchCopies;
    private final OrderedMachineDispatch orderedDispatch=new OrderedMachineDispatch();
    public long copyAllowance(){return copyAllowance;}
    public long lastDispatchCopies(){return lastDispatchCopies;}
    private void copied(long count){
        long used=Math.min(copyAllowance,Math.max(0,count));copyAllowance-=used;
        lastDispatchCopies=Math.min(Long.MAX_VALUE-used,lastDispatchCopies)+used;
    }
    private ExactSchedule.Cursor schedule;
    private boolean scheduleUnavailable;
    private CompoundTag unresolvedSchedule;
    public boolean ordered(){return schedule!=null||scheduleUnavailable;}
    /** The live witness, including the position persisted on save, owns execution order. */
    public IPatternDetails orderedPattern(){return schedule==null||scheduleUnavailable?null:schedule.pattern();}
    public ExactCount orderedCount(){return schedule==null?ExactCount.ZERO:schedule.count();}
    void orderedDispatched(ExactCount count){schedule.dispatched(count);}
    public ExactCpuJob(ExactCraftingPlan plan) {
        output=plan.output(); requested=plan.amount(); remaining=requested;
        tasks.putAll(plan.tasks()); infinite.addAll(plan.infiniteKeys());
        plan.used().forEach((key,n) -> { if(!infinite.contains(key)) inventory.put(key,n); });
        waiting.putAll(plan.emitted());
        if(!plan.schedule().isEmpty())schedule=new ExactSchedule.Cursor(plan.schedule());
    }
    private ExactCpuJob(AEKey output,ExactCount requested,ExactCount remaining) {
        this.output=output;this.requested=requested;this.remaining=remaining;
    }
    public static Object logic(ICraftingCPU cpu) {
        if(cpu instanceof CraftingCPUCluster c) return c.craftingLogic;
        String name=cpu.getClass().getName();
        if(name.equals("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU")) return MachineReflection.get(cpu,"craftingLogic");
        if(name.equals("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCPU")) return MachineReflection.call(cpu,"getCraftingLogic");
        if(eco(cpu)) return MachineReflection.call(cpu,"getLogic");
        throw new IllegalArgumentException("Unsupported exact CPU implementation: "+name);
    }
    public static ICraftingCPU cpu(Object logic) {
        if(logic instanceof appeng.crafting.execution.CraftingCpuLogic)
            return ((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)logic).ae2ts$getCluster();
        return (ICraftingCPU)MachineReflection.get(logic,"cpu");
    }
    public static ExactCpuJob get(Object logic) { return logic instanceof ExactCpuState state ? state.ae2ts$exactJob() : null; }
    public static ExactCpuJob get(ICraftingCPU cpu) { try { return get(logic(cpu)); } catch(IllegalArgumentException unsupported) {return null;} }
    public static IGrid grid(Object logic) { var c=cpu(logic);return c instanceof CraftingCPUCluster nativeCpu?nativeCpu.getGrid():(IGrid)MachineReflection.call(c,"getGrid"); }
    public static Level level(Object logic) { var c=cpu(logic);return c instanceof CraftingCPUCluster nativeCpu?nativeCpu.getLevel():(Level)MachineReflection.call(c,"getLevel"); }
    public static boolean active(Object logic) { return (boolean)MachineReflection.call(cpu(logic),"isActive"); }
    public static void dirty(Object logic) { var c=cpu(logic);if(c instanceof CraftingCPUCluster nativeCpu)nativeCpu.markDirty();else MachineReflection.call(c,"markDirty"); }
    public static void changed(Object logic,AEKey key) {
        var job=get(logic);if(job!=null)job.revision++;
        if(logic instanceof org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor access)access.ae2ts$postChange(key);
        else MachineReflection.call(logic,"postChange",key);
        if(cpu(logic).getClass().getName().equals("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCPU"))
            MachineReflection.call(logic,"markWaitingKeysChanged");
    }
    public static ICraftingSubmitResult submit(ICraftingCPU cpu,IGrid grid,ExactCraftingPlan plan,IActionSource source) {
        return submit(cpu,grid,plan,source,null);
    }
    public static ICraftingSubmitResult submit(ICraftingCPU cpu,IGrid grid,ExactCraftingPlan plan,IActionSource source,ICraftingRequester requester) {
        if(cpu instanceof org.ae2ts.ae2ts.block.TimeArrayCpuBridge bridge && bridge.ae2ts$arrayHost()!=null
                && !bridge.ae2ts$arrayHost().isSubmitting())
            return bridge.ae2ts$arrayHost().pool().submitExact(grid,plan,source,requester);
        // A changed ECO output API must never receive a one-item shell that cannot return to our ledger.
        if(eco(cpu)&&!org.ae2ts.ae2ts.compat.EcoOutputCompatibility.supports(logic(cpu).getClass()))
            return appeng.crafting.execution.CraftingSubmitResult.NO_CPU_FOUND;
        if(get(cpu)!=null||cpu.isBusy()) return appeng.crafting.execution.CraftingSubmitResult.CPU_BUSY;
        if(plan.simulation() || !InfiniteOrderSupport.fits(cpu.getAvailableStorage(),plan.bytes()))
            return appeng.crafting.execution.CraftingSubmitResult.CPU_TOO_SMALL;
        boolean wheelPool=cpu.getClass().getName().equals("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuPool");
        boolean eco=eco(cpu);
        boolean quantum=cpu.getClass().getName().equals("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU");
        var logic=wheelPool?null:logic(cpu);
        if(!wheelPool&&!(logic instanceof ExactCpuState)) throw new IllegalArgumentException("CPU has no exact task ledger");
        var job=new ExactCpuJob(plan);
        var level=wheelPool?(Level)MachineReflection.call(MachineReflection.call(cpu,"getHost"),"getLevel"):level(logic);
        if(level==null||!(boolean)MachineReflection.call(cpu,"isActive"))return appeng.crafting.execution.CraftingSubmitResult.CPU_OFFLINE;
        job.status(false).writeAndValidate(level.registryAccess());
        // Finite materials still must be physically available and fit the existing extraction API.
        var used=new KeyCounter();
        job.inventory.forEach((key,n) -> used.set(key,n.asLong().orElseThrow(
                () -> new IllegalArgumentException("Finite source cannot reserve this quantity"))));
        for(var key:job.infinite) if(TimeCraftingAccess.call(key,source,()->grid.getStorageService().getInventory().extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source))!=Long.MAX_VALUE)
            return appeng.crafting.execution.CraftingSubmitResult.missingIngredient(new GenericStack(key,1));
        // Native shell owns the actual UUID, busy flag, suspension, cancellation and CPU selection.
        // The value 1 is a liveness token only; all order quantities are stored in this ledger.
        long bytes=plan.bytes().transferAmount(Long.MAX_VALUE);
        var shell=new CraftingPlan(new GenericStack(plan.output(),1),bytes,false,false,
                used,new KeyCounter(),new KeyCounter(),Map.of());
        return ExactCpuAdmission.submit(shell,plan,()->(ICraftingSubmitResult)(wheelPool
                ?MachineReflection.call(cpu,"submitJob",grid,shell,source,requester)
                :eco?MachineReflection.call(MachineReflection.call(cpu,"getCluster"),"submitJob",grid,shell,source,requester)
                :quantum?MachineReflection.call(MachineReflection.get(cpu,"cluster"),"submitJob",grid,shell,source,requester)
                :MachineReflection.call(logic,"trySubmitJob",grid,shell,source,requester)));
    }
    public static void attach(Object logic,ExactCraftingPlan plan,ICraftingPlan shell) {
            var state=(ExactCpuState)logic;
            var job=new ExactCpuJob(plan);
            var physical=(ListCraftingInventory)MachineReflection.call(logic,"getInventory");
            // Preserve anything already held by a CPU after an earlier return failure.
            physical.list.forEach(entry -> {
                long extra=entry.getLongValue()-shell.usedItems().get(entry.getKey());
                if(extra>0)add(job.inventory,entry.getKey(),ExactCount.of(extra));
            });
            physical.clear(); state.ae2ts$exactJob(job);
            updateOutput(logic,new GenericStack(plan.output(),display(job.remaining)));
            for(var key:job.keys()) changed(logic,key);
            dirty(logic);
    }
    public static void updateOutput(Object logic,GenericStack output) {
        var cpu=cpu(logic);
        // ECO obtains its output from getFinalJobOutput on the attached ledger.
        if(!eco(cpu))
            MachineReflection.call(cpu,"updateOutput",output);
    }
    public static IActionSource source(Object logic) {
        var c=cpu(logic);
        return c instanceof CraftingCPUCluster nativeCpu?nativeCpu.getSrc():(IActionSource)MachineReflection.call(c,
                eco(c)?"getActionSource":"getSrc");
    }
    private static boolean eco(ICraftingCPU cpu) {
        String name=cpu.getClass().getName();
        return name.equals("cn.dancingsnow.neoecoae.crafting.execution.ECOCraftingCPU")
                ||name.equals("cn.dancingsnow.neoecoae.grid.crafting.execution.cpu.ECOCraftingCPU");
    }
    public Set<AEKey> keys() {
        var keys=new LinkedHashSet<>(inventory.keySet()); keys.addAll(waiting.keySet());
        for(var pattern:tasks.keySet()) for(var stack:pattern.getOutputs()) keys.add(stack.what());
        keys.add(output); return keys;
    }
    public ExactJobStatus status(boolean suspended){return new ExactJobStatus(this,suspended);}
    public ExactCount pending(AEKey key) {
        var count=ExactCount.ZERO;
        for(var task:tasks.entrySet()) for(var stack:task.getKey().getOutputs())
            if(key.equals(stack.what())) count=count.add(task.getValue().multiply(stack.amount()));
        return count;
    }
    /** Bounded values are only an API display projection; they never drive the exact job. */
    public static long display(ExactCount n) {return n.max(ExactCount.ZERO).transferAmount(Long.MAX_VALUE);}
    public void tick(Object logic) { tick(logic,Integer.MAX_VALUE); }
    public int tick(Object logic,int maximum) {
        return tick(logic,maximum,Long.MAX_VALUE);
    }
    public int tick(Object logic,int maximum,long copies) {
        if(dispatching)return 0;
        lastDispatchCopies=0;
        if(!active(logic)) return 0;
        if(recovering) {
            stageReturns(logic);
            if(inventory.isEmpty()) ((ExactCpuState)logic).ae2ts$exactJob(null);
            MachineReflection.call(logic,"storeItems");
            return 0;
        }
        var link=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
        if(link==null) return 0;
        if(link.isCanceled()) {MachineReflection.call(logic,"cancel");return 0;}
        if(dispatchFailed)return 0;
        if((boolean)MachineReflection.call(logic,"isJobSuspended")) return 0;
        if(!unresolvedTasks.isEmpty())return 0;
        if(scheduleUnavailable)return 0;
        if(internalSettlement)return 0;
        if(!ordered()&&remaining.isZero()&&tasks.isEmpty()&&waiting.isEmpty()){
            long held=inventory.getOrDefault(output,ExactCount.ZERO).transferAmount(Long.MAX_VALUE);
            long delivered=((appeng.crafting.CraftingLink)link).insert(output,held,Actionable.MODULATE);
            if(delivered<0||delivered>held)throw new IllegalStateException("Invalid requester acceptance");
            if(delivered>0)add(inventory,output,ExactCount.of(-delivered));
            MachineReflection.call(logic,"finishJob",true);updateOutput(logic,null);return 0;
        }
        if(ordered()&&completeOrdered(logic))return 0;
        org.ae2ts.ae2ts.spatial.EquivalentMatter.exactTick(logic);
        if(recovering||get(logic)!=this)return 0;
        elapsed++;
        int pushed=dispatch(logic,maximum,copies);
        if(elapsed%20==0)dirty(logic);
        return pushed;
    }
    public int dispatch(Object logic,int maximum) {
        return dispatch(logic,maximum,Long.MAX_VALUE);
    }
    public int dispatch(Object logic,int maximum,long copies) {
        if(internalSettlement)return 0;
        if(dispatching)return 0;
        lastDispatchCopies=0;
        if(maximum<=0||copies<=0)return 0;
        dispatching=true;copyAllowance=copies;lastDispatchCopies=0;
        try{return dispatchGuarded(logic,maximum);}finally{dispatching=false;}
    }
    private int dispatchGuarded(Object logic,int maximum) {
        var array=cpu(logic) instanceof org.ae2ts.ae2ts.block.TimeArrayCpuBridge b?b.ae2ts$arrayHost():null;
        if(array==null)return dispatchWithin(logic,maximum);
        if(!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array))return 0;
        try(var scope=org.ae2ts.ae2ts.crafting.ArrayDispatchWork.enter(array)){return dispatchWithin(logic,maximum);}
    }
    private int dispatchWithin(Object logic,int maximum) {
        var link=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
        if(recovering||dispatchFailed||!unresolvedTasks.isEmpty()||link==null||link.isCanceled()||!active(logic)
                ||(boolean)MachineReflection.call(logic,"isJobSuspended"))return 0;
        var grid=grid(logic);if(grid==null)return 0;
        // Match AE's configured maximum operations per tick, including the base lane.
        // Spatial CPU children additionally share the controller's rolling dispatch budget.
        int budget=(int)Math.min(Integer.MAX_VALUE,Math.max(1L,(long)cpu(logic).getCoProcessors()+1));
        var array=cpu(logic) instanceof org.ae2ts.ae2ts.block.TimeArrayCpuBridge b?b.ae2ts$arrayHost():null;
        if(array!=null)budget=Math.min(budget,array.operationBudget());
        else if(cpu(logic) instanceof org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCpu unit&&unit.ae2ts$hasSpacetimeUnit())
            budget=Math.min(budget,256);
        budget=Math.min(budget,maximum);
        long deadline=System.nanoTime()+2_000_000L;
        int used=dispatchPass(logic,grid,array,budget,deadline);
        PlannerDebug.budget(link.getCraftingID(),budget,used,used<budget&&!tasks.isEmpty()&&
                (System.nanoTime()>=deadline||array!=null&&!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array)));
        return used;
    }
    private int dispatchPass(Object logic,IGrid grid,org.ae2ts.ae2ts.block.TimeArrayCraftingCpu array,int budget,long deadline){
        int pushed=0;
        if(ordered()){
            int count=0;
            while(budget>0&&copyAllowance>0&&!dispatchFailed&&System.nanoTime()<deadline
                    &&(array==null||org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array))){
                var pattern=schedule.pattern();if(pattern==null)break;
                boolean advanced=false;
                var window=schedule.window(64);
                for(int index=0;index<window.size();index++){
                    var part=window.get(index);
                    var reserved=index==0?Map.<AEKey,ExactCount>of():orderedDispatch.reservations(window,index);
                    if(reserved==null)continue;
                    // A refused route is blocked until next tick. Look for another receiver
                    // of this exact step before probing independent branches.
                    while(true){
                        if(budget==0||dispatchFailed||System.nanoTime()>=deadline
                                ||array!=null&&!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array))return count;
                        long accepted=org.ae2ts.ae2ts.crafting.EulerBatchDispatch.integrated(
                                logic,this,part.pattern(),part.count(),reserved);
                        if(accepted<0)break;
                        budget--;count++;if(array!=null)array.usedOperations(1);
                        if(accepted==0)continue;
                        schedule.dispatched(index,ExactCount.of(accepted));copied(accepted);
                        advanced=true;break;
                    }
                    if(advanced)break;
                }
                if(advanced)continue;
                if(!waiting.isEmpty()||System.nanoTime()>=deadline
                        ||array!=null&&!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array)
                        ||!push(logic,grid,pattern))break;
                schedule.dispatched();copied(1);budget--;count++;if(array!=null)array.usedOperations(1);
            }
            return count;
        }
        var list=new ArrayList<>(tasks.keySet());
        long probes=(long)Math.max(0,budget)*Math.max(1,list.size());
        int stalled=0;
        for(long probe=0;probe<probes && budget>0 && copyAllowance>0 && !dispatchFailed && !list.isEmpty()&&stalled<list.size()
                &&System.nanoTime()<deadline
                &&(array==null||org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array));probe++) {
            var pattern=list.get(Math.floorMod(cursor++,list.size()));
            if(tasks.getOrDefault(pattern,ExactCount.ZERO).signum()<=0){stalled++;continue;}
            var before=tasks.getOrDefault(pattern,ExactCount.ZERO);
            var batch=before;
            long accepted=org.ae2ts.ae2ts.crafting.EulerBatchDispatch.integrated(logic,this,pattern,batch,Map.of());
            if(accepted>=0){
                budget--;pushed++;copied(accepted);if(array!=null)array.usedOperations(1);
                // A real refusal used a call, but another provider may still accept.
                if(accepted>0)stalled=0;
            }else if(push(logic,grid,pattern)){
                copied(before.subtract(tasks.getOrDefault(pattern,ExactCount.ZERO)).transferAmount(copyAllowance));
                budget--;pushed++;stalled=0;if(array!=null)array.usedOperations(1);
            }else stalled++;
        }
        return pushed;
    }
    private boolean push(Object logic,IGrid grid,IPatternDetails pattern) {
        return push(logic,grid,pattern,false);
    }
    /** Native-machine fallback keeps the internal ledger, ownership and waiting accounting. */
    public boolean dispatchInternalExternal(Object logic,IPatternDetails pattern){
        if(!internallyReady()||dispatching||tasks.getOrDefault(pattern,ExactCount.ZERO).isZero())return false;
        if(ordered()&&(!waiting.isEmpty()||!pattern.equals(orderedPattern())))return false;
        var grid=grid(logic);if(grid==null||!active(logic)||(boolean)MachineReflection.call(logic,"isJobSuspended"))return false;
        var array=cpu(logic) instanceof org.ae2ts.ae2ts.block.TimeArrayCpuBridge b?b.ae2ts$arrayHost():null;
        if(array!=null&&(!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array)||array.operationBudget()<1))return false;
        dispatching=true;
        try(var scope=array==null?null:org.ae2ts.ae2ts.crafting.ArrayDispatchWork.enter(array)){
            boolean accepted=push(logic,grid,pattern,true);
            if(accepted){if(ordered())orderedDispatched(ExactCount.ONE);if(array!=null)array.usedOperations(1);revision++;}
            return accepted;
        }finally{dispatching=false;}
    }
    private boolean push(Object logic,IGrid grid,IPatternDetails pattern,boolean physicalFallback) {
        var dynamicOutputs=org.ae2ts.ae2ts.compat.UselessDynamicOutputs.describe(pattern);
        if(!uselessOutputs.canRegister(dynamicOutputs))return false;
        if(!physicalFallback&&!ordered()&&org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.exactPush(logic,this,grid,pattern))return true;
        var scratch=new ListCraftingInventory(key -> {});
        org.ae2ts.ae2ts.crafting.EulerBatchDispatch.inputStock(pattern,inventory)
                .forEach((key,n) -> scratch.list.set(key,display(n)));
        var storage=grid.getStorageService().getInventory();
        var source=source(logic);
        for(var key:infinite) {
            if(!org.ae2ts.ae2ts.crafting.EulerBatchDispatch.needs(pattern,key))continue;
            if(TimeCraftingAccess.call(key,source,()->storage.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,source))==Long.MAX_VALUE)
                scratch.list.set(key,Long.MAX_VALUE);
        }
        var outputs=new KeyCounter();var containers=new KeyCounter();
        var slots=CraftingCpuHelper.extractPatternInputs(pattern,scratch,level(logic),outputs,containers);
        if(slots==null)return false;
        var consumed=new KeyCounter();for(var slot:slots)consumed.addAll(slot);
        double power=CraftingCpuHelper.calculatePatternPower(slots);
        if(grid.getEnergyService().extractAEPower(power,Actionable.SIMULATE,PowerMultiplier.CONFIG)<power-0.01)return false;
        var ownerLink=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
        var id=ownerLink==null?null:ownerLink.getCraftingID();
        for(var provider:com.google.common.collect.ImmutableList.copyOf(((appeng.me.service.CraftingService)grid.getCraftingService()).getProviders(pattern))) {
            if(provider.isBusy()){PlannerDebug.route(id,provider,pattern,0,0,"供应器忙");continue;}
            if(org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.blocked(cpu(logic),provider,pattern,level(logic).getGameTime()))continue;
            if(!physicalFallback&&ImmediateExecution.holdExact(logic,pattern))continue;
            var copy=ImmediateExecution.copyInputs(slots);
            var before=ImmediateExecution.beforePush(provider);
            var drawn=new KeyCounter();boolean enough=true;
            for(var input:consumed) if(infinite.contains(input.getKey())) {
                long held=inventory.getOrDefault(input.getKey(),ExactCount.ZERO).transferAmount(input.getLongValue());
                long need=input.getLongValue()-held;
                long n=need==0?0:TimeCraftingAccess.call(input.getKey(),source,()->storage.extract(input.getKey(),need,Actionable.MODULATE,source));
                drawn.add(input.getKey(),n);if(n!=need)enough=false;
            }
            if(!enough) {refund(storage,source,drawn);return false;}
            if(org.ae2ts.ae2ts.crafting.ImmediateOrderContext.dispatch(id,provider,pattern,slots,1,
                    ()->provider.pushPattern(pattern,copy))) {
                PlannerDebug.route(id,provider,pattern,1,1,"单份接收");
                grid.getEnergyService().extractAEPower(power,Actionable.MODULATE,PowerMultiplier.CONFIG);
                for(var input:consumed) {
                    long held=input.getLongValue()-drawn.get(input.getKey());
                    if(held>0)add(inventory,input.getKey(),ExactCount.of(-held));
                    changed(logic,input.getKey());
                }
                add(tasks,pattern,ExactCount.of(-1));
                uselessOutputs.register(dynamicOutputs);
                for(var out:outputs) {add(waiting,out.getKey(),ExactCount.of(out.getLongValue()));changed(logic,out.getKey());}
                for(var out:containers) {add(waiting,out.getKey(),ExactCount.of(out.getLongValue()));changed(logic,out.getKey());}
                var link=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
                if(link!=null)ImmediateExecution.afterBatch(link.getCraftingID(),pattern,slots,1,before);
                dirty(logic);return true;
            }
            PlannerDebug.route(id,provider,pattern,1,0,"单份拒收");
            refund(storage,source,drawn);
        }
        return false;
    }
    private void refund(appeng.api.storage.MEStorage storage,IActionSource source,KeyCounter drawn){
        for(var d:drawn){long returned=TimeCraftingAccess.call(d.getKey(),source,()->storage.insert(d.getKey(),d.getLongValue(),Actionable.MODULATE,source));
            if(returned<d.getLongValue())add(inventory,d.getKey(),ExactCount.of(d.getLongValue()-returned));}
    }
    public long insert(Object logic,AEKey key,long amount,Actionable mode) {
        return insert(logic,key,amount,mode,false);
    }
    private long insert(Object logic,AEKey key,long amount,Actionable mode,boolean owned) {
        if(internalSettlement)owned=true;
        var expected=key;
        if(InjectorPatternMatching.injector(key)&&!waiting.containsKey(key))
            expected=waiting.keySet().stream().filter(k->InjectorPatternMatching.same(k,key)).findFirst().orElse(key);
        boolean dynamicMatch=false;
        if(!waiting.containsKey(expected)){
            expected=uselessOutputs.expected(key);dynamicMatch=!expected.equals(key);
        }
        long accepted=waiting.getOrDefault(expected,ExactCount.ZERO).transferAmount(Math.max(0,amount));
        if(dynamicMatch)accepted=Math.min(accepted,uselessOutputs.allowance(expected,accepted));
        if(accepted<=0)return 0;
        if(recovering)return 0;
        if(ordered()){
            if(mode==Actionable.MODULATE){uselessOutputs.consume(expected,accepted);add(waiting,expected,ExactCount.of(-accepted));add(inventory,key,ExactCount.of(accepted));changed(logic,key);dirty(logic);PlannerDebug.returned(logic,key,accepted);}
            return accepted;
        }
        boolean finalOutput=expected.equals(output)||key.equals(output)||InjectorPatternMatching.same(key,output);
        if(finalOutput)accepted=Math.min(accepted,remaining.transferAmount(accepted));
        long delivered=finalOutput&&!internalSettlement?((appeng.crafting.CraftingLink)MachineReflection.call(logic,"getLastLink")).insert(key,accepted,mode):0;
        if(delivered<0||delivered>accepted)throw new IllegalStateException("Invalid requester acceptance");
        if(mode==Actionable.MODULATE) {
            uselessOutputs.consume(expected,accepted);
            add(waiting,expected,ExactCount.of(-accepted));
            PlannerDebug.returned(logic,key,accepted);
            if(finalOutput){
                remaining=remaining.subtract(accepted);
                if(owned&&accepted>delivered)add(inventory,key,ExactCount.of(accepted-delivered));
            }
            else add(inventory,key,ExactCount.of(accepted));
            changed(logic,key);dirty(logic);
        }
        if(finalOutput && mode==Actionable.MODULATE && remaining.isZero()&&!internalSettlement) {
            // Native finish releases the link; the exact return ledger survives a full/offline network.
            MachineReflection.call(logic,"finishJob",true);
            updateOutput(logic,null);
        }
        // Final products continue into network storage via the normal crafting service route.
        if(finalOutput && mode==Actionable.MODULATE && !remaining.isZero())
            updateOutput(logic,new GenericStack(output,display(remaining)));
        return finalOutput&&!owned ? delivered : accepted;
    }
    /** Job-addressed output APIs transfer ownership to the CPU rather than fall through to ME storage. */
    public long insertOwned(Object logic,AEKey key,long amount,Actionable mode) {
        return insert(logic,key,amount,mode,true);
    }
    /** ECO's claim API reports CPU ownership now; native delivery runs on the next tick. */
    public long claimOwned(Object logic,AEKey expected,AEKey actual,long amount,Actionable mode) {
        long accepted=recovering?0:waiting.getOrDefault(expected,ExactCount.ZERO).transferAmount(Math.max(0,amount));
        boolean finalOutput=!ordered()&&expected.equals(output);
        if(finalOutput)accepted=Math.min(accepted,remaining.transferAmount(accepted));
        if(mode==Actionable.MODULATE&&accepted>0){
            uselessOutputs.consume(expected,accepted);
            add(waiting,expected,ExactCount.of(-accepted));add(inventory,actual,ExactCount.of(accepted));
            PlannerDebug.returned(logic,actual,accepted);
            if(finalOutput)remaining=remaining.subtract(accepted);
            changed(logic,expected);if(!expected.equals(actual))changed(logic,actual);dirty(logic);
        }
        return accepted;
    }
    boolean completeOrdered(Object logic){
        if(schedule==null||scheduleUnavailable)return false;
        if(!tasks.isEmpty()||!waiting.isEmpty()||schedule.pattern()!=null)return false;
        if(inventory.getOrDefault(output,ExactCount.ZERO).compareTo(requested)<0)return false;
        var link=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
        if(link==null)return false;
        // Give machine requesters the final quantity only after all seed-dependent work.
        // Undelivered products and all surplus stay in the persistent return inventory.
        long offered=requested.transferAmount(Long.MAX_VALUE);
        long delivered=((appeng.crafting.CraftingLink)link).insert(output,offered,Actionable.MODULATE);
        if(delivered<0||delivered>offered)throw new IllegalStateException("Invalid requester acceptance");
        if(delivered>0)add(inventory,output,ExactCount.of(-delivered));
        remaining=ExactCount.ZERO;
        // All physical products are now held; native finish returns the exact inventory
        // (including final products and surplus) through its persistent recovery ledger.
        MachineReflection.call(logic,"finishJob",true);updateOutput(logic,null);return true;
    }
    public void spatialOrderedTick(Object logic,int budget) {
        if(schedule==null||scheduleUnavailable||recovering||dispatchFailed||!waiting.isEmpty())return;
        var link=(ICraftingLink)MachineReflection.call(logic,"getLastLink");
        if(link==null||link.isCanceled()||!active(logic)||(boolean)MachineReflection.call(logic,"isJobSuspended"))return;
        var grid=grid(logic);if(grid==null)return;
        while(budget-->0&&get(logic)==this&&waiting.isEmpty()){
            var pattern=schedule.pattern();if(pattern==null){completeOrdered(logic);return;}
            var engine=org.ae2ts.ae2ts.spatial.EquivalentMatter.route(grid,pattern);
            if(engine==null)return;
            // Only material already in this CPU may participate in an ordered local conversion.
            var step=org.ae2ts.ae2ts.spatial.EquivalentMatter.prepare(pattern,inventory,Set.of(),level(logic));if(step==null)return;
            var count=org.ae2ts.ae2ts.spatial.EquivalentMatter.copies(step,inventory,Set.of(),schedule.count().min(tasks.getOrDefault(pattern,ExactCount.ZERO)));
            if(count.isZero())return;
            var after=org.ae2ts.ae2ts.spatial.EquivalentMatter.apply(step,inventory,Set.of(),count);
            inventory.clear();inventory.putAll(after);add(tasks,pattern,count.multiply(-1));schedule.dispatched(count);revision++;dirty(logic);
            PlannerDebug.spatial(link.getCraftingID(),engine,pattern,count,step.inputs());
            for(var key:step.inputs().keySet())changed(logic,key);
            for(var key:step.products().keySet())changed(logic,key);
        }
        completeOrdered(logic);
    }
    public void flush(Object logic) {
        uselessOutputs.clear();
        recovering=true;tasks.clear();waiting.clear();
        stageReturns(logic);
    }
    private void stageReturns(Object logic) {
        var physical=(ListCraftingInventory)MachineReflection.call(logic,"getInventory");
        // Leave unreturnable exact amounts in the persistent ledger, never discard or expand.
        for(var entry:new ArrayList<>(inventory.entrySet())) {
            long physicalRoom=Long.MAX_VALUE-Math.max(0,physical.list.get(entry.getKey()));
            long held=inventory.getOrDefault(entry.getKey(),ExactCount.ZERO).transferAmount(physicalRoom);
            if(held>0) {physical.insert(entry.getKey(),held,Actionable.MODULATE);add(inventory,entry.getKey(),ExactCount.of(-held));}
        }
        dirty(logic);
    }
    public CompoundTag save(HolderLookup.Provider registries) {
        var tag=new CompoundTag();tag.put("output",output.toTagGeneric(registries));
        tag.put("UselessDynamicOutputs",uselessOutputs.save(registries));
        if(schedule!=null)tag.put("schedule",schedule.save(registries));else if(unresolvedSchedule!=null)tag.put("schedule",unresolvedSchedule.copy());
        tag.putString("requested",requested.encode());tag.putString("remaining",remaining.encode());tag.putLong("elapsed",elapsed);tag.putBoolean("recovering",recovering);tag.putBoolean("dispatchFailed",dispatchFailed);tag.putBoolean("InternalSettlement",internalSettlement);
        writeMap(tag,"inventory",inventory,registries);writeMap(tag,"waiting",waiting,registries);
        var keys=new ListTag();for(var key:infinite)keys.add(key.toTagGeneric(registries));tag.put("infinite",keys);
        var taskList=new ListTag();tasks.forEach((pattern,n) -> {var t=pattern.getDefinition().toTag(registries);t.putString("Ae2tsExactCount",n.encode());taskList.add(t);});for(var t:unresolvedTasks)taskList.add(t.copy());tag.put("tasks",taskList);
        return tag;
    }
    public static ExactCpuJob load(CompoundTag tag,HolderLookup.Provider registries,Level level) {
        var key=AEKey.fromTagGeneric(registries,tag.getCompound("output"));if(key==null)throw new IllegalArgumentException("Invalid exact output");
        var job=new ExactCpuJob(key,ExactCount.decode(tag.getString("requested")),ExactCount.decode(tag.getString("remaining")));
        job.uselessOutputs.load(tag.getList("UselessDynamicOutputs",Tag.TAG_COMPOUND),registries);
        if(tag.contains("schedule"))try{job.schedule=ExactSchedule.Cursor.load(tag.getCompound("schedule"),registries,level);}
        catch(IllegalArgumentException unavailable){job.scheduleUnavailable=true;job.unresolvedSchedule=tag.getCompound("schedule").copy();}
        job.elapsed=tag.getLong("elapsed");job.recovering=tag.getBoolean("recovering");job.dispatchFailed=tag.getBoolean("dispatchFailed");job.internalSettlement=tag.getBoolean("InternalSettlement");readMap(tag,"inventory",job.inventory,registries);readMap(tag,"waiting",job.waiting,registries);
        for(var t:tag.getList("infinite",Tag.TAG_COMPOUND)) {var k=AEKey.fromTagGeneric(registries,(CompoundTag)t);if(k!=null)job.infinite.add(k);}
        for(var t:tag.getList("tasks",Tag.TAG_COMPOUND)) {
            var data=(CompoundTag)t;var definition=AEItemKey.fromTag(registries,data);var pattern=PatternDetailsHelper.decodePattern(definition,level);
            if(pattern==null) {job.unresolvedTasks.add(data.copy());continue;}
            job.tasks.put(pattern,ExactCount.decode(data.getString("Ae2tsExactCount")));
        }
        return job;
    }
    private static void writeMap(CompoundTag tag,String name,Map<AEKey,ExactCount> values,HolderLookup.Provider registries) {
        var list=new ListTag();values.forEach((key,n) -> {var t=key.toTagGeneric(registries);t.putString("Ae2tsExactCount",n.encode());list.add(t);});tag.put(name,list);
    }
    private static void readMap(CompoundTag tag,String name,Map<AEKey,ExactCount> values,HolderLookup.Provider registries) {
        for(var entry:tag.getList(name,Tag.TAG_COMPOUND)) {var t=(CompoundTag)entry;var key=AEKey.fromTagGeneric(registries,t);if(key==null)throw new IllegalArgumentException("Invalid exact inventory key");values.put(key,ExactCount.decode(t.getString("Ae2tsExactCount")));}
    }
    public static <K> void add(Map<K,ExactCount> map,K key,ExactCount n) {
        var result=map.getOrDefault(key,ExactCount.ZERO).add(n);
        if(result.signum()<0)throw new IllegalStateException("Negative exact CPU ledger");
        if(result.isZero())map.remove(key);else map.put(key,result);
    }
}
