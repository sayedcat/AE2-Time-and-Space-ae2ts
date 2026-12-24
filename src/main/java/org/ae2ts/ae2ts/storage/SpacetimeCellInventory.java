package org.ae2ts.ae2ts.storage;

import java.util.Set;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Like a creative cell, the advertised stock is virtual and never decreases. */
public final class SpacetimeCellInventory implements StorageCell {
    public static final long SUPPLY = Long.MAX_VALUE;
    private final ItemStack cell;
    private final Set<AEKey> configured;

    public SpacetimeCellInventory(ItemStack cell) {
        this.cell = cell;
        configured = Set.copyOf(((SpacetimeCellItem) cell.getItem()).getConfigInventory(cell).keySet());
    }

    private boolean supplies(AEKey key) { return key instanceof AEItemKey && configured.contains(key); }

    @Override public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
        return amount > 0 && supplies(key) ? amount : 0;
    }

    @Override public long extract(AEKey key, long amount, Actionable mode, IActionSource source) {
        return amount > 0 && supplies(key) ? amount : 0;
    }

    @Override public void getAvailableStacks(KeyCounter out) {
        // This virtual stock dominates any finite contribution, including a prior overflow.
        for (var key : configured) if (supplies(key)) {
            out.set(key, SUPPLY);
        }
    }

    @Override public boolean isPreferredStorageFor(AEKey key, IActionSource source) { return supplies(key); }
    @Override public CellState getStatus() { return CellState.TYPES_FULL; }
    @Override public double getIdleDrain() { return 0; }
    @Override public boolean canFitInsideCell() { return configured.isEmpty(); }
    @Override public Component getDescription() { return cell.getHoverName(); }
    @Override public void persist() {}
}
