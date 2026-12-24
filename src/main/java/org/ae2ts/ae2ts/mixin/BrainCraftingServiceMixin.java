package org.ae2ts.ae2ts.mixin;

import java.util.Set;
import appeng.api.networking.IGrid;
import appeng.me.service.CraftingService;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import org.ae2ts.ae2ts.BrainInterfaceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CraftingService.class, remap = false)
public abstract class BrainCraftingServiceMixin {
    @Shadow @Final private IGrid grid;
    @Shadow @Final private Set<CraftingCPUCluster> craftingCPUClusters;

    @Inject(method = {"getCpus", "submitJob"}, at = @At("HEAD"))
    private void reconnectBrainCpus(CallbackInfoReturnable<?> cir) {
        BrainInterfaceManager.restoreOnlineCpus();
    }

    @Inject(method = "updateCPUClusters", at = @At("TAIL"))
    private void restoreBrainCpus(CallbackInfo ci) {
        BrainInterfaceManager.collect(grid, craftingCPUClusters);
    }
}
