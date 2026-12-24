package org.ae2ts.ae2ts.machine;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.networking.IManagedGridNode;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class MachineEnergyBuffer implements IEnergyStorage {
    private final int capacity;
    private final Runnable changed;
    private double stored;

    public MachineEnergyBuffer(int capacity, Runnable changed) {
        this.capacity = capacity;
        this.changed = changed;
    }

    public void charge(IManagedGridNode node) {
        var grid = node.getGrid();
        if (grid == null || capacity - stored < 0.000001) return;
        double received = MachineNetworkEnergy.extractFE(grid,new appeng.me.helpers.MachineSource(node::getNode),capacity-stored);
        if (received > 0) {
            stored = Math.min(capacity, stored + received);
            changed.run();
        }
    }

    public boolean consume(double amount) {
        if (!Double.isFinite(amount) || amount < 0 || stored + 0.000001 < amount) return false;
        stored = Math.max(0, stored - amount);
        changed.run();
        return true;
    }

    public double storedFE() { return stored; }
    public void save(CompoundTag tag) { tag.putDouble("StoredEnergyFE", stored); }
    public void load(CompoundTag tag) {
        double value = tag.getDouble("StoredEnergyFE");
        stored = Double.isFinite(value) ? Math.clamp(value, 0, capacity) : 0;
    }
    @Override public int getEnergyStored() { return (int) Math.floor(stored + 0.000001); }
    @Override public int getMaxEnergyStored() { return capacity; }
    @Override public int receiveEnergy(int amount, boolean simulate) { return 0; }
    @Override public int extractEnergy(int amount, boolean simulate) { return 0; }
    @Override public boolean canExtract() { return false; }
    @Override public boolean canReceive() { return false; }
}
