package org.ae2ts.ae2ts.mixin;

import java.util.UUID;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.me.service.CraftingService;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.crafting.ImmediateExecution;
import org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CraftingCpuLogic.class, remap = false)
public abstract class ImmediateCraftingCpuMixin implements ImmediateExecutionBridge {
    @Unique private UUID ae2ts$immediateJob;

    // The final output can pass straight to network storage. Count confirmed waiting-list removals,
    // not insert's return value (zero for a standalone final output).
    @com.llamalad7.mixinextras.injector.ModifyExpressionValue(method="insert",at=@At(value="INVOKE",
            target="Lappeng/crafting/inv/ListCraftingInventory;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;)J",
            ordinal=1),require=0)
    private long ae2ts$recordReturn(long accepted, appeng.api.stacks.AEKey key, long amount, appeng.api.config.Actionable mode) {
        if(mode==appeng.api.config.Actionable.MODULATE)
            org.ae2ts.ae2ts.crafting.amount.PlannerDebug.returned(this,key,accepted);
        return accepted;
    }

    @Override public void ae2ts$requestImmediateExecution() {
        var logic = (CraftingCpuLogic) (Object) this;
        if (logic.getLastLink() == null || !org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(
                ((CraftingCpuLogicAccessor)this).ae2ts$getCluster(),true)) return;
        ae2ts$immediateJob = logic.getLastLink().getCraftingID();
        logic.setJobSuspended(false);
        ((CraftingCpuLogicAccessor) this).ae2ts$getCluster().markDirty();
    }

    @Override public boolean ae2ts$isImmediateExecutionRequested() {
        var logic = (CraftingCpuLogic) (Object) this;
        return ae2ts$immediateJob != null && logic.getLastLink() != null
                && org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(((CraftingCpuLogicAccessor)this).ae2ts$getCluster())
                && ae2ts$immediateJob.equals(logic.getLastLink().getCraftingID());
    }

    @Inject(method = "tickCraftingLogic", at = @At("HEAD"))
    private void executeNow(IEnergyService energy, CraftingService service, CallbackInfo ci) {
        var logic = (CraftingCpuLogic) (Object) this;
        if (ae2ts$isImmediateExecutionRequested() && !logic.isJobSuspended()
                && !logic.getLastLink().isCanceled()) ImmediateExecution.tick(logic);
    }

    @WrapOperation(method = "executeCrafting", at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/crafting/ICraftingProvider;pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"))
    private boolean trackDispatch(ICraftingProvider provider, IPatternDetails pattern, KeyCounter[] inputs,
            Operation<Boolean> original) {
        var logic = (CraftingCpuLogic) (Object) this;
        var array=((org.ae2ts.ae2ts.block.TimeArrayCpuBridge)(Object)((CraftingCpuLogicAccessor)this).ae2ts$getCluster()).ae2ts$arrayHost();
        if(array!=null&&!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(array))return false;
        if (ImmediateExecution.holdDispatch(logic, pattern)) return false;
        var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
        if (org.ae2ts.ae2ts.crafting.AdaptiveBatchDispatch.blocked(cpu,provider,pattern,cpu.getLevel().getGameTime())) return false;
        var id = logic.getLastLink()==null ? null : logic.getLastLink().getCraftingID();
        var before = ImmediateExecution.beforePush(provider);
        var copy = ImmediateExecution.copyInputs(inputs);
        boolean pushed = org.ae2ts.ae2ts.crafting.ImmediateOrderContext.dispatch(
                id, provider, pattern, copy, 1,
                () -> org.ae2ts.ae2ts.compat.faa.ForgeUpgradeChain.push(logic,
                () -> original.call(provider, pattern, inputs)));
        org.ae2ts.ae2ts.crafting.amount.PlannerDebug.route(id,provider,pattern,1,pushed?1:0,pushed?"单份接收":"单份拒收");
        if (pushed) ImmediateExecution.afterPush(logic, pattern, copy, before);
        return pushed;
    }

    @Inject(method = "finishJob", at = @At("HEAD"))
    private void clearImmediateJob(boolean success, CallbackInfo ci) {
        ImmediateExecution.finish((CraftingCpuLogic)(Object)this);
        ae2ts$immediateJob = null;
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void saveImmediateJob(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        var logic=(CraftingCpuLogic)(Object)this;
        // Preserve the request while modules, structure or network are temporarily unavailable.
        if (ae2ts$immediateJob!=null&&logic.getLastLink()!=null
                &&ae2ts$immediateJob.equals(logic.getLastLink().getCraftingID()))
            data.putUUID("Ae2tsImmediateJob", ae2ts$immediateJob);
        ImmediateExecution.save((CraftingCpuLogic)(Object)this,data,registries);
        org.ae2ts.ae2ts.crafting.InternalCpuSettlement.save(this,data,registries);
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void loadImmediateJob(CompoundTag data, HolderLookup.Provider registries, CallbackInfo ci) {
        ae2ts$immediateJob = data.hasUUID("Ae2tsImmediateJob") ? data.getUUID("Ae2tsImmediateJob") : null;
        ImmediateExecution.load((CraftingCpuLogic)(Object)this,data);
        org.ae2ts.ae2ts.crafting.InternalCpuSettlement.load(this,data,registries);
    }
}
