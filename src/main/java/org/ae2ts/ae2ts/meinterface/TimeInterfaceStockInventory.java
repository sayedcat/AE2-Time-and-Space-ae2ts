package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.api.storage.AEKeySlotFilter;
import appeng.api.storage.StorageHelper;
import appeng.util.ConfigInventory;
import org.ae2ts.ae2ts.substance.TimeKeyType;

/** Only the inherited stacks array owns materials. Virtual slots never save network contents. */
final class TimeInterfaceStockInventory extends ConfigInventory {
    private final TimeTechInterfaceLogic logic;
    private boolean accessingNetwork;
    private boolean hideProjection;

    TimeInterfaceStockInventory(TimeTechInterfaceLogic logic, int slots, Runnable changed, AEKeySlotFilter filter) {
        super(AEKeyTypes.getAll(), filter, Mode.STORAGE, slots, changed, true);
        this.logic = logic;
    }
    @Override public boolean isSupportedType(AEKeyType type) {
        return type == TimeKeyType.INSTANCE || super.isSupportedType(type);
    }
    @Override public long getCapacity(AEKeyType type) { return (long) logic.units() * type.getAmountPerUnit(); }
    @Override public long getMaxAmount(AEKey key) { return logic.limit(key); }
    @Override public appeng.util.ConfigMenuInventory createMenuWrapper() {
        return new appeng.util.ConfigMenuInventory(this) {
            @Override public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
                var key = getKey(slot);
                if (!(key instanceof AEItemKey item)) return net.minecraft.world.item.ItemStack.EMPTY;
                return item.toStack((int) extract(slot, key, Math.max(0, amount), Actionable.ofSimulate(simulate)));
            }
            @Override public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {
                if (stack.isEmpty()) return stack;
                long accepted = insert(slot, AEItemKey.of(stack), stack.getCount(), Actionable.ofSimulate(simulate));
                var remaining = stack.copy(); remaining.shrink((int) accepted); return remaining;
            }
        };
    }
    private boolean virtual(int slot) { return !hideProjection && logic.isUnlimited(slot); }

    private long networkAmount(AEKey key, long amount, Actionable mode) {
        if (key == null || amount <= 0 || accessingNetwork || !logic.online() || logic.grid() == null) return 0;
        accessingNetwork = true;
        try {
            return StorageHelper.poweredExtraction(logic.grid().getEnergyService(),
                    logic.grid().getStorageService().getInventory(), key, amount, logic.source(), mode);
        } finally { accessingNetwork = false; }
    }

    @Override public GenericStack getStack(int slot) {
        if (!virtual(slot)) return super.getStack(slot);
        if (accessingNetwork) return null; // A storage bus must not recursively expose this network to itself.
        var key = logic.getConfig().getKey(slot);
        if (key == null) return super.getStack(slot);
        var local = stacks[slot];
        long stored = key.matches(local) ? local.amount() : 0;
        long available = networkAmount(key, Long.MAX_VALUE - stored, Actionable.SIMULATE);
        return available + stored > 0 ? new GenericStack(key, available + stored) : null;
    }
    @Override public AEKey getKey(int slot) {
        if (!virtual(slot)) return super.getKey(slot);
        var stack = getStack(slot);
        return stack == null ? null : stack.what();
    }
    @Override public long getAmount(int slot) {
        if (!virtual(slot)) return super.getAmount(slot);
        var stack = getStack(slot);
        return stack == null ? 0 : stack.amount();
    }
    @Override public void setStack(int slot, GenericStack stack) {
        // Direct menu updates are local snapshots on the client; server ownership stays in stacks.
        if (logic.clientSide()) { stacks[slot] = stack; return; }
        if (stack != null && stack.what().getType() == TimeKeyType.INSTANCE) {
            long amount = Math.min(stack.amount(), getMaxAmount(stack.what()));
            var next = amount > 0 ? new GenericStack(stack.what(), amount) : null;
            if (!java.util.Objects.equals(stacks[slot], next)) { stacks[slot] = next; onChange(); }
        } else super.setStack(slot, stack);
    }
    @Override public long insert(int slot, AEKey key, long amount, Actionable mode) {
        if (amount <= 0 || !isAllowedIn(slot, key)) return 0;
        // Keep finite local storage in unlimited mode too; never turn direct writes into network projections.
        var local = stacks[slot];
        if (local != null && !key.equals(local.what())) return 0;
        long current = local == null ? 0 : local.amount();
        long accepted = Math.min(amount, Math.max(0, getMaxAmount(key) - current));
        if (accepted > 0 && mode == Actionable.MODULATE) setStack(slot, new GenericStack(key, current + accepted));
        return accepted;
    }
    @Override public long extract(int slot, AEKey key, long amount, Actionable mode) {
        if (amount <= 0 || accessingNetwork) return 0;
        var local = stacks[slot];
        long owned = key.matches(local) ? Math.min(amount, local.amount()) : 0;
        long remote = virtual(slot) && key.equals(logic.getConfig().getKey(slot))
                ? networkAmount(key, amount - owned, mode) : 0;
        if (owned > 0 && mode == Actionable.MODULATE) {
            // Preserve old over-capacity saves while extracting, without clamping away their remainder.
            stacks[slot] = local.amount() == owned ? null : new GenericStack(key, local.amount() - owned);
            onChange();
        }
        return owned + remote;
    }
    @Override public void getAvailableStacks(KeyCounter out) {
        // Local materials are owned once. Each configured unlimited key projects
        // the extractable network balance once, even if several slots use it.
        super.getAvailableStacks(out);
        if (hideProjection || accessingNetwork) return;
        var reported = new java.util.HashSet<AEKey>();
        for (int slot = 0; slot < size(); slot++) {
            if (!virtual(slot)) continue;
            var key = logic.getConfig().getKey(slot);
            if (key == null || !reported.add(key)) continue;
            // AE's network storage rejects nested list/extract operations. When
            // mounted back onto the source grid, only the real local stock is
            // therefore listed; external consumers see the network projection.
            long available = networkAmount(key, Long.MAX_VALUE, Actionable.SIMULATE);
            if (available > 0) out.add(key, Math.min(available, Long.MAX_VALUE - out.get(key)));
        }
    }
    long restoreTransferRemainder(int slot, AEKey key, long amount) {
        // A destination may accept less than simulated after a large unlimited
        // extraction. Keep every rejected unit as real owned stock, including
        // temporary overflow; never clamp it to the finite stocking capacity.
        var local = stacks[slot];
        if (local != null && !key.equals(local.what())) return 0;
        long current = local == null ? 0 : local.amount();
        long restored = Math.min(amount, Long.MAX_VALUE - current);
        if (restored > 0) {
            stacks[slot] = new GenericStack(key, current + restored);
            onChange();
        }
        return restored;
    }
    void withoutProjection(Runnable action) {
        hideProjection = true;
        try { action.run(); } finally { hideProjection = false; }
    }
    long ownedItemCount() {
        long count = 0;
        for (var stack : stacks) if (stack != null && stack.what() instanceof AEItemKey) count += stack.amount();
        return count;
    }
    boolean ownsNonItems() {
        for (var stack : stacks) if (stack != null && !(stack.what() instanceof AEItemKey)) return true;
        return false;
    }
}
