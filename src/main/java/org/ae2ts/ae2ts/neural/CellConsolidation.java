package org.ae2ts.ae2ts.neural;

import appeng.api.config.Actionable;
import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.me.cells.BasicCellInventory;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Flow;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Outcome;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Progress;

import java.util.*;

/** A server-menu job. A pair is always settled in one call, never leaving resources in transit between ticks. */
final class CellConsolidation {
    private record Disk(StorageGraphScan.Source source, BasicCellInventory cell, long bytes) {
        boolean mounted(IGrid grid, Map<IGridNode, Set<MEStorage>> mounts) {
            var node = source.node();
            return StorageGraphScan.present(source.host()) && node.isActive() && node.getGrid() == grid
                    && mounts.getOrDefault(node, Set.of()).contains(source.inventory())
                    && node.getOwner() instanceof IChestOrDrive drive && source.slot() < drive.getCellCount()
                    && drive.getCellInventory(source.slot()) == source.inventory()
                    && drive.getOriginalCellInventory(source.slot()) == cell;
        }
    }

    private final StorageGraph graph;
    private final Map<Integer, StorageGraphScan.Source> sources;
    private final Map<Integer, Disk> disks = new HashMap<>();
    private final Comparator<StorageGraph.Link> order;
    private final Map<Integer, NavigableSet<StorageGraph.Link>> groups = new LinkedHashMap<>();
    private Iterator<NavigableSet<StorageGraph.Link>> pending;
    private NavigableSet<StorageGraph.Link> group;
    private final List<Flow> samples = new ArrayList<>();
    private int cursor, transfers;
    private boolean limited, stale;

    CellConsolidation(StorageGraph graph, Map<Integer, StorageGraphScan.Source> sources, boolean smallFirst) {
        this.graph = graph;
        this.sources = sources;
        var bySize = Comparator.comparingLong((StorageGraph.Link e) -> disks.get(e.storage()).bytes);
        order = (smallFirst ? bySize : bySize.reversed())
                .thenComparing(Comparator.comparingLong(StorageGraph.Link::amount).reversed())
                .thenComparingInt(StorageGraph.Link::storage);
    }

    private void index(StorageGraph.Link edge) {
        var source = sources.get(edge.storage());
        if (source == null) return; // Buses and external inventories never enter the job.
        if (!disks.containsKey(edge.storage())) {
            if (!StorageGraphScan.present(source.host()) || !(source.node().getOwner() instanceof IChestOrDrive drive)
                    || source.slot() >= drive.getCellCount() || drive.getCellInventory(source.slot()) != source.inventory()) {
                stale = true;
                return;
            }
            // Creative, virtual and unbounded inventories have no finite AE byte budget.
            if (!(drive.getOriginalCellInventory(source.slot()) instanceof BasicCellInventory cell)
                    || cell.getTotalBytes() <= 0) return;
            disks.put(edge.storage(), new Disk(source, cell, cell.getTotalBytes()));
        }
        // A resource node represents a complete AEKey, including data components.
        groups.computeIfAbsent(edge.resource(), ignored -> new TreeSet<>(order)).add(edge);
    }

    boolean step(IGrid grid, IActionSource actor) {
        long deadline = System.nanoTime() + 2_000_000;
        int budget = 512;
        while (cursor < graph.links().size()) {
            index(graph.links().get(cursor++));
            if (--budget == 0 || System.nanoTime() >= deadline) return false;
        }
        if (pending == null) pending = groups.values().iterator();
        Map<IGridNode, Set<MEStorage>> mounts = null;
        int attempts = 64;
        do {
            if (group == null || group.size() < 2) {
                if (!pending.hasNext()) return true;
                group = pending.next();
                if (group.size() < 2) continue;
            }
            if (mounts == null) mounts = StorageGraphScan.mounted(grid);
            moveOne(grid, mounts, actor);
            attempts--;
        } while (--budget > 0 && attempts > 0 && System.nanoTime() < deadline);
        return false;
    }

    private void moveOne(IGrid grid, Map<IGridNode, Set<MEStorage>> mounts, IActionSource actor) {
        var from = group.last();
        var to = group.first();
        var donor = disks.get(from.storage());
        var target = disks.get(to.storage());
        if (!donor.mounted(grid, mounts)) { stale = true; group.pollLast(); return; }
        if (!target.mounted(grid, mounts) || donor.cell == target.cell) { stale = true; group.pollFirst(); return; }

        AEKey key = graph.nodes().get(from.resource()).icon();
        var src = donor.source.inventory();
        var dst = target.source.inventory();
        long available = src.extract(key, from.amount(), Actionable.SIMULATE, actor);
        if (available <= 0) { group.pollLast(); return; }
        long before = target.cell.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, actor);
        if (before <= 0) { stale = true; group.pollFirst(); return; } // The key left this cell since the scan.
        long space = Math.min(target.cell.getRemainingItemCount(), Long.MAX_VALUE - before);
        long capacity = dst.insert(key, Math.min(available, space), Actionable.SIMULATE, actor);
        if (capacity <= 0) { limited = true; group.pollFirst(); return; }

        // A void upgrade can report acceptance even at zero free space. Debit only the observed increase.
        // Use the mounted handlers for writes so drive activity, filters and persistence remain native.
        dst.insert(key, capacity, Actionable.MODULATE, actor);
        long added = target.cell.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, actor) - before;
        if (added <= 0) { limited = true; group.pollFirst(); return; }
        long taken = src.extract(key, added, Actionable.MODULATE, actor);
        if (taken < added) {
            // A basic cell can always undo its own addition, even if its input filter changed.
            target.cell.extract(key, added - taken, Actionable.MODULATE, actor);
            stale = true;
        }
        if (taken > 0) {
            transfers++;
            if (samples.size() < Progress.MAX_FLOWS) {
                samples.add(new Flow(from.storage(), from.resource(), to.storage(), taken));
            }
        }
        if (taken >= available || taken < added) group.pollLast();
        else { limited = true; group.pollFirst(); }
    }

    Progress report(int menu, int revision, boolean done) {
        var outcome = !done ? Outcome.RUNNING : stale ? Outcome.STALE : limited ? Outcome.LIMITED
                : transfers == 0 ? Outcome.NO_MATCH : Outcome.DONE;
        var report = new Progress(menu, revision, outcome, transfers, List.copyOf(samples));
        samples.clear();
        return report;
    }
}
