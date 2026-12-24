package org.ae2ts.ae2ts.mixin;

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.spacetime.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CraftingCPUCluster.class,remap=false)
public abstract class SpacetimeCpuClusterMixin implements SpacetimeCpu {
    @Shadow private long storage;
    @Shadow private int accelerator;
    @Unique private boolean ae2ts$spacetime;
    @Override public boolean ae2ts$hasSpacetimeUnit(){return ae2ts$spacetime;}
    @Inject(method="addBlockEntity",at=@At("HEAD"))
    private void detect(CraftingBlockEntity be,CallbackInfo ci){
        if(be.getBlockState().getBlock() instanceof SpacetimeCraftingBlock)ae2ts$spacetime=true;
    }
    @Inject(method="addBlockEntity",at=@At("RETURN"))
    private void saturate(CraftingBlockEntity be,CallbackInfo ci){
        // Multiple spacetime units and mixed storage/accelerators must never wrap negative.
        if(ae2ts$spacetime){storage=Long.MAX_VALUE;accelerator=Integer.MAX_VALUE;}
    }
    @Inject(method="getName",at=@At("RETURN"),cancellable=true)
    private void defaultName(CallbackInfoReturnable<Component> cir){
        if(ae2ts$spacetime&&cir.getReturnValue()==null)
            cir.setReturnValue(Component.translatable("block.ae2ts.spacetime_crafting_unit"));
    }
}
