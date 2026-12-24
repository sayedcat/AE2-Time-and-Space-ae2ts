package org.ae2ts.ae2ts.meinterface;

import appeng.helpers.InterfaceLogicHost;

public interface TimeTechInterfaceHost extends InterfaceLogicHost {
    appeng.api.networking.IManagedGridNode getMainNode();
    TimeTechInterfaceLogic timeLogic();
    TimeInterfaceReturnInventory getReturnInventory();
    org.ae2ts.ae2ts.vector.VectorKeyTransfer keyTransfers();
    boolean packReturnsInItem();
    default boolean supportsInfinityMode() { return timeLogic().units() == 8192; }
    default boolean infinityMode() { return false; }
    default void setInfinityMode(boolean enabled) {}
    default java.util.UUID timeIdentity() { return ((TimeTechInterfaceBlockEntity)this).vectorConnections().identity(); }
    default java.util.Set<net.minecraft.core.BlockPos> timeTargets() {
        var targets = new java.util.HashSet<net.minecraft.core.BlockPos>();
        for (var port : ((TimeTechInterfaceBlockEntity)this).vectorConnections().ports())
            if (port.connected()) targets.add(port.target());
        return targets;
    }
    default boolean transfersTime(net.minecraft.core.BlockPos target, boolean output) {
        return ((TimeTechInterfaceBlockEntity)this).vectorConnections().transfersTime(target, output);
    }
    default int timeAccelerationTier(net.minecraft.core.BlockPos target) {
        return ((TimeTechInterfaceBlockEntity)this).vectorConnections().accelerationTier(target);
    }
}
