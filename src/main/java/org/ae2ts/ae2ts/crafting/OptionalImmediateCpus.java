package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import appeng.api.networking.crafting.ICraftingCPU;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class OptionalImmediateCpus {
    private static final Map<ICraftingCPU, UUID> REQUESTS = new WeakHashMap<>();
    private OptionalImmediateCpus() {}
    static boolean isRequested(UUID id) { return REQUESTS.containsValue(id); }

    public static void request(ICraftingCPU cpu) {
        request(cpu,java.util.List.of());
    }

    public static void request(ICraftingCPU cpu,java.util.List<appeng.api.stacks.AEKey> order) {
        request(cpu,order,null);
    }

    public static void request(ICraftingCPU cpu,java.util.List<appeng.api.stacks.AEKey> order,UUID requester) {
        if(!ImmediateExecutionAccess.allowed(cpu,true))return;
        try {
            ImmediateCpu adapter = adapter(cpu);
            if (adapter == null || !adapter.active() || adapter.link() == null || adapter.job() == null) return;
            if (adapter.link().getCraftingID().equals(REQUESTS.get(cpu))) return;
            // Closed-loop seed accounting uses a separate ledger; leave it with the addon's executor.
            if (adapter.timeWheel && ((boolean) MachineReflection.get(adapter.job(), "closedLoopJob")
                    || (boolean) MachineReflection.get(adapter.job(), "softCancelling"))) return;
            REQUESTS.put(cpu, adapter.link().getCraftingID());
            MachineReflection.call(adapter.logic, "setJobSuspended", false);
            adapter.dirty();
            ImmediateExecution.start(adapter,order,requester);
            ImmediateExecution.tick(adapter);
        } catch (RuntimeException unsupported) {
            REQUESTS.remove(cpu);
            org.slf4j.LoggerFactory.getLogger(OptionalImmediateCpus.class).debug("Unsupported optional CPU version", unsupported);
        }
    }

    public static boolean dispatch(Object logic, appeng.api.networking.crafting.ICraftingProvider provider,
            appeng.api.crafting.IPatternDetails pattern, appeng.api.stacks.KeyCounter[] inputs,
            java.util.function.BooleanSupplier push) {
        UUID job = null;
        java.util.List<ImmediateExecution.Snapshot> before = java.util.List.of();
        appeng.api.stacks.KeyCounter[] copy = null;
        try {
            var cpu = (ICraftingCPU) MachineReflection.get(logic, "cpu");
            var adapter = new ImmediateCpu(cpu, logic);
            if (adapter.link() != null) {
                job = adapter.link().getCraftingID();
                if (isRequested(job) && ImmediateExecution.holdDispatch(adapter, pattern)) return false;
                before = ImmediateExecution.beforePush(provider);
                copy = ImmediateExecution.copyInputs(inputs);
            }
        } catch (RuntimeException unsupported) {
            org.slf4j.LoggerFactory.getLogger(OptionalImmediateCpus.class)
                    .debug("Unable to track ordinary optional CPU dispatch", unsupported);
        }
        boolean pushed = org.ae2ts.ae2ts.crafting.amount.PlannerDelivery.observe(
                job, provider, pattern, inputs, 1, push::getAsBoolean);
        if (pushed && job != null && copy != null) ImmediateExecution.afterBatch(job, pattern, copy, 1, before);
        return pushed;
    }

    private static ImmediateCpu adapter(ICraftingCPU cpu) {
        String name = cpu.getClass().getName();
        if (name.equals("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPU"))
            return new ImmediateCpu(cpu, MachineReflection.get(cpu, "craftingLogic"));
        if (name.equals("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCPU"))
            return new ImmediateCpu(cpu, MachineReflection.call(cpu, "getCraftingLogic"));
        return null;
    }

    public static void save(Object logic,net.minecraft.nbt.CompoundTag data,net.minecraft.core.HolderLookup.Provider registries) {
        var cpu = (ICraftingCPU)MachineReflection.get(logic,"cpu");
        var id = REQUESTS.get(cpu);
        if (id != null) data.putUUID("Ae2tsImmediateJob",id);
        ImmediateExecution.save(new ImmediateCpu(cpu,logic),data,registries);
    }
    public static void load(Object logic,net.minecraft.nbt.CompoundTag data) {
        var cpu = (ICraftingCPU)MachineReflection.get(logic,"cpu");
        REQUESTS.remove(cpu);
        ImmediateExecution.load(logic,data);
        if (data.hasUUID("Ae2tsImmediateJob")) REQUESTS.put(cpu,data.getUUID("Ae2tsImmediateJob"));
    }
    public static void finish(Object logic) {
        var cpu = (ICraftingCPU)MachineReflection.get(logic,"cpu");
        ImmediateExecution.finish(new ImmediateCpu(cpu,logic));
        REQUESTS.remove(cpu);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Pre event) {
        for (var cpu : new ArrayList<>(REQUESTS.keySet())) {
            try {
                var adapter = adapter(cpu);
                if (adapter == null || adapter.link() == null || !adapter.link().getCraftingID().equals(REQUESTS.get(cpu))
                        || adapter.link().isCanceled()) { REQUESTS.remove(cpu); continue; }
                if (!(boolean) MachineReflection.call(adapter.logic, "isJobSuspended")) ImmediateExecution.tick(adapter);
            } catch (RuntimeException unsupported) {
                REQUESTS.remove(cpu);
                org.slf4j.LoggerFactory.getLogger(OptionalImmediateCpus.class).debug("Unsupported optional CPU version", unsupported);
            }
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) { REQUESTS.clear(); ImmediateExecution.clear(); }
}
