package org.ae2ts.ae2ts.vector;

import appeng.api.AECapabilities;
import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEFluidKey;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import java.util.function.LongUnaryOperator;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.ae2ts.ae2ts.meinterface.TimeInterfaceReturnInventory;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceLogic;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.ae2ts.ae2ts.substance.TimeStorage;
import org.ae2ts.ae2ts.substance.TimeSubstanceRegistration;

/** Only extract through the selected face. Never query a whole ME network as a machine buffer. */
public final class VectorTransfer {
    private static final int SCAN_LIMIT = 64;
    private VectorTransfer() {}
    public static void pull(TimeTechInterfaceHost host, VectorConnections.Port port, long scan, VectorResourceMode mode) {
        if (mode == VectorResourceMode.REJECT) return;
        var level = host.getBlockEntity().getLevel();
        if (level == null || level.isClientSide() || !level.hasChunkAt(port.target())
                || level.getBlockState(port.target()).isAir()) return;
        // Work time is mutually blocked per target; non-time resources remain independent.
        var machine = level.getBlockEntity(port.target());
        if (org.ae2ts.ae2ts.vector.work.MolecularAssemblyPolicy.excluded(machine)) {
            if (mode == VectorResourceMode.TIME) return;
            mode = VectorResourceMode.ITEMS;
        }
        if (machine != null && org.ae2ts.ae2ts.vector.work.WorkTimeCollection.conflict(machine)) {
            if (mode == VectorResourceMode.TIME) return;
            mode = VectorResourceMode.ITEMS;
        }
        var dest = host.getReturnInventory();
        var generic = level.getCapability(AECapabilities.GENERIC_INTERNAL_INV, port.target(), port.targetFace());
        if (generic != null) pullGeneric(generic, dest, scan, mode, host, machine);
        else {
            var items = level.getCapability(Capabilities.ItemHandler.BLOCK, port.target(), port.targetFace());
            if (items != null && mode != VectorResourceMode.TIME) pullItems(items, dest, scan, host);
            var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, port.target(), port.targetFace());
            if (fluids != null && mode != VectorResourceMode.TIME && !protectFuel(host, machine)) pullFluids(fluids, dest, scan, host);
        }
        // Some machines expose their time buffer independently of item automation.
        host.keyTransfers().pull(host, port, scan, mode, generic);
        if (mode != VectorResourceMode.ITEMS && (generic == null || !generic.isSupportedType(TimeKey.INSTANCE))) {
            var time = level.getCapability(TimeSubstanceRegistration.MACHINE_TIME, port.target(), port.targetFace());
            if (time != null) pullTime(time, dest);
        }
    }
    public static void pullGeneric(GenericInternalInventory source, TimeInterfaceReturnInventory dest, long tick) {
        pullGeneric(source, dest, tick, VectorResourceMode.BOTH);
    }
    public static void pullGeneric(GenericInternalInventory source, TimeInterfaceReturnInventory dest, long tick, VectorResourceMode mode) {
        pullGeneric(source,dest,tick,mode,null,null);
    }
    private static boolean protectFuel(TimeTechInterfaceHost host, net.minecraft.world.level.block.entity.BlockEntity machine) {
        return host instanceof TimeTechInterfaceBlockEntity block && !block.getMainNode().isActive()
                && VectorAirBridge.fuelTank(machine);
    }
    private static void pullGeneric(GenericInternalInventory source, TimeInterfaceReturnInventory dest, long tick, VectorResourceMode mode, TimeTechInterfaceHost host,
            net.minecraft.world.level.block.entity.BlockEntity machine) {
        if (source == dest || !source.canExtract() || source.size() == 0) return;
        int count = Math.min(SCAN_LIMIT, source.size());
        int first = (int) Math.floorMod(tick * SCAN_LIMIT, source.size());
        for (int i = 0; i < count; i++) {
            int slot = (first + i) % source.size();
            var stack = source.getStack(slot);
            if (stack == null || !mode.accepts(stack.what()) || VectorKeyTransfer.bridgedEnergy(host,stack.what())) continue;
            if (stack.what() instanceof AEFluidKey && protectFuel(host, machine)) continue;
            long limit = inputRemaining(host, stack.what());
            if (limit <= 0) continue; // Later slots may still contain time.
            long available = source.extract(slot, stack.what(), Math.min(limit, stack.amount()), Actionable.SIMULATE);
            receiveInput(host, dest, stack.what(), available, n -> source.extract(slot, stack.what(), n, Actionable.MODULATE));
        }
    }
    public static void pullItems(IItemHandler source, TimeInterfaceReturnInventory dest, long tick) {
        pullItems(source, dest, tick, null);
    }
    private static long inputRemaining(TimeTechInterfaceHost host, AEKey key) {
        return host == null || key == TimeKey.INSTANCE ? Long.MAX_VALUE : host.keyTransfers().inputRemaining(host);
    }
    private static long receiveInput(TimeTechInterfaceHost host, TimeInterfaceReturnInventory dest, AEKey key,
            long offered, LongUnaryOperator extract) {
        return host == null || key == TimeKey.INSTANCE ? dest.receive(key, offered, extract)
                : host.keyTransfers().receiveInput(host, key, offered, extract);
    }
    private static void pullItems(IItemHandler source, TimeInterfaceReturnInventory dest, long tick, TimeTechInterfaceHost host) {
        if (source.getSlots() == 0) return;
        int count = Math.min(SCAN_LIMIT, source.getSlots());
        int first = (int) Math.floorMod(tick * SCAN_LIMIT, source.getSlots());
        for (int i = 0; i < count; i++) {
            int slot = (first + i) % source.getSlots();
            int request = (int)Math.min(Integer.MAX_VALUE, inputRemaining(host, null));
            if (request == 0) break;
            var simulated = VectorBulkExtraction.extract(source, slot, request, true);
            if (simulated.isEmpty()) continue;
            var key = AEItemKey.of(simulated);
            receiveInput(host, dest, key, simulated.getCount(), n -> VectorBulkExtraction.extract(source, slot, (int) n, false).getCount());
        }
    }
    public static void pullTime(TimeStorage source, TimeInterfaceReturnInventory dest) {
        dest.receive(TimeKey.INSTANCE, source.amount(), n -> source.extract(n, Actionable.MODULATE));
    }
    public static void pullFluids(IFluidHandler source, TimeInterfaceReturnInventory dest, long scan) {
        pullFluids(source, dest, scan, null);
    }
    private static void pullFluids(IFluidHandler source, TimeInterfaceReturnInventory dest, long scan, TimeTechInterfaceHost host) {
        int tanks = source.getTanks();
        if (tanks == 0) return;
        int first = (int)Math.floorMod(scan * SCAN_LIMIT, tanks);
        for (int i = 0; i < Math.min(SCAN_LIMIT, tanks); i++) {
            var fluid = source.getFluidInTank((first + i) % tanks);
            if (fluid.isEmpty()) continue;
            int request = (int)Math.min(Integer.MAX_VALUE, inputRemaining(host, null));
            if (request == 0) break;
            var simulated = source.drain(fluid.copyWithAmount(request), IFluidHandler.FluidAction.SIMULATE);
            if (simulated.isEmpty()) continue;
            var key = AEFluidKey.of(simulated);
            receiveInput(host, dest, key, simulated.getAmount(), n -> source.drain(key.toStack((int)n), IFluidHandler.FluidAction.EXECUTE).getAmount());
        }
    }
    public static void push(TimeTechInterfaceHost host, VectorConnections.Port port, long scan, VectorResourceMode mode) {
        if (mode == VectorResourceMode.REJECT) return;
        // Time output is paid work acceleration, never a deposit into the target's time buffer.
        if (mode == VectorResourceMode.TIME) return;
        mode = VectorResourceMode.ITEMS;
        var level = host.getBlockEntity().getLevel();
        if (level == null || level.isClientSide() || !level.hasChunkAt(port.target()) || level.getBlockState(port.target()).isAir()) return;
        var source = host instanceof TimeTechInterfaceBlockEntity block && !block.getMainNode().isActive()
                ? block.getOfflineVectorInventory() : host.getStorage();
        // A vector sent to an interface is a return, never a write into its stocking row.
        var generic = host instanceof TimeTechInterfaceBlockEntity
                && level.getBlockEntity(port.target()) instanceof TimeTechInterfaceBlockEntity target
                ? target.getReturnInventory()
                : level.getCapability(AECapabilities.GENERIC_INTERNAL_INV, port.target(), port.targetFace());
        if (generic != null) pushGeneric(source, generic, mode, scan, host);
        else {
            var items = level.getCapability(Capabilities.ItemHandler.BLOCK, port.target(), port.targetFace());
            var fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, port.target(), port.targetFace());
            if (items != null && mode != VectorResourceMode.TIME) pushItems(source, items, mode, scan);
            if (fluids != null && mode != VectorResourceMode.TIME) pushFluids(source, fluids, mode);
        }
        host.keyTransfers().push(host, port, source, generic);
        if (mode != VectorResourceMode.ITEMS && (generic == null || !generic.isSupportedType(TimeKey.INSTANCE))) {
            var time = level.getCapability(TimeSubstanceRegistration.MACHINE_TIME, port.target(), port.targetFace());
            if (time != null) pushTime(source, time);
        }
    }
    static void send(GenericInternalInventory source, int slot, AEKey key, long room, LongUnaryOperator insert) {
        // A stock slot's finite insertion capacity does not limit extraction
        // from an unlimited network-backed slot. The source enforces availability.
        long wanted = Math.min(Math.max(0, room), Integer.MAX_VALUE);
        if (wanted == 0) return;
        long taken = source.extract(slot, key, wanted, Actionable.MODULATE);
        if (taken == 0) return;
        long accepted = insert.applyAsLong(taken);
        if (accepted < 0 || accepted > taken) throw new IllegalStateException("Invalid vector destination insertion amount");
        if (accepted < taken) {
            long restored = TimeTechInterfaceLogic.restoreTransferRemainder(
                    source, slot, key, taken - accepted);
            if (restored != taken - accepted) throw new IllegalStateException("Vector source rejected its own remainder");
        }
    }
    public static void pushGeneric(GenericInternalInventory source, GenericInternalInventory dest, VectorResourceMode mode) {
        pushGeneric(source, dest, mode, 0);
    }
    public static void pushGeneric(GenericInternalInventory source, GenericInternalInventory dest, VectorResourceMode mode, long scan) {
        pushGeneric(source,dest,mode,scan,null);
    }
    private static void pushGeneric(GenericInternalInventory source, GenericInternalInventory dest, VectorResourceMode mode, long scan, TimeTechInterfaceHost host) {
        if (source == dest || !source.canExtract() || !dest.canInsert()) return;
        for (int slot = 0; slot < source.size(); slot++) {
            var key = source.getKey(slot);
            if (!mode.accepts(key)) continue;
            for (int d = 0; d < Math.min(SCAN_LIMIT, dest.size()); d++) {
                int target = (int)Math.floorMod(scan * SCAN_LIMIT + d, dest.size());
                long available = source.extract(slot, key, Integer.MAX_VALUE, Actionable.SIMULATE);
                long room = dest.insert(target, key, available, Actionable.SIMULATE);
                send(source, slot, key, room, n -> dest.insert(target, key, n, Actionable.MODULATE));
            }
        }
    }
    public static void pushItems(GenericInternalInventory source, IItemHandler dest, VectorResourceMode mode) {
        pushItems(source, dest, mode, 0);
    }
    public static void pushItems(GenericInternalInventory source, IItemHandler dest, VectorResourceMode mode, long scan) {
        if (!source.canExtract()) return;
        for (int slot = 0; slot < source.size(); slot++) {
            if (!(source.getKey(slot) instanceof AEItemKey key) || !mode.accepts(key)) continue;
            boolean unlimited = TimeTechInterfaceLogic.isUnlimitedStock(source, slot);
            for (int d = 0; d < Math.min(SCAN_LIMIT, dest.getSlots()); d++) {
                int target = (int)Math.floorMod(scan * SCAN_LIMIT + d, dest.getSlots());
                // A bulk slot can accept far more than one vanilla stack. Let the handler
                // simulate the actual fit before debiting this unlimited network slot.
                int limit = unlimited ? dest.getSlotLimit(target) : key.getMaxStackSize();
                if (limit <= 0) continue;
                int available = (int) Math.min(limit, source.extract(slot, key, limit, Actionable.SIMULATE));
                if (available <= 0) break;
                int room = available - dest.insertItem(target, key.toStack(available), true).getCount();
                send(source, slot, key, room, n -> n - dest.insertItem(target, key.toStack((int)n), false).getCount());
            }
        }
    }
    public static void pushFluids(GenericInternalInventory source, IFluidHandler dest, VectorResourceMode mode) {
        if (!source.canExtract()) return;
        for (int slot = 0; slot < source.size(); slot++) {
            if (!(source.getKey(slot) instanceof AEFluidKey key) || !mode.accepts(key)) continue;
            int available = (int)Math.min(Integer.MAX_VALUE, source.extract(slot, key, Integer.MAX_VALUE, Actionable.SIMULATE));
            int room = dest.fill(key.toStack(available), IFluidHandler.FluidAction.SIMULATE);
            send(source, slot, key, room, n -> dest.fill(key.toStack((int)n), IFluidHandler.FluidAction.EXECUTE));
        }
    }
    public static void pushTime(GenericInternalInventory source, TimeStorage dest) {
        if (!source.canExtract()) return;
        for (int slot = 0; slot < source.size(); slot++) {
            if (source.getKey(slot) != TimeKey.INSTANCE) continue;
            long available = source.extract(slot, TimeKey.INSTANCE, Integer.MAX_VALUE, Actionable.SIMULATE);
            send(source, slot, TimeKey.INSTANCE, dest.insert(available, Actionable.SIMULATE), n -> dest.insert(n, Actionable.MODULATE));
        }
    }

}
