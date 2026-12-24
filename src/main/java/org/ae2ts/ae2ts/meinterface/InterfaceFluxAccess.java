package org.ae2ts.ae2ts.meinterface;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.storage.MEStorage;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Live network FE access for catchup/surpass parts; never converts FE to time or AE power. */
public final class InterfaceFluxAccess implements IEnergyStorage {
    private final TimeTechInterfacePart part;
    private long lastTick = Long.MIN_VALUE;
    private boolean transferring;

    InterfaceFluxAccess(TimeTechInterfacePart part) { this.part = part; }

    public boolean supported() {
        return part.timeLogic().units() >= 4096 && InterfaceFluxSupport.key() != null;
    }

    private MEStorage network() {
        if (!supported() || part.getHost() == null || part.getLevel() == null
                || part.isClientSide() || part.getBlockEntity().isRemoved()
                || part.getHost().getPart(part.getSide()) != part || !part.getMainNode().isActive()) return null;
        var grid = part.timeLogic().grid();
        return grid == null ? null : grid.getStorageService().getInventory();
    }

    @Override public int receiveEnergy(int amount, boolean simulate) {
        var storage = network();
        return amount <= 0 || transferring || storage == null ? 0 : (int) storage.insert(
                InterfaceFluxSupport.key(), amount, Actionable.ofSimulate(simulate), part.timeLogic().source());
    }

    @Override public int extractEnergy(int amount, boolean simulate) {
        var storage = network();
        return amount <= 0 || transferring || storage == null ? 0 : (int) storage.extract(
                InterfaceFluxSupport.key(), amount, Actionable.ofSimulate(simulate), part.timeLogic().source());
    }

    @Override public int getEnergyStored() {
        var storage = network();
        return storage == null ? 0 : (int) storage.extract(InterfaceFluxSupport.key(), Integer.MAX_VALUE,
                Actionable.SIMULATE, part.timeLogic().source());
    }

    @Override public int getMaxEnergyStored() {
        var storage = network();
        if (storage == null) return 0;
        long room = storage.insert(InterfaceFluxSupport.key(), Integer.MAX_VALUE,
                Actionable.SIMULATE, part.timeLogic().source());
        return (int) Math.min(Integer.MAX_VALUE, room + getEnergyStored());
    }

    @Override public boolean canExtract() { return network() != null; }
    @Override public boolean canReceive() { return network() != null; }

    public void tick() {
        var storage = network();
        if (storage == null || transferring) return;
        long now = part.getLevel().getGameTime();
        if (lastTick == now) return;
        lastTick = now;
        var key = InterfaceFluxSupport.key();
        // Generation is independent of target, grounding, ordinary IO modes and stocking.
        if (Math.floorMod(now, 10) == 0 && TimeInfinityOreProduction.eligible(part))
            storage.insert(key, Long.MAX_VALUE, Actionable.MODULATE, part.timeLogic().source());

        var port = part.adjacentPort();
        var level = part.getLevel();
        if (!level.hasChunkAt(port.target())) return;
        var nodeHost = level.getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST, port.target());
        if (nodeHost != null) {
            var node = nodeHost.getGridNode(port.targetFace());
            if (node != null && node.getGrid() == part.timeLogic().grid()) return;
        }
        var receiver = level.getCapability(Capabilities.EnergyStorage.BLOCK, port.target(), port.targetFace());
        if (receiver == null || receiver == this || !receiver.canReceive()) return;
        int offer = (int) Math.min(Integer.MAX_VALUE, Math.max(0, InterfaceFluxSupport.outputLimit()));
        offer = Math.max(0, Math.min(offer, receiver.receiveEnergy(offer, true)));
        if (offer == 0) return;
        transferring = true;
        try {
            // Reserve persisted return space before withdrawing. A receiver that accepts less
            // than simulated cannot destroy energy, even if the network then refuses refunds.
            final int[] remaining = {offer};
            part.getReturnInventory().receive(key, offer, request -> {
                int extracted = (int) storage.extract(key, Math.min(request, remaining[0]),
                        Actionable.MODULATE, part.timeLogic().source());
                remaining[0] -= extracted;
                if (extracted == 0) return 0;
                int accepted = Math.max(0, Math.min(extracted, receiver.receiveEnergy(extracted, false)));
                return extracted - accepted;
            });
        } finally {
            transferring = false;
        }
    }
}
