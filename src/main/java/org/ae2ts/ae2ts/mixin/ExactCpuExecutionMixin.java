package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.*;
import appeng.api.config.Actionable;
import appeng.api.networking.energy.IEnergyService;
import appeng.me.service.CraftingService;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Pseudo
@Mixin(targets={"appeng.crafting.execution.CraftingCpuLogic",
        "net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic",
        "com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic",
        "cn.dancingsnow.neoecoae.crafting.execution.ECOCraftingCPULogic",
        "cn.dancingsnow.neoecoae.grid.crafting.execution.cpu.ECOCraftingCPULogic"},remap=false)
public abstract class ExactCpuExecutionMixin implements ExactCpuState {
    @Unique private ExactCpuJob ae2ts$ledger;
    @Unique private CompoundTag ae2ts$pendingLedger;
    @Override public ExactCpuJob ae2ts$exactJob(){return ae2ts$ledger;}
    @Override public void ae2ts$exactJob(ExactCpuJob job){ae2ts$ledger=job;ae2ts$pendingLedger=null;}
    @Inject(method="trySubmitJob",at=@At("RETURN"))
    private void attachAllocatedJob(appeng.api.networking.IGrid grid,appeng.api.networking.crafting.ICraftingPlan plan,
            appeng.api.networking.security.IActionSource source,appeng.api.networking.crafting.ICraftingRequester requester,
            CallbackInfoReturnable<appeng.api.networking.crafting.ICraftingSubmitResult> cir){
        ExactCpuAdmission.attached(this,plan,cir.getReturnValue());
        if(cir.getReturnValue().successful())PlannerDebug.attached(this,source);
    }
    @Inject(method="tickCraftingLogic(Lappeng/api/networking/energy/IEnergyService;Lappeng/me/service/CraftingService;)V",
            at=@At("HEAD"),cancellable=true,require=0)
    private void exactTick(IEnergyService energy,CraftingService service,CallbackInfo ci){
        if(getClass().getName().equals("com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic"))return;
        if(ae2ts$ledger!=null){
            if(this instanceof org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge bridge
                    && bridge.ae2ts$isImmediateExecutionRequested()
                    && !(boolean)org.ae2ts.ae2ts.crafting.MachineReflection.call(this,"isJobSuspended"))
                org.ae2ts.ae2ts.crafting.ImmediateExecution.tick((appeng.crafting.execution.CraftingCpuLogic)(Object)this);
            if(ae2ts$ledger!=null)ae2ts$ledger.tick(this);ci.cancel();
        }
    }
    @Inject(method="hasJob",at=@At("HEAD"),cancellable=true,require=0)
    private void holdWhileReturning(CallbackInfoReturnable<Boolean> cir){if(ae2ts$ledger!=null&&ae2ts$ledger.recovering)cir.setReturnValue(true);}
    @Inject(method={"hasPersistentState","hasOwnedItems"},at=@At("HEAD"),cancellable=true,require=0)
    private void retainLedger(CallbackInfoReturnable<Boolean> cir){if(ae2ts$ledger!=null||ae2ts$pendingLedger!=null)cir.setReturnValue(true);}
    @Inject(method="tickCraftingLogicGuarded(Lappeng/api/networking/energy/IEnergyService;Lappeng/me/service/CraftingService;IJLcom/moakiee/thunderbolt/core/crafting/batch/TickProviderDispatchSchedule;)Lcom/moakiee/ae2lt/crafting/timewheel/Ae2LtTimeWheelCraftingCpuLogic$TickUsage;",
            at=@At("HEAD"),cancellable=true,require=0)
    private void exactScheduledTick(IEnergyService energy,CraftingService service,int operations,long copies,
            @org.spongepowered.asm.mixin.injection.Coerce Object schedule,CallbackInfoReturnable<Object> cir){
        if(ae2ts$pendingLedger!=null)org.ae2ts.ae2ts.crafting.MachineReflection.call(this,"resolvePendingLoad");
        ae2ts$wheelTick(operations,copies,cir);
    }
    @Unique private void ae2ts$wheelTick(int operations,long copies,CallbackInfoReturnable<Object> cir){
        if(ae2ts$ledger!=null){
            var budget=org.ae2ts.ae2ts.crafting.MachineReflection.get(this,"tickBudget");
            var cpu=ExactCpuJob.cpu(this);
            long now=appeng.hooks.ticking.TickHandler.instance().getCurrentTick();
            long limit=(boolean)org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"hasUnboundedBatch")?Long.MAX_VALUE
                    :((Number)org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"getMaxCopiesPerTick")).longValue();
            org.ae2ts.ae2ts.crafting.MachineReflection.call(budget,"begin",now,
                    org.ae2ts.ae2ts.crafting.MachineReflection.call(cpu,"getSuccessfulDispatchesPerTick"),limit);
            int allowed=Math.min(Math.max(0,operations),((Number)org.ae2ts.ae2ts.crafting.MachineReflection.call(budget,"remainingOperations")).intValue());
            long allowedCopies=Math.min(Math.max(0,copies),((Number)org.ae2ts.ae2ts.crafting.MachineReflection.call(budget,"remainingCopies")).longValue());
            var ledger=ae2ts$ledger;
            int pushed=ledger.tick(this,allowed,allowedCopies);
            long actualCopies=ledger.lastDispatchCopies();
            org.ae2ts.ae2ts.crafting.MachineReflection.call(budget,"consume",pushed,actualCopies);
            try {cir.setReturnValue(Class.forName("com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic$TickUsage")
                    .getConstructor(int.class,long.class).newInstance(pushed,actualCopies));}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }
    }
    @Inject(method="executeCrafting",at=@At("HEAD"),cancellable=true,require=0)
    private void preventLongExecutor(CallbackInfoReturnable<Integer> cir){if(ae2ts$ledger!=null)cir.setReturnValue(0);}
    @Inject(method="insert",at=@At("HEAD"),cancellable=true,require=0)
    private void exactInsert(AEKey key,long n,Actionable mode,CallbackInfoReturnable<Long> cir){
        if(ae2ts$ledger!=null)cir.setReturnValue(ae2ts$ledger.insert(this,key,n,mode));
    }
    @Inject(method="getFinalJobOutput",at=@At("HEAD"),cancellable=true,require=0)
    private void exactOutput(CallbackInfoReturnable<GenericStack> cir){
        if(ae2ts$ledger!=null)cir.setReturnValue(ae2ts$ledger.recovering?null:new GenericStack(ae2ts$ledger.output,ExactCpuJob.display(ae2ts$ledger.remaining)));
    }
    @Inject(method={"getRemainingJobOutputAmount","getRemainingOutputAmount"},at=@At("HEAD"),cancellable=true,require=0)
    private void exactRemaining(CallbackInfoReturnable<Long> cir){if(ae2ts$ledger!=null)cir.setReturnValue(ExactCpuJob.display(ae2ts$ledger.remaining));}
    @Inject(method="getStored",at=@At("HEAD"),cancellable=true,require=0)
    private void exactStored(AEKey key,CallbackInfoReturnable<Long> cir){
        if(ae2ts$ledger!=null)cir.setReturnValue(ExactCpuJob.display(ae2ts$ledger.inventory.getOrDefault(key,ExactCount.ZERO)));
    }
    @Inject(method="getWaitingFor",at=@At("HEAD"),cancellable=true,require=0)
    private void exactWaiting(AEKey key,CallbackInfoReturnable<Long> cir){
        if(ae2ts$ledger!=null)cir.setReturnValue(ExactCpuJob.display(ae2ts$ledger.waiting.getOrDefault(key,ExactCount.ZERO)));
    }
    @Inject(method="getPendingOutputs",at=@At("HEAD"),cancellable=true,require=0)
    private void exactPending(AEKey key,CallbackInfoReturnable<Long> cir){if(ae2ts$ledger!=null)cir.setReturnValue(ExactCpuJob.display(ae2ts$ledger.pending(key)));}
    @Inject(method="getAllItems",at=@At("HEAD"),cancellable=true,require=0)
    private void exactItems(KeyCounter out,CallbackInfo ci){
        if(ae2ts$ledger!=null){for(var key:ae2ts$ledger.keys())out.set(key,1);ci.cancel();}
    }
    @Inject(method="getAllWaitingFor",at=@At("HEAD"),cancellable=true,require=0)
    private void exactWaitingKeys(java.util.Set<AEKey> keys,CallbackInfo ci){if(ae2ts$ledger!=null){keys.addAll(ae2ts$ledger.waiting.keySet());ci.cancel();}}
    @Unique private ExactCpuJob ae2ts$finishingNotification;
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="finishJob")
    private void ae2ts$notificationScope(boolean success,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
        var previous=ae2ts$finishingNotification;ae2ts$finishingNotification=ae2ts$ledger;
        var traceJob=PlannerDebug.finishing(this);
        try{
            original.call(success);
            PlannerDebug.finished(traceJob,success);
        }finally{ae2ts$finishingNotification=previous;}
    }
    @Inject(method="setJobSuspended(Z)V",at=@At("RETURN"),require=0)
    private void ae2ts$observeSuspension(boolean suspended,CallbackInfo ci){PlannerDebug.suspended(this,suspended);}
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="notifyJobOwner",at=@At(value="NEW",target="appeng/core/network/clientbound/CraftingJobStatusPacket"),require=0)
    private appeng.core.network.clientbound.CraftingJobStatusPacket ae2ts$realNotification(java.util.UUID id,AEKey key,long requested,long remaining,
            appeng.core.network.clientbound.CraftingJobStatusPacket.Status status,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<appeng.core.network.clientbound.CraftingJobStatusPacket> original){
        var ledger=ae2ts$ledger!=null?ae2ts$ledger:ae2ts$finishingNotification;
        var pending=ExactCpuAdmission.notificationPlan();
        if(ledger!=null){key=ledger.output;requested=ExactCpuJob.display(ledger.requested);remaining=status==appeng.core.network.clientbound.CraftingJobStatusPacket.Status.FINISHED?0:ExactCpuJob.display(ledger.remaining);}
        else if(pending!=null){key=pending.output();requested=remaining=ExactCpuJob.display(pending.amount());}
        return original.call(id,key,requested,remaining,status);
    }
    @Inject(method="finishJob",at=@At("HEAD"),require=0)
    private void finishExact(boolean success,CallbackInfo ci){
        if(ae2ts$ledger!=null){ae2ts$ledger.flush(this);if(ae2ts$ledger.inventory.isEmpty())ae2ts$ledger=null;}
    }
    @Inject(method="cancel",at=@At("HEAD"))
    private void cancelExact(CallbackInfo ci){
        org.ae2ts.ae2ts.crafting.InternalCpuSettlement.cancel(this);
        if(ae2ts$ledger!=null){ae2ts$ledger.flush(this);if(ae2ts$ledger.inventory.isEmpty())ae2ts$ledger=null;}
    }
    @Inject(method="writeToNBT",at=@At("TAIL"),require=0)
    private void saveExact(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){
        if(ae2ts$ledger!=null)tag.put("Ae2tsExactJob",ae2ts$ledger.save(registries));
        else if(ae2ts$pendingLedger!=null)tag.put("Ae2tsExactJob",ae2ts$pendingLedger.copy());
        else tag.remove("Ae2tsExactJob");
    }
    @Inject(method="readFromNBT",at=@At("HEAD"),require=0)
    private void clearBeforeLoad(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){ae2ts$ledger=null;ae2ts$pendingLedger=null;}
    @Inject(method="readFromNBT",at=@At("TAIL"),require=0)
    private void loadExact(CompoundTag tag,HolderLookup.Provider registries,CallbackInfo ci){
        if(tag.contains("Ae2tsExactJob")){
            if(ExactCpuJob.level(this)==null)ae2ts$pendingLedger=tag.getCompound("Ae2tsExactJob").copy();
            else ae2ts$ledger=ExactCpuJob.load(tag.getCompound("Ae2tsExactJob"),registries,ExactCpuJob.level(this));
        }
    }
    @Inject(method="resolvePendingLoad",at=@At("TAIL"),require=0)
    private void resolveLedger(CallbackInfo ci){
        var level=ExactCpuJob.level(this);
        if(ae2ts$pendingLedger!=null&&level!=null){
            ae2ts$ledger=ExactCpuJob.load(ae2ts$pendingLedger,level.registryAccess(),level);ae2ts$pendingLedger=null;
        }
    }
}
