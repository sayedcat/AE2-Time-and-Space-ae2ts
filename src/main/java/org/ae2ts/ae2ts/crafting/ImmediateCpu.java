package org.ae2ts.ae2ts.crafting;

import java.util.Map;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.inv.ListCraftingInventory;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.mixin.*;

final class ImmediateCpu {
    final Object logic;
    final Object cpu;
    final CraftingCpuLogic original;
    final boolean timeWheel;

    ImmediateCpu(CraftingCpuLogic logic) {
        this.logic = logic; original = logic;
        cpu = ((CraftingCpuLogicAccessor) logic).ae2ts$getCluster();
        timeWheel = false;
    }

    ImmediateCpu(Object cpu, Object logic) {
        this.cpu = cpu; this.logic = logic; original = null;
        timeWheel = logic.getClass().getName().contains("TimeWheel");
    }

    IGrid grid() { return (IGrid) MachineReflection.call(cpu, "getGrid"); }
    Level level() { return (Level) MachineReflection.call(cpu, "getLevel"); }
    boolean active() { return (boolean) MachineReflection.call(cpu, "isActive"); }
    void dirty() { MachineReflection.call(cpu, "markDirty"); }
    ListCraftingInventory inventory() {
        return original != null ? original.getInventory() : (ListCraftingInventory) MachineReflection.call(logic, "getInventory");
    }
    Object job() { return original != null ? ((CraftingCpuLogicAccessor) original).ae2ts$getJob() : MachineReflection.get(logic, "job"); }
    @SuppressWarnings("unchecked") Map<IPatternDetails, Object> tasks(Object job) {
        return original != null ? ((ExecutingCraftingJobAccessor) job).ae2ts$getTasks()
                : (Map<IPatternDetails, Object>) MachineReflection.get(job, "tasks");
    }
    ICraftingLink link() {
        return original != null ? original.getLastLink() : (ICraftingLink) MachineReflection.call(logic, "getLastLink");
    }
    long count(Object progress) { return original != null ? ((CraftingTaskProgressAccessor) progress).ae2ts$getValue()
            : ((Number) MachineReflection.get(progress, "value")).longValue(); }
    void count(Object progress, long value) {
        if (original != null) ((CraftingTaskProgressAccessor) progress).ae2ts$setValue(value);
        else MachineReflection.set(progress, "value", value);
    }
    org.ae2ts.ae2ts.crafting.amount.ExactCpuJob exact() {return org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.get(logic);}
    long stored(AEKey key) { return exact()!=null ? org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.display(exact().inventory.getOrDefault(key,org.ae2ts.ae2ts.crafting.amount.ExactCount.ZERO)) : inventory().list.get(key); }
    long waiting(AEKey key) { return original != null ? original.getWaitingFor(key)
            : ((Number) MachineReflection.call(logic, "getWaitingFor", key)).longValue(); }
    long pending(AEKey key) { return original != null ? original.getPendingOutputs(key)
            : ((Number) MachineReflection.call(logic, "getPendingOutputs", key)).longValue(); }
    void changed(AEKey key) {
        if (original != null) ((CraftingCpuLogicAccessor) original).ae2ts$postChange(key);
        else MachineReflection.call(logic, "postChange", key);
    }
    void addWaiting(Object job, AEKey key, long amount) {
        if (original != null) ((ExecutingCraftingJobAccessor) job).ae2ts$getWaitingFor().insert(key, amount, Actionable.MODULATE);
        else if (timeWheel) MachineReflection.call(logic, "insertWaitingFor", job, key, amount);
        else ((ListCraftingInventory) MachineReflection.get(job, "waitingFor")).insert(key, amount, Actionable.MODULATE);
    }
    void addMaxItems(Object job, AEKey key, long amount) {
        if (original != null) ((ElapsedTimeTrackerAccessor) ((ExecutingCraftingJobAccessor) job).ae2ts$getTimeTracker())
                .ae2ts$addMaxItems(amount, key.getType());
        else MachineReflection.call(MachineReflection.get(job, "timeTracker"), "addMaxItems", amount, key.getType());
    }
    void taskChanged(Object job, IPatternDetails pattern, long operations) {
        if (timeWheel) {
            MachineReflection.call(job, "removePendingOutputs", pattern, operations);
            MachineReflection.set(logic, "queueRebuildNeeded", true);
        }
    }
    GenericStack finalOutput() { return original != null ? original.getFinalJobOutput()
            : (GenericStack) MachineReflection.call(logic, "getFinalJobOutput"); }
    long insert(AEKey key, long amount) { return original != null ? original.insert(key, amount, Actionable.MODULATE)
            : ((Number) MachineReflection.call(logic, "insert", key, amount, Actionable.MODULATE)).longValue(); }
    void storeIfFinished() {
        if (job() == null) {
            if (original != null) original.storeItems();
            else MachineReflection.call(logic, "storeItems");
        }
    }
    int dispatch(int operations) {
        if (original == null || original.isJobSuspended() || original.getLastLink() == null
                || original.getLastLink().isCanceled() || !active()) return 0;
        operations = Math.max(1, operations);
        if (exact() != null) return exact().dispatch(logic,operations);
        return original.executeCrafting(operations,(appeng.me.service.CraftingService)grid().getCraftingService(),
                grid().getEnergyService(),level());
    }
}
