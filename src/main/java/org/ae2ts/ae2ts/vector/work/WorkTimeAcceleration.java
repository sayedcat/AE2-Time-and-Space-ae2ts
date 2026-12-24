package org.ae2ts.ae2ts.vector.work;

import java.util.*;
import appeng.api.config.Actionable;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class WorkTimeAcceleration {
    private static final Map<BlockEntity, Clock> CLOCKS = new WeakHashMap<>();
    private static final class Clock { long last = Long.MIN_VALUE, offset; }
    private static final class Attempt {
        final BlockEntity machine;
        long work;
        boolean paid;
        Attempt(BlockEntity machine) { this.machine = machine; }
    }
    private static Attempt current;
    private static final Set<BlockEntity> ACTIVE=Collections.newSetFromMap(new IdentityHashMap<>());
    private record Supplier(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost host,int tier){}
    private WorkTimeAcceleration() {}
    public static long costMilliBuckets(int tier) { return 500L << tier; }
    public static String costBucketsLabel(int tier) {
        return java.math.BigDecimal.valueOf(costMilliBuckets(tier), 3).stripTrailingZeros().toPlainString();
    }
    public static BlockEntity currentMachine() { return current == null ? null : current.machine; }
    public static void progressed(BlockEntity machine, long ticks) {
        if (current != null && current.machine == machine && ticks > 0) current.work++;
    }
    public static boolean accelerating(BlockEntity machine) {
        return current != null && current.machine == machine && current.paid;
    }

    /**
     * AE crafting CPUs and molecular assemblers keep their own scheduler and
     * parallel budget. Molecular assembly is excluded from both time collection
     * and acceleration; ordinary resource transfers keep their native rules.
     */
    public static boolean accelerationExcluded(BlockEntity machine) {
        if (machine == null) return false;
        if (MolecularAssemblyPolicy.excluded(machine)) return true;
        for (Class<?> type=machine.getClass();type!=null;type=type.getSuperclass()) {
            if (type.getName().equals("io.github.lounode.ae2cs.common.block.entity.MeteoritePatternProviderBlockEntity")) return true;
        }
        String name = machine.getClass().getName().toLowerCase(Locale.ROOT);
        return name.contains("molecularassembler")
                || name.contains("molecular_assembler")
                || name.contains("craftingcpu")
                || name.contains("crafting_cpu")
                || name.contains("craftingthread")
                || name.contains("crafting_thread")
                || name.contains("assemblermatrix")
                || name.contains("assembler_matrix")
                || name.contains("superassembler")
                || name.contains("advcrafting")
                || name.contains("quantumcrafter");
    }
    /** Local clock for adapters whose recipe progress is gated on world time. World time is never changed. */
    public static long machineTime(BlockEntity machine, long worldTime) {
        var clock = CLOCKS.get(machine);
        return clock == null ? worldTime : worldTime + clock.offset;
    }
    public static void tick(BlockEntity machine, Runnable tick) {
        tick(machine, tick, tick);
    }
    public static void tick(BlockEntity machine, Runnable tick, Runnable extraTick) {
        int watchRate=watchRate(machine);
        if (machine.getLevel() == null || machine.getLevel().isClientSide() || !WorkTimeCollection.watched(machine) && watchRate<=1) {
            tick.run(); return;
        }
        // World and network ticks can nest. The outer invocation owns payment and observations.
        if (ACTIVE.contains(machine)) { tick.run(); return; }
        var previous = current;
        var attempt = new Attempt(machine);
        current = attempt;
        ACTIVE.add(machine);
        try {
            observed(machine, tick);
            // AE and addon CPU/assembler schedulers run only their native tick.
            // Molecular assembly reports are also rejected by the collector.
            if (accelerationExcluded(machine)) return;
            if (machine.isRemoved() || !WorkTimeCollection.participants(machine, false).isEmpty()) return;
            var clock = CLOCKS.computeIfAbsent(machine, k -> new Clock());
            long now = machine.getLevel().getGameTime();
            if (clock.last == now) return;
            if(watchRate>1){
                clock.last=now;attempt.paid=true;
                for(int i=1;i<watchRate;i++){
                    if(machine.isRemoved()||machine.getLevel().getBlockEntity(machine.getBlockPos())!=machine)break;
                    clock.offset++;extraTick.run();
                }
                return;
            }
            // Acceleration runs native ticks regardless of recipe/progress adapters.
            // Only collection needs to identify successful work.
            var suppliers = new ArrayList<Supplier>();
            for(var host:WorkTimeCollection.participants(machine,true)){
                int tier=host.timeAccelerationTier(machine.getBlockPos());if(tier>=0)suppliers.add(new Supplier(host,tier));
            }
            suppliers.sort(Comparator.comparingInt(Supplier::tier).reversed().thenComparingLong(s->s.host().getBlockEntity().getBlockPos().asLong()));
            for (var supplier : suppliers) {
                int tier=supplier.tier();var host=supplier.host();
                if(tier!=suppliers.getFirst().tier())break;
                var grid = host.timeLogic().grid();
                if (grid == null) continue;
                var inventory = grid.getStorageService().getInventory();
                var source = host.timeLogic().source();
                long cost = costMilliBuckets(tier);
                if (inventory.extract(TimeKey.INSTANCE, cost, Actionable.SIMULATE, source) != cost) continue;
                long paid = inventory.extract(TimeKey.INSTANCE, cost, Actionable.MODULATE, source);
                if (paid != cost) { if (paid > 0) refund(host, paid); continue; }
                clock.last = now;
                attempt.paid = true;
                boolean executed = false;
                try {
                    for (int i = 1; i < (128 << tier); i++) {
                        if (machine.isRemoved() || machine.getLevel().getBlockEntity(machine.getBlockPos()) != machine
                                || !host.timeLogic().online()) break;
                        clock.offset++;
                        executed = true;
                        extraTick.run();
                    }
                } finally {
                    if (!executed) refund(host, paid);
                }
                return;
            }
        } finally { ACTIVE.remove(machine);current = previous; }
    }
    public static int watchRate(BlockEntity machine){return machine.getLevel() instanceof net.minecraft.server.level.ServerLevel level?org.ae2ts.ae2ts.equipment.parity.ParityWatchAreas.get(level).targetRate(level,machine.getBlockPos()):1;}
    private static void observed(BlockEntity machine, Runnable tick) {
        var sample = WorkProgressObservers.before(machine);
        long reports = current.work;
        tick.run();
        // A precise hook takes precedence over a broad adapter for the same invocation.
        if (current.work == reports) WorkProgressObservers.after(machine, sample);
    }
    private static void refund(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost host, long amount) {
        var grid = host.timeLogic().grid();
        long returned = grid == null ? 0 : grid.getStorageService().getInventory().insert(
                TimeKey.INSTANCE, amount, Actionable.MODULATE, host.timeLogic().source());
        if (returned < amount) host.getReturnInventory().receive(TimeKey.INSTANCE, amount - returned, n -> n);
    }
}
