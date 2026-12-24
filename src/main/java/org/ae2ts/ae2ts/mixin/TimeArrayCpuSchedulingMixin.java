package org.ae2ts.ae2ts.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import org.ae2ts.ae2ts.block.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=CraftingCpuLogic.class,remap=false)
public abstract class TimeArrayCpuSchedulingMixin {
    private TimeArrayCraftingCpu host(){
        var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
        return ((TimeArrayCpuBridge)(Object)cpu).ae2ts$arrayHost();
    }
    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="executeCrafting")
    private int timed(int maximum,appeng.me.service.CraftingService service,appeng.api.networking.energy.IEnergyService energy,
            net.minecraft.world.level.Level level,com.llamalad7.mixinextras.injector.wrapoperation.Operation<Integer> original){
        var host=host();if(host==null)return original.call(maximum,service,energy,level);
        if(host.operationBudget()==0||!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(host))return 0;
        try(var scope=org.ae2ts.ae2ts.crafting.ArrayDispatchWork.enter(host)){return original.call(maximum,service,energy,level);}
    }
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="executeCrafting",at=@At(value="INVOKE",target="Ljava/util/Map;entrySet()Ljava/util/Set;"))
    private java.util.Set<java.util.Map.Entry<appeng.api.crafting.IPatternDetails,Object>> fairTasks(java.util.Map<appeng.api.crafting.IPatternDetails,Object> tasks,
            com.llamalad7.mixinextras.injector.wrapoperation.Operation<java.util.Set<java.util.Map.Entry<appeng.api.crafting.IPatternDetails,Object>>> original){
        return host()==null?original.call(tasks):org.ae2ts.ae2ts.crafting.ArrayCraftingTasks.entries((CraftingCpuLogic)(Object)this,tasks);
    }
    // Native usedOps remembers three PREVIOUS ticks, in addition to this tick.
    // The array already accounts all children in its rolling three-tick window;
    // applying the native per-child window as well adds an idle tick after each burst.
    @ModifyVariable(method="tickCraftingLogic",at=@At(value="STORE",ordinal=0),ordinal=0)
    private int sharedTickBudget(int original){var host=host();return host==null?original:host.operationBudget();}
    @Inject(method="executeCrafting",at=@At("HEAD"),cancellable=true)
    private void noBudget(CallbackInfoReturnable<Integer> cir){var host=host();if(host!=null&&host.operationBudget()==0)cir.setReturnValue(0);}
    @Inject(method="executeCrafting",at=@At("HEAD"),cancellable=true)
    private void bulk(int maxPatterns,appeng.me.service.CraftingService service,
            appeng.api.networking.energy.IEnergyService energy,net.minecraft.world.level.Level level,CallbackInfoReturnable<Integer> cir){
        var host=host();if(host==null)return;
        int calls=org.ae2ts.ae2ts.crafting.EulerBatchDispatch.nativeDispatch((CraftingCpuLogic)(Object)this,service,Math.min(maxPatterns,host.operationBudget()));
        if(calls>0){host.usedOperations(calls);cir.setReturnValue(calls);}
    }
    @ModifyVariable(method="executeCrafting",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int budget(int original){var host=host();return host==null?original:Math.min(original,host.operationBudget());}
    @Inject(method="executeCrafting",at=@At("RETURN"))
    private void account(CallbackInfoReturnable<Integer> cir){var host=host();if(host!=null)host.usedOperations(cir.getReturnValue());}
}
