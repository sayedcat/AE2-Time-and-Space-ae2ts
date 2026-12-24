package org.ae2ts.ae2ts.mixin;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.me.service.CraftingService;
import org.ae2ts.ae2ts.block.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CraftingService.class,remap=false)
public abstract class TimeArrayCraftingServiceMixin {
    @Shadow @Final private IGrid grid;
    @Shadow @Final private java.util.Set<appeng.me.cluster.implementations.CraftingCPUCluster> craftingCPUClusters;
    // Completion callbacks can refresh array children while AE is ticking them.
    // Iterate a stable membership snapshot. New children start on the next tick.
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="onServerEndTick",
            at=@At(value="INVOKE",target="Ljava/util/Set;iterator()Ljava/util/Iterator;"))
    private <T> java.util.Iterator<T> stableCpuIteration(java.util.Set<T> set,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.Iterator<T>> original){
        return set==craftingCPUClusters?new java.util.ArrayList<>(set).iterator():original.call(set);
    }
    @Inject(method="beginCraftingCalculation",at=@At("HEAD"),cancellable=true)
    private void timePlan(net.minecraft.world.level.Level level,
            appeng.api.networking.crafting.ICraftingSimulationRequester requester,appeng.api.stacks.AEKey key,
            long amount,appeng.api.networking.crafting.CalculationStrategy strategy,
            CallbackInfoReturnable<java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan>> cir) {
        if(org.ae2ts.ae2ts.crafting.amount.TimePlanning.bypass()||level==null||requester==null||amount<=0
                ||level.getServer()==null||!level.getServer().isSameThread()||!org.ae2ts.ae2ts.crafting.amount.TimePlanning.available(grid))return;
        cir.setReturnValue(org.ae2ts.ae2ts.crafting.amount.TimePlanning.submit(grid,requester.getActionSource(),level,key,amount,strategy,
                ()->((CraftingService)(Object)this).beginCraftingCalculation(level,requester,key,amount,strategy)));
    }
    @Inject(method={"getCpus","submitJob"},at=@At("HEAD"))
    private void select(CallbackInfoReturnable<?> cir){TimeArrayCraftingCpu.collect(grid);}
    // Intercept before the native-plan unwrap and addon HEAD hooks: the delegate is
    // display/admission metadata, not an executable replacement for a cycle witness.
    @Inject(method="submitJob",at=@At("HEAD"),cancellable=true,order=800)
    private void orderedTimePlan(appeng.api.networking.crafting.ICraftingPlan plan,
            appeng.api.networking.crafting.ICraftingRequester requester,appeng.api.networking.crafting.ICraftingCPU target,
            boolean prioritizePower,appeng.api.networking.security.IActionSource source,
            CallbackInfoReturnable<appeng.api.networking.crafting.ICraftingSubmitResult> cir){
        if(plan instanceof org.ae2ts.ae2ts.crafting.amount.TimePlan time&&time.ordered()){
            TimeArrayCraftingCpu.collect(grid);
            cir.setReturnValue(org.ae2ts.ae2ts.crafting.amount.TimePlan.submitOrdered(grid,time,requester,target,prioritizePower,source));
        }
    }
    // TimePlan is a UI marker around an exact, native CraftingPlan. Thunderbolt
    // rejects non-native plans in an early HEAD hook with CPU_OFFLINE. Unwrap
    // only our marker before regular HEAD injectors, then retain the complete
    // AE/addon CPU selection and submission pipeline.
    @ModifyVariable(method="submitJob",at=@At("HEAD"),argsOnly=true,ordinal=0,order=900)
    private appeng.api.networking.crafting.ICraftingPlan nativeTimePlan(
            appeng.api.networking.crafting.ICraftingPlan plan) {
        return plan instanceof org.ae2ts.ae2ts.crafting.amount.TimePlan time && !time.ordered() ? time.delegate() : plan;
    }
    @Inject(method={"onServerEndTick","updateCPUClusters"},at=@At("TAIL"))
    private void restore(CallbackInfo ci){TimeArrayCraftingCpu.collect(grid);}
    @Inject(method="onServerEndTick",at=@At("HEAD"))
    private void tick(CallbackInfo ci){TimeArrayCraftingCpu.collect(grid);}
    @Inject(method="removeNode",at=@At("HEAD"))
    private void remove(IGridNode node,CallbackInfo ci){
        if(node.getOwner() instanceof AccessPortBlockEntity port)port.detachCraftingCpu();
    }
}
