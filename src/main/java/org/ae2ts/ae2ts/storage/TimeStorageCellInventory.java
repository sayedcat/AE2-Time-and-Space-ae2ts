package org.ae2ts.ae2ts.storage;

import java.math.BigInteger;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class TimeStorageCellInventory implements StorageCell {
    public static final String DATA_KEY = "Ae2tsTimeCell";
    private static final BigInteger THOUSAND = BigInteger.valueOf(1000);
    private static final BigInteger AE_LIMIT = BigInteger.valueOf(Long.MAX_VALUE);
    private final ItemStack stack;
    private final ISaveProvider host;
    private final BigInteger capacity;
    private final boolean creative;
    private CustomData cachedData;
    private BigInteger cachedAmount;

    public TimeStorageCellInventory(ItemStack stack, ISaveProvider host) {
        this.stack = stack;
        this.host = host;
        this.capacity = ((TimeStorageCellItem) stack.getItem()).capacityMilliBuckets();
        this.creative = ((TimeStorageCellItem) stack.getItem()).creative();
    }

    public static BigInteger readAmount(ItemStack stack, BigInteger capacity) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(DATA_KEY);
        long buckets = Math.max(0, tag.getLong("Buckets"));
        int remainder = Math.max(0, Math.min(999, tag.getInt("MilliBucketRemainder")));
        return BigInteger.valueOf(buckets).multiply(THOUSAND).add(BigInteger.valueOf(remainder)).min(capacity);
    }

    public BigInteger amountMilliBuckets() {
        if(creative)return capacity;
        // Components are immutable; unchanged stack reads avoid copying NBT.
        // Identity checks also keep independently created handles coherent.
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (cachedAmount == null || cachedData != data) {
            cachedAmount = readAmount(stack, capacity);
            cachedData = data;
        }
        return cachedAmount;
    }
    public BigInteger capacityMilliBuckets() { return capacity; }
    public boolean creative() { return creative; }

    private void writeAmount(BigInteger value) {
        var parts = value.divideAndRemainder(THOUSAND);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            if (value.signum() == 0) {
                root.remove(DATA_KEY);
            } else {
                var tag = new CompoundTag();
                tag.putLong("Buckets", parts[0].longValueExact());
                tag.putInt("MilliBucketRemainder", parts[1].intValueExact());
                root.put(DATA_KEY, tag);
            }
        });
        cachedData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        cachedAmount = value;
        if (host != null) host.saveChanges();
    }

    @Override public long insert(AEKey key, long requested, Actionable action, IActionSource source) {
        if (key != TimeKey.INSTANCE || requested <= 0) return 0;
        // Infinite cells also accept returned time as a void sink, without writes.
        if (creative) return requested;
        var current = amountMilliBuckets();
        long accepted = capacity.subtract(current).min(BigInteger.valueOf(requested)).longValueExact();
        if (accepted > 0 && action == Actionable.MODULATE) writeAmount(current.add(BigInteger.valueOf(accepted)));
        return accepted;
    }

    @Override public long extract(AEKey key, long requested, Actionable action, IActionSource source) {
        if (key != TimeKey.INSTANCE || requested <= 0) return 0;
        if(creative)return requested;
        var current = amountMilliBuckets();
        long extracted = current.min(BigInteger.valueOf(requested)).longValueExact();
        if (extracted > 0 && action == Actionable.MODULATE) writeAmount(current.subtract(BigInteger.valueOf(extracted)));
        return extracted;
    }

    @Override public void getAvailableStacks(KeyCounter out) {
        long present = out.get(TimeKey.INSTANCE);
        long available = amountMilliBuckets().min(AE_LIMIT).longValueExact();
        if (available > 0 && present >= 0 && present < Long.MAX_VALUE)
            out.add(TimeKey.INSTANCE, Math.min(available, Long.MAX_VALUE - present));
    }

    @Override public boolean isPreferredStorageFor(AEKey key, IActionSource source) {
        return key == TimeKey.INSTANCE && amountMilliBuckets().signum() > 0;
    }
    @Override public CellState getStatus() {
        var amount = amountMilliBuckets();
        return amount.signum() == 0 ? CellState.EMPTY : amount.equals(capacity) ? CellState.FULL : CellState.TYPES_FULL;
    }
    @Override public boolean canFitInsideCell() { return amountMilliBuckets().signum() == 0; }
    @Override public double getIdleDrain() { return 0; }
    @Override public Component getDescription() { return stack.getHoverName(); }
    // All changes are already persisted to the ItemStack, including with a host.
    @Override public void persist() { }
}
