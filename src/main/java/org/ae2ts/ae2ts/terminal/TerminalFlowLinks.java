package org.ae2ts.ae2ts.terminal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.WeakHashMap;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;

/** Reverse links from storage exposed by an interface to its mounted storage buses. */
public final class TerminalFlowLinks {
    public interface Network {
        boolean ae2ts$usingMounts();
    }

    public interface Mounted {
        void ae2ts$setFlowNetwork(NetworkStorage network);
    }

    public interface Bridge extends Mounted {
        NetworkStorage ae2ts$flowNetwork();
    }

    public interface Filter {
        boolean ae2ts$shows(AEKey key);
    }

    // A bus can be attached to a different interface without being unmounted.
    // Neither side of this index should keep a disconnected grid alive.
    private static final WeakHashMap<NetworkStorage, Set<Bridge>> PARENTS = new WeakHashMap<>();

    public static void connect(Bridge bridge, MEStorage delegate, NetworkStorage parent) {
        if (delegate instanceof NetworkStorage child) {
            if (parent != null && child != parent) {
                PARENTS.computeIfAbsent(child, ignored -> Collections.newSetFromMap(new WeakHashMap<>())).add(bridge);
            } else {
                var buses = PARENTS.get(child);
                if (buses != null && buses.remove(bridge) && buses.isEmpty()) PARENTS.remove(child);
            }
        } else if (delegate instanceof Mounted mounted && !(delegate instanceof Bridge)) {
            // Drives and ME chests expose their cell through a delegating inventory.
            mounted.ae2ts$setFlowNetwork(parent);
        }
    }

    public static boolean busy(NetworkStorage storage) {
        return ((Network) storage).ae2ts$usingMounts();
    }

    /** Deliver a child event once per visible grid, even across parallel buses and cycles. */
    static void forward(NetworkStorage origin, AEKey key, long amount, boolean input,
                        IActionSource action, TerminalFlowTracker.Source product) {
        var links = PARENTS.get(origin);
        if (links == null || links.isEmpty()) return;
        // The typical one-hop bus needs no graph traversal or per-transfer visited sets.
        if (links.size() == 1) {
            for (var bus : links) {
                var parent = visibleParent(bus, key);
                if (parent == null || product == null && busy(parent)) return;
                if (!PARENTS.containsKey(parent)) {
                    TerminalFlowTracker.publish(parent, key, amount, input, action, product);
                    return;
                }
            }
        }
        var seen = Collections.newSetFromMap(new IdentityHashMap<NetworkStorage, Boolean>());
        var pending = new ArrayList<NetworkStorage>();
        seen.add(origin);
        pending.add(origin);
        // A parent still executing the same transaction will report its own accepted amount.
        // Exclude its ancestors too if another route reaches them first.
        Set<NetworkStorage> deferred = null;
        for (int i = 0; i < pending.size(); i++) {
            var parents = PARENTS.get(pending.get(i));
            if (parents == null) continue;
            for (var bus : parents) {
                var parent = visibleParent(bus, key);
                if (parent == null) continue;
                if (product == null && busy(parent)) {
                    if (deferred == null) deferred = Collections.newSetFromMap(new IdentityHashMap<>());
                    defer(parent, key, deferred);
                } else if (seen.add(parent)) {
                    pending.add(parent);
                }
            }
        }
        for (int i = 1; i < pending.size(); i++) {
            var parent = pending.get(i);
            if (deferred == null || !deferred.contains(parent))
                TerminalFlowTracker.publish(parent, key, amount, input, action, product);
        }
    }

    private static void defer(NetworkStorage parent, AEKey key, Set<NetworkStorage> deferred) {
        if (!deferred.add(parent)) return;
        var pending = new ArrayList<NetworkStorage>();
        pending.add(parent);
        for (int i = 0; i < pending.size(); i++) {
            var parents = PARENTS.get(pending.get(i));
            if (parents == null) continue;
            for (var bus : parents) {
                var next = visibleParent(bus, key);
                if (next != null && deferred.add(next)) pending.add(next);
            }
        }
    }

    private static NetworkStorage visibleParent(Bridge bus, AEKey key) {
        return bus instanceof Filter filter && !filter.ae2ts$shows(key) ? null : bus.ae2ts$flowNetwork();
    }

    private TerminalFlowLinks() {}
}
