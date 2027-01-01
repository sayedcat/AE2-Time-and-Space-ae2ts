package org.ae2ts.ae2ts.vector;

import appeng.api.behaviors.ExternalStorageStrategy;
import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.behaviors.StackExportStrategy;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.parts.automation.StackWorldBehaviors;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceHost;
import org.ae2ts.ae2ts.substance.TimeKeyType;

/** Per-host, bounded capability caches. Addons retain ownership of key/handler conversion. */
public final class VectorKeyTransfer {
    private record Endpoint(BlockPos pos, Direction side) {}
    private record Adapters(Map<AEKeyType, ExternalStorageStrategy> storage, StackExportStrategy export) {}
    private final Map<Endpoint, Adapters> endpoints = new LinkedHashMap<>(16, .75f, true);
    private long inputTick = Long.MIN_VALUE;
    private long inputRemaining;
    public long inputLimit(TimeTechInterfaceHost host) {
        return host.inputLimit();
    }
    /** The clock grants one allowance per round, shared by every port and non-time key. */
    public void beginInputRound(TimeTechInterfaceHost host, long tick) {
        long limit = inputLimit(host);
        if (inputTick == tick && inputRemaining < limit && host.getMainNode().isActive()) {
            // At sub-tick intervals, make room for the next round before the normal end-of-tick return.
            var grid = host.getMainNode().getGrid();
            if (grid != null) host.getReturnInventory().returnInputToNetwork(
                    grid.getStorageService().getInventory(), host.timeLogic().source(), limit - inputRemaining);
        }
        inputTick = tick;
        inputRemaining = limit;
    }
    public long inputRemaining(TimeTechInterfaceHost host) {
        long tick = host.getBlockEntity().getLevel().getGameTime();
        if (inputTick != tick) beginInputRound(host, tick);
        return inputRemaining;
    }
    public long receiveInput(TimeTechInterfaceHost host, AEKey key, long offered, java.util.function.LongUnaryOperator extract) {
        long reserved = Math.min(Math.max(0, offered), inputRemaining(host));
        if (reserved == 0) return 0;
        inputRemaining -= reserved;
        long moved = 0;
        try { return moved = host.getReturnInventory().receiveInput(key, reserved, extract); }
        finally { inputRemaining += reserved - moved; }
    }

    private Adapters adapters(ServerLevel level, VectorConnections.Port port) {
        var endpoint = new Endpoint(port.target(), port.targetFace());
        var result = endpoints.get(endpoint);
        if (result == null) {
            result = new Adapters(StackWorldBehaviors.createExternalStorageStrategies(level, endpoint.pos(), endpoint.side()),
                    StackWorldBehaviors.createExportFacade(level, endpoint.pos(), endpoint.side()));
            endpoints.put(endpoint, result);
            if (endpoints.size() > 64) endpoints.remove(endpoints.keySet().iterator().next());
        }
        return result;
    }

    private static boolean supplemental(AEKeyType type, GenericInternalInventory generic) {
        return type != AEKeyType.items() && type != AEKeyType.fluids() && type != TimeKeyType.INSTANCE
                && (generic == null || !generic.isSupportedType(type));
    }

    static boolean bridgedEnergy(TimeTechInterfaceHost host, AEKey key) {
        return host instanceof org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity block
                && !block.getMainNode().isActive() && key.getId().toString().equals("appflux:fe");
    }

    public void pull(TimeTechInterfaceHost host, VectorConnections.Port port, long scan,
                     VectorResourceMode mode, GenericInternalInventory generic) {
        if (mode == VectorResourceMode.TIME || mode == VectorResourceMode.REJECT || inputRemaining(host) == 0) return;
        var level = (ServerLevel) host.getBlockEntity().getLevel();
        var source = host.timeLogic().source();
        for (var entry : adapters(level, port).storage().entrySet()) {
            var type = entry.getKey();
            if (!supplemental(type, generic)) continue;
            // false preserves output-only restrictions through extract(), without hiding other tanks.
            var storage = entry.getValue().createWrapper(false, () -> {});
            if (storage == null) continue;
            var contents = storage.getAvailableStacks();
            int size = contents.size(), index = 0;
            if (size == 0) continue;
            int first = (int) Math.floorMod(scan * 64, size);
            for (var stack : contents) {
                int offset = Math.floorMod(index++ - first, size);
                AEKey key = stack.getKey();
                if (offset >= 64 || key.getType() != type || !mode.accepts(key) || bridgedEnergy(host,key)) continue;
                long remaining = inputRemaining(host);
                if (remaining == 0) return;
                long available = storage.extract(key, Math.min(remaining, stack.getLongValue()), Actionable.SIMULATE, source);
                receiveInput(host, key, available,
                        n -> storage.extract(key, n, Actionable.MODULATE, source));
            }
        }
    }

    public void push(TimeTechInterfaceHost host, VectorConnections.Port port,
                     GenericInternalInventory stock, GenericInternalInventory generic) {
        if (!stock.canExtract()) return;
        var export = adapters((ServerLevel) host.getBlockEntity().getLevel(), port).export();
        for (int slot = 0; slot < stock.size(); slot++) {
            var key = stock.getKey(slot);
            if (key == null || !supplemental(key.getType(), generic)) continue;
            long available = stock.extract(slot, key, Integer.MAX_VALUE, Actionable.SIMULATE);
            long room = export.push(key, available, Actionable.SIMULATE);
            VectorTransfer.send(stock, slot, key, room, n -> export.push(key, n, Actionable.MODULATE));
        }
    }
}
