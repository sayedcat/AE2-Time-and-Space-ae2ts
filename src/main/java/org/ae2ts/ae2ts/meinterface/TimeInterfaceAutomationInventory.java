package org.ae2ts.ae2ts.meinterface;

import appeng.api.behaviors.GenericInternalInventory;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;

final class TimeInterfaceAutomationInventory implements GenericInternalInventory {
    private final GenericInternalInventory stock;
    private final TimeInterfaceReturnInventory returns;

    TimeInterfaceAutomationInventory(GenericInternalInventory stock, TimeInterfaceReturnInventory returns) {
        this.stock = stock;
        this.returns = returns;
    }

    private GenericInternalInventory inventory(int slot) { return slot < stock.size() ? stock : returns; }
    private int index(int slot) { return slot < stock.size() ? slot : slot - stock.size(); }
    @Override public int size() { return stock.size() + returns.size(); }
    @Override public GenericStack getStack(int slot) { return inventory(slot).getStack(index(slot)); }
    @Override public AEKey getKey(int slot) { return inventory(slot).getKey(index(slot)); }
    @Override public long getAmount(int slot) { return inventory(slot).getAmount(index(slot)); }
    @Override public long getMaxAmount(AEKey key) { return Math.max(stock.getMaxAmount(key), returns.getMaxAmount(key)); }
    @Override public long getCapacity(AEKeyType type) { return Math.max(stock.getCapacity(type), returns.getCapacity(type)); }
    @Override public boolean canInsert() { return !returns.isReturning(); }
    @Override public boolean canExtract() { return stock.canExtract(); }
    @Override public boolean isSupportedType(AEKeyType type) { return stock.isSupportedType(type) || returns.isSupportedType(type); }
    @Override public boolean isAllowedIn(int slot, AEKey what) { return inventory(slot).isAllowedIn(index(slot), what); }
    @Override public void setStack(int slot, GenericStack stack) { inventory(slot).setStack(index(slot), stack); }
    @Override public long insert(int slot, AEKey what, long amount, Actionable mode) {
        // A storage bus may call back into this very interface while it returns materials.
        return canInsert() ? inventory(slot).insert(index(slot), what, amount, mode) : 0;
    }
    @Override public long extract(int slot, AEKey what, long amount, Actionable mode) {
        return inventory(slot).extract(index(slot), what, amount, mode);
    }
    @Override public void beginBatch() { stock.beginBatch(); returns.beginBatch(); }
    @Override public void endBatch() { stock.endBatch(); returns.endBatch(); }
    @Override public void endBatchSuppressed() { stock.endBatchSuppressed(); returns.endBatchSuppressed(); }
    @Override public void onChange() { stock.onChange(); returns.onChange(); }
}
