package org.ae2ts.ae2ts.port;

import appeng.api.stacks.*;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.DenseGridBlockEntity;

/** Only the manual filters are stored here. Stock is read from AE, never copied into a local inventory. */
public final class MEAssemblyEntity extends DenseGridBlockEntity {
    public static final int PAGES = 4, PAGE_SIZE = 16;
    public enum Mode { MANUAL, ALL, ITEMS, FLUIDS }
    private final AEKey[] filters = new AEKey[PAGES * PAGE_SIZE];
    private Mode mode = Mode.MANUAL;
    private long revision;
    private final java.util.BitSet held = new java.util.BitSet(PAGES * PAGE_SIZE);

    public AEItemKey collectibleItem(int slot) { return held.get(slot) ? null : configuredItem(slot); }
    int heldOnPage(int page) {
        if (mode != Mode.MANUAL) return 0;
        int mask = 0;
        for (int i = 0; i < PAGE_SIZE; i++) if (held.get(page * PAGE_SIZE + i)) mask |= 1 << i;
        return mask;
    }
    public void holdFilter(AEKey key) {
        for (int i = 0; i < filters.length; i++) if (key.equals(filters[i]) && !held.get(i)) {
            held.set(i);
            revision++;
            setChanged();
        }
    }

    public MEAssemblyEntity(BlockPos pos, BlockState state) {
        super(PortRegistration.ASSEMBLY.get(), pos, state, 1);
    }

    /** Auto-list pages never give machines permission to withdraw resources. */
    public AEItemKey configuredItem(int slot) {
        return mode == Mode.MANUAL && filters[slot] instanceof AEItemKey item ? item : null;
    }

    public Mode mode() { return mode; }
    public long revision() { return revision; }
    void nextMode() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        revision++;
        setChanged();
    }
    void configure(int slot, AEKey key) {
        if (mode != Mode.MANUAL || slot < 0 || slot >= filters.length || !held.get(slot) && Objects.equals(filters[slot], key)) return;
        if (key != null) {
            for (int i = 0; i < filters.length; i++) if (key.equals(filters[i])) { filters[i] = null; held.clear(i); }
        }
        held.clear(slot);
        filters[slot] = key;
        revision++;
        setChanged();
    }

    // Called only for open menus. Automatic lists do not overwrite a player's manual pages.
    void readPage(int page, GenericStack[] display) {
        Arrays.fill(display, null);
        var grid = node().isActive() ? node().getGrid() : null;
        var counts = grid == null ? null : grid.getStorageService().getCachedInventory();
        int start = page * PAGE_SIZE;
        if (mode == Mode.MANUAL) {
            for (int i = 0; i < PAGE_SIZE; i++) {
                var key = filters[start + i];
                if (key != null) display[i] = new GenericStack(key, counts == null ? 0 : Math.max(0, counts.get(key)));
            }
        } else if (counts != null) {
            int index = 0;
            for (var entry : counts) {
                var key = entry.getKey();
                if (entry.getLongValue() <= 0 || mode == Mode.ITEMS && !(key instanceof AEItemKey)
                        || mode == Mode.FLUIDS && !(key instanceof AEFluidKey)) continue;
                if (index >= start) display[index - start] = new GenericStack(key, entry.getLongValue());
                if (++index == start + PAGE_SIZE) break;
            }
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Mode", mode.ordinal());
        var list = new ListTag();
        for (int i = 0; i < filters.length; i++) {
            if (filters[i] == null) continue;
            var row = new CompoundTag();
            row.putInt("Index", i);
            if (held.get(i)) row.putBoolean("Held", true);
            row.put("Key", filters[i].toTagGeneric(registries));
            list.add(row);
        }
        tag.put("Filters", list);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mode = Mode.values()[Math.clamp(tag.getInt("Mode"), 0, Mode.values().length - 1)];
        Arrays.fill(filters, null);
        held.clear();
        for (var row : tag.getList("Filters", Tag.TAG_COMPOUND)) {
            var data = (CompoundTag) row;
            int i = data.getInt("Index");
            if (i < 0 || i >= filters.length) continue;
            filters[i] = AEKey.fromTagGeneric(registries, data.getCompound("Key"));
            if (filters[i] != null && data.getBoolean("Held")) held.set(i);
        }
        revision++;
    }
}
