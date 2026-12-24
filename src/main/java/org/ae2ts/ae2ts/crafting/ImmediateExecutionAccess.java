package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingCPU;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;

/** Instant execution is a capability of the selected array task, never its whole AE network. */
public final class ImmediateExecutionAccess {
    private ImmediateExecutionAccess() {}
    public static boolean allowed(ICraftingCPU cpu) { return allowed(cpu,false); }
    public static boolean allowed(ICraftingCPU cpu,boolean force) {
        return cpu instanceof TimeArrayCpuBridge bridge&&bridge.ae2ts$arrayHost()!=null
                &&bridge.ae2ts$arrayHost().immediateExecutionReady(force);
    }
}
