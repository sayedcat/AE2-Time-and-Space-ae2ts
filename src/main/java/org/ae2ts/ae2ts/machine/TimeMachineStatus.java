package org.ae2ts.ae2ts.machine;

import appeng.api.networking.IManagedGridNode;

public interface TimeMachineStatus {
    IManagedGridNode mainNode();
    MachineEnergyBuffer energyBuffer();

    default String deviceStatus() {
        var node = mainNode().getNode();
        if (node == null || !node.isPowered()) return "offline";
        if (!node.meetsChannelRequirements()) return "missing_channel";
        return node.isOnline() ? "online" : "offline";
    }
}
