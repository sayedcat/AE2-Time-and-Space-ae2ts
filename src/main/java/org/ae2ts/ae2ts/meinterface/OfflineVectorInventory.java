package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.helpers.externalstorage.GenericStackInv;

/** Private vector-only view of real returns; never registered as a capability or network storage. */
final class OfflineVectorInventory extends GenericStackInv {
    private final TimeTechInterfaceBlockEntity host;
    OfflineVectorInventory(TimeTechInterfaceBlockEntity host) {
        super(AEKeyTypes.getAll(), null, Mode.STORAGE, TimeInterfaceReturnInventory.SLOTS);
        this.host = host;
    }
    @Override public boolean canExtract() { return !host.getMainNode().isActive() && !host.isRemoved() && !host.getReturnInventory().isReturning(); }
    @Override public long getMaxAmount(AEKey key) { return Integer.MAX_VALUE; }
    @Override public GenericStack getStack(int slot) {
        if (!canExtract()) return null;
        return host.getReturnInventory().getStack(slot);
    }
    @Override public AEKey getKey(int slot) { var stack = getStack(slot); return stack == null ? null : stack.what(); }
    @Override public long getAmount(int slot) { var stack = getStack(slot); return stack == null ? 0 : stack.amount(); }
    @Override public long extract(int slot, AEKey key, long amount, Actionable mode) {
        var stack = getStack(slot);
        return stack != null && stack.what().equals(key)
                ? host.getReturnInventory().extractForVector(key, Math.min(Math.max(0, amount), stack.amount()), mode) : 0;
    }
    @Override public long insert(int slot, AEKey key, long amount, Actionable mode) {
        // Roll back a real destination's rejected remainder into the owned return buffer.
        return host.getReturnInventory().insert(key, Math.max(0, amount), mode, appeng.api.networking.security.IActionSource.empty());
    }
}
