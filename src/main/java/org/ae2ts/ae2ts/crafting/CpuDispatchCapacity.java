package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingCPU;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;

public final class CpuDispatchCapacity {
    public static boolean isAe2tsCpu(ICraftingCPU cpu){
        return cpu instanceof TimeArrayCpuBridge bridge&&bridge.ae2ts$arrayHost()!=null
                ||cpu instanceof org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCpu unit&&unit.ae2ts$hasSpacetimeUnit()
                ||cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge brain&&brain.ae2ts$getHost()!=null;
    }
    public static long batchCopies(ICraftingCPU cpu) {
        if(cpu instanceof TimeArrayCpuBridge bridge && bridge.ae2ts$arrayHost()!=null)
            return Math.max(1,bridge.ae2ts$arrayHost().parallelism());
        return Math.max(1L,(long)cpu.getCoProcessors()+1);
    }
    private CpuDispatchCapacity() {}
}
