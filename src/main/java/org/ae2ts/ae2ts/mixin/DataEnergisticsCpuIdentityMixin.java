package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGridNode;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import org.ae2ts.ae2ts.BrainCpuBridge;
import org.ae2ts.ae2ts.block.TimeArrayCpuBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional hook into Data Energistics' merged helper, without loading its classes. */
@Mixin(value = appeng.me.service.CraftingService.class, remap = false, priority = 900)
public abstract class DataEnergisticsCpuIdentityMixin {
    @Inject(method = "dataEnergistics$nativeCpuStableIdentity", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void ae2ts$virtualCpuIdentity(CraftingCPUCluster cpu, IGridNode node,
            CallbackInfoReturnable<String> cir) {
        if ((Object) cpu instanceof TimeArrayCpuBridge bridge && bridge.ae2ts$arrayHost() != null) {
            cir.setReturnValue(bridge.ae2ts$arrayHost().stableIdentity());
        } else if ((Object) cpu instanceof BrainCpuBridge bridge && bridge.ae2ts$getHost() != null) {
            cir.setReturnValue(bridge.ae2ts$getHost().stableIdentity());
        }
    }
}
