package org.ae2ts.ae2ts.crafting;

import appeng.api.networking.crafting.ICraftingCPU;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;

public final class CpuDispatchCapacity {
    public static long batchCopies(ICraftingCPU cpu) {
        if(cpu instanceof TimeArrayCpuBridge bridge && bridge.ae2ts$arrayHost()!=null)
            return Math.max(1,bridge.ae2ts$arrayHost().parallelism());
        return Math.max(1L,(long)cpu.getCoProcessors()+1);
    }
    private CpuDispatchCapacity() {}
}
