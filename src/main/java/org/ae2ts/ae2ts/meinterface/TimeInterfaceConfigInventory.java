package org.ae2ts.ae2ts.meinterface;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.stacks.GenericStack;
import appeng.util.ConfigInventory;

final class TimeInterfaceConfigInventory extends ConfigInventory {
    private final TimeTechInterfaceLogic logic;
    TimeInterfaceConfigInventory(TimeTechInterfaceLogic logic, int slots, Runnable changed) {
        super(AEKeyTypes.getAll(), null, Mode.CONFIG_STACKS, slots, changed, true);
        this.logic = logic;
    }
    @Override public long getCapacity(AEKeyType type) { return (long) logic.units() * type.getAmountPerUnit(); }
    @Override public long getMaxAmount(AEKey key) { return logic.limit(key); }
    @Override public long insert(int slot, AEKey key, long amount, appeng.api.config.Actionable mode) {
        return super.insert(slot, key, Math.min(Math.max(0, amount), getMaxAmount(key)), mode);
    }
    @Override public void setStack(int slot, GenericStack stack) {
        // Any explicit filter/amount edit returns this slot to finite mode.
        logic.setUnlimited(slot, false);
        // AE display icons carry amount=0. Setting one is a filter edit, not a clear operation.
        if (stack != null && stack.what() == org.ae2ts.ae2ts.substance.TimeKey.INSTANCE && stack.amount() == 0)
            stack = new GenericStack(stack.what(), 1000);
        super.setStack(slot, stack);
    }
    @Override public void clear() {
        for (int i = 0; i < size(); i++) logic.setUnlimited(i, false);
        super.clear();
    }
}
