package org.ae2ts.ae2ts.port;

import appeng.api.stacks.*;
import appeng.util.ConfigInventory;
import java.util.Arrays;
import java.util.Objects;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.DenseGridBlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration;

/** Only the manual filters are stored here. Stock is read from AE, never copied into a local inventory. */
public final class MEAssemblyEntity extends DenseGridBlockEntity {
    public static final int PAGES = 4, PAGE_SIZE = 16;
    public enum Mode { MANUAL, ALL, ITEMS, FLUIDS }
    private final ConfigInventory filters = ConfigInventory.configStacks(PAGES * PAGE_SIZE)
            .allowOverstacking(true).build();
    private Mode mode = Mode.MANUAL;
    private long revision;
    private final java.util.BitSet held = new java.util.BitSet(PAGES * PAGE_SIZE);

    public AEKey configuredKey(int slot) { return mode == Mode.MANUAL ? filters.getKey(slot) : null; }
    public AEKey collectibleKey(int slot) { return held.get(slot) ? null : configuredKey(slot); }
    GenericStack sample(int slot) { return mode == Mode.MANUAL ? filters.getStack(slot) : null; }
    long maximum(AEKey key) { return filters.getMaxAmount(key); }
    public AEItemKey collectibleItem(int slot) { return held.get(slot) ? null : configuredItem(slot); }
    int heldOnPage(int page) {
        if (mode != Mode.MANUAL) return 0;
        int mask = 0;
        for (int i = 0; i < PAGE_SIZE; i++) if (held.get(page * PAGE_SIZE + i)) mask |= 1 << i;
        return mask;
    }
    public void holdFilter(AEKey key) {
        for (int i = 0; i < filters.size(); i++) if (key.equals(filters.getKey(i)) && !held.get(i)) {
            held.set(i);
            revision++;
            setChanged();
        }
    }

    public MEAssemblyEntity(BlockPos pos, BlockState state) {
        super(PortRegistration.ASSEMBLY.get(), pos, state, 1);
        for (var type : AEKeyTypes.getAll()) {
            filters.setCapacity(type, (long) TimeTechInterfaceRegistration.CATCHUP_UNITS * type.getAmountPerUnit());
        }
    }

    /** Auto-list pages never give machines permission to withdraw resources. */
    public AEItemKey configuredItem(int slot) {
        return mode == Mode.MANUAL && filters.getKey(slot) instanceof AEItemKey item ? item : null;
    }

    public Mode mode() { return mode; }
    public long revision() { return revision; }
    void nextMode() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        revision++;
        setChanged();
    }
    void configure(int slot, GenericStack sample) {
        if (mode != Mode.MANUAL || slot < 0 || slot >= filters.size()) return;
        if (sample != null && (!filters.isAllowedIn(slot, sample.what()) || sample.amount() <= 0)) return;
        if (!held.get(slot) && Objects.equals(filters.getStack(slot), sample)) return;
        filters.setStack(slot, sample);
        held.clear(slot);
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
                var key = filters.getKey(start + i);
                if (key != null) display[i] = new GenericStack(key, counts == null ? 0 : Math.max(0, counts.get(key)));
            }
        } else if (counts != null) {
            int index = 0;
            for (var entry : counts) {
                var key = entry.getKey();
                if (entry.getLongValue() <= 0 || mode == Mode.ITEMS && !(key instanceof AEItemKey)
                        || mode == Mode.FLUIDS && !TimePortEntity.isTankKey(key)) continue;
                if (index >= start) display[index - start] = new GenericStack(key, entry.getLongValue());
                if (++index == start + PAGE_SIZE) break;
            }
        }
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Mode", mode.ordinal());
        var list = new ListTag();
        for (int i = 0; i < filters.size(); i++) {
            if (filters.getKey(i) == null) continue;
            var row = new CompoundTag();
            row.putInt("Index", i);
            row.putLong("Amount", filters.getAmount(i));
            if (held.get(i)) row.putBoolean("Held", true);
            row.put("Key", filters.getKey(i).toTagGeneric(registries));
            list.add(row);
        }
        tag.put("Filters", list);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mode = Mode.values()[Math.clamp(tag.getInt("Mode"), 0, Mode.values().length - 1)];
        for (int i = 0; i < filters.size(); i++) filters.setStack(i, null);
        held.clear();
        for (var row : tag.getList("Filters", Tag.TAG_COMPOUND)) {
            var data = (CompoundTag) row;
            int i = data.getInt("Index");
            if (i < 0 || i >= filters.size()) continue;
            var key = AEKey.fromTagGeneric(registries, data.getCompound("Key"));
            if (key != null) filters.setStack(i, new GenericStack(key, Math.max(1, data.getLong("Amount"))));
            if (filters.getKey(i) != null && data.getBoolean("Held")) held.set(i);
        }
        revision++;
    }
}
