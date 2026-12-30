package org.ae2ts.ae2ts.mixin;

import appeng.crafting.execution.CraftingCpuLogic;
import org.ae2ts.ae2ts.block.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import appeng.me.service.CraftingService;
import appeng.api.networking.energy.IEnergyService;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=CraftingCpuLogic.class,remap=false,priority=1100)
public abstract class TimeArrayCpuSchedulingMixin {
    private TimeArrayCraftingCpu host(){
        var cpu=((CraftingCpuLogicAccessor)this).ae2ts$getCluster();
        return ((TimeArrayCpuBridge)(Object)cpu).ae2ts$arrayHost();
    }
    @Unique private boolean ae2ts$insidePass;

    // Thunderbolt can complete a pass at the call site without entering executeCrafting.
    // Wrap that pass as a whole, so AE2TS CPUs get first use of their batch policy and
    // calls handled by other providers still count against the shared array budget.
    @WrapOperation(method="tickCraftingLogic",at=@At(value="INVOKE",
            target="Lappeng/crafting/execution/CraftingCpuLogic;executeCrafting(ILappeng/me/service/CraftingService;Lappeng/api/networking/energy/IEnergyService;Lnet/minecraft/world/level/Level;)I"))
    private int ae2ts$tickPass(CraftingCpuLogic logic,int maximum,CraftingService service,
            IEnergyService energy,Level level,Operation<Integer> original){
        if(ae2ts$insidePass)return 0;
        ae2ts$insidePass=true;
        try{
            return ae2ts$pass(maximum,service,limit->original.call(logic,limit,service,energy,level));
        }finally{ae2ts$insidePass=false;}
    }

    @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="executeCrafting")
    private int timed(int maximum,CraftingService service,IEnergyService energy,Level level,Operation<Integer> original){
        if(ae2ts$insidePass)return original.call(maximum,service,energy,level);
        return ae2ts$pass(maximum,service,limit->original.call(limit,service,energy,level));
    }

    @Unique private int ae2ts$pass(int maximum,CraftingService service,java.util.function.IntUnaryOperator fallback){
        if(maximum<=0)return 0;
        var host=host();
        if(host!=null){
            maximum=Math.min(maximum,host.operationBudget());
            if(maximum<=0||!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(host))return 0;
        }
        // Account once, regardless of whether a batch or the ordinary AE path ran.
        try(var scope=host==null?null:org.ae2ts.ae2ts.crafting.ArrayDispatchWork.enter(host)){
            var logic=(CraftingCpuLogic)(Object)this;
            var link=logic.getLastLink();
            int used=org.ae2ts.ae2ts.crafting.EulerBatchDispatch.nativeDispatch(logic,service,maximum);
            if(used==0&&!logic.isJobSuspended()&&(host==null||org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(host)))
                used=fallback.applyAsInt(maximum);
            if(host!=null)host.usedOperations(used);
            if(link!=null)org.ae2ts.ae2ts.crafting.amount.PlannerDebug.budget(link.getCraftingID(),maximum,used,
                    host!=null&&used<maximum&&!org.ae2ts.ae2ts.crafting.ArrayDispatchWork.available(host));
            return used;
        }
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
}
