package org.ae2ts.ae2ts.vector;

import java.util.*;
import appeng.api.networking.*;
import appeng.blockentity.networking.ControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

/** Remote connections belong to the native AE graph, never to the bridge interface's node. */
public final class VectorChannels {
    private record Claim(IGridNode source, VectorConnections.Port output, long order, String tie) {}
    private record Edge(IGridNode a, IGridNode b) {
        @Override public boolean equals(Object value) {
            return value instanceof Edge e && (a == e.a && b == e.b || a == e.b && b == e.a);
        }
        @Override public int hashCode() { return System.identityHashCode(a) ^ System.identityHashCode(b); }
    }
    private record Relay(BlockState block, IManagedGridNode managed) {}
    private static final class State {
        final Map<BlockPos, Relay> relays = new HashMap<>();
        final Map<Edge, IGridConnection> edges = new HashMap<>();
    }
    private static final Map<ServerLevel, State> LEVELS = new WeakHashMap<>();

    public static void refresh(ServerLevel level, List<TimeTechInterfaceBlockEntity> hosts) {
        var claims = new HashMap<BlockPos, Claim>();
        for (var host : hosts) {
            if (host.isRemoved() || !level.hasChunkAt(host.getBlockPos())
                    || level.getBlockEntity(host.getBlockPos()) != host || host.getMainNode().isActive()) continue;
            var links = host.vectorConnections();
            IGridNode source = null;
            long inputOrder = -1;
            int inputNumber = -1;
            for (var port : links.ports()) {
                var settings = links.settings(port);
                if (!port.connected() || !settings.inputEnabled() || settings.input() == VectorResourceMode.REJECT
                        || !level.hasChunkAt(port.target())
                        || !(level.getBlockEntity(port.target()) instanceof ControllerBlockEntity)) continue;
                var node = GridHelper.getExposedNode(level, port.target(), port.targetFace());
                long order = links.channelOrder(port.number());
                if (node != null && (order > inputOrder || order == inputOrder && port.number() > inputNumber)) {
                    source = node; inputOrder = order; inputNumber = port.number();
                }
            }
            if (source == null) continue;
            for (var port : links.ports()) {
                var settings = links.settings(port);
                if (!port.connected() || !settings.outputEnabled() || !settings.output().outputsResources()
                        || !level.hasChunkAt(port.target()) || level.getBlockState(port.target()).isAir()) continue;
                var claim = new Claim(source, port, Math.max(inputOrder, links.channelOrder(port.number())),
                        links.identity() + ":" + port.number());
                claims.merge(port.target(), claim, (a, b) -> b.order > a.order
                        || b.order == a.order && b.tie.compareTo(a.tie) > 0 ? b : a);
            }
        }
        if (claims.isEmpty() && !LEVELS.containsKey(level)) return;
        var state = LEVELS.computeIfAbsent(level, ignored -> new State());
        var anchors = new HashMap<BlockPos, IGridNode>();
        var proxyPositions = new HashSet<BlockPos>();
        for (var entry : claims.entrySet()) {
            var pos = entry.getKey();
            var claim = entry.getValue();
            if (GridHelper.getNodeHost(level, pos) != null) {
                var node = GridHelper.getExposedNode(level, pos, claim.output.targetFace());
                if (node != null) anchors.put(pos, node);
            } else {
                proxyPositions.add(pos);
                var block = level.getBlockState(pos);
                var relay = state.relays.get(pos);
                if (relay != null && relay.block != block) { relay.managed.destroy(); state.relays.remove(pos); relay = null; }
                if (relay == null) {
                    var managed = GridHelper.createManagedNode(pos, new IGridNodeListener<BlockPos>() {
                        @Override public void onSaveChanges(BlockPos owner, IGridNode node) {}
                    }).setFlags(GridFlags.DENSE_CAPACITY).setIdlePowerUsage(0).setInWorldNode(false);
                    managed.create(level, pos);
                    relay = new Relay(block, managed);
                    state.relays.put(pos, relay);
                }
                anchors.put(pos, relay.managed.getNode());
            }
        }
        for (var pos : List.copyOf(state.relays.keySet())) if (!proxyPositions.contains(pos)) {
            state.relays.remove(pos).managed.destroy();
        }
        var desired = new HashSet<Edge>();
        for (var entry : anchors.entrySet()) {
            var pos = entry.getKey(); var anchor = entry.getValue();
            add(desired, claims.get(pos).source, anchor);
            for (var side : Direction.values()) {
                var adjacent = pos.relative(side);
                if (!level.hasChunkAt(adjacent)) continue;
                // Explicitly targeted adjacent blocks conduct even when both are ordinary stone.
                add(desired, anchor, anchors.get(adjacent));
                if (proxyPositions.contains(pos))
                    add(desired, anchor, GridHelper.getExposedNode(level, adjacent, side.getOpposite()));
            }
        }
        for (var entry : List.copyOf(state.edges.entrySet())) {
            var edge = entry.getKey(); var connection = entry.getValue();
            boolean alive = edge.a.getConnections().contains(connection) && edge.b.getConnections().contains(connection);
            if (!desired.contains(edge) || !alive) {
                if (alive) connection.destroy();
                state.edges.remove(edge);
            }
        }
        for (var edge : desired) if (!state.edges.containsKey(edge)) {
            boolean existing = edge.a.getConnections().stream().anyMatch(c -> c.getOtherSide(edge.a) == edge.b);
            if (!existing) state.edges.put(edge, GridHelper.createConnection(edge.a, edge.b));
        }
        if (claims.isEmpty()) LEVELS.remove(level);
    }
    private static void add(Set<Edge> edges, IGridNode a, IGridNode b) {
        if (a != null && b != null && a != b) edges.add(new Edge(a, b));
    }
    public static void unload(ServerLevel level) {
        var state = LEVELS.remove(level);
        if (state == null) return;
        for (var entry : state.edges.entrySet())
            if (entry.getKey().a.getConnections().contains(entry.getValue())
                    && entry.getKey().b.getConnections().contains(entry.getValue())) entry.getValue().destroy();
        state.relays.values().forEach(relay -> relay.managed.destroy());
    }
    private VectorChannels() {}
}
