package org.ae2ts.ae2ts.mixin;

import java.util.Set;
import appeng.me.service.CraftingService;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = CraftingService.class, remap = false)
public interface CraftingServiceAccessor {
    @Accessor("craftingCPUClusters") Set<CraftingCPUCluster> ae2ts$getCpus();
    @Accessor("craftingProviders") appeng.me.service.helpers.NetworkCraftingProviders ae2ts$getProviders();
}
