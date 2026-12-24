package org.ae2ts.ae2ts.substance;

import appeng.api.config.Actionable;
import net.minecraft.nbt.CompoundTag;

/** Dedicated machine buffer in mB. Never exposed as IFluidHandler or an item inventory. */
public final class TimeStorage {
    private final long capacity;
    private final Runnable onChanged;
    private long amount;

    public TimeStorage(long capacity, Runnable onChanged) {
        if (capacity < 0) throw new IllegalArgumentException("Negative time capacity");
        this.capacity = capacity;
        this.onChanged = java.util.Objects.requireNonNull(onChanged);
    }
    public long amount() { return amount; }
    public long capacity() { return capacity; }
    public long insert(long requested, Actionable action) {
        if (requested <= 0) return 0;
        long accepted = Math.min(requested, capacity - amount);
        if (accepted > 0 && action == Actionable.MODULATE) {
            amount += accepted;
            onChanged.run();
        }
        return accepted;
    }
    public long extract(long requested, Actionable action) {
        if (requested <= 0) return 0;
        long extracted = Math.min(requested, amount);
        if (extracted > 0 && action == Actionable.MODULATE) {
            amount -= extracted;
            onChanged.run();
        }
        return extracted;
    }
    /** Call on the server thread, like ordinary block capability transactions. */
    public long transferTo(TimeStorage destination, long requested, Actionable action) {
        if (destination == this || requested <= 0) return 0;
        long moved = Math.min(Math.min(requested, amount), destination.capacity - destination.amount);
        if (moved > 0 && action == Actionable.MODULATE) {
            // Commit both balances before notifying either host.
            amount -= moved;
            destination.amount += moved;
            onChanged.run();
            destination.onChanged.run();
        }
        return moved;
    }
    public CompoundTag save() {
        var tag = new CompoundTag();
        tag.putLong("Amount", amount);
        return tag;
    }
    public void load(CompoundTag tag) { amount = Math.max(0, Math.min(capacity, tag.getLong("Amount"))); }
}
