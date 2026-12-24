package org.ae2ts.ae2ts.mixin;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.crafting.inv.ListCraftingInventory;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.wrapoperation.*;

@Pseudo
@Mixin(targets={"appeng.crafting.execution.CraftingCpuLogic","net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic","com.moakiee.ae2lt.crafting.timewheel.Ae2LtTimeWheelCraftingCpuLogic"},remap=false)
public abstract class DraconicInjectorCpuMixin {
    @WrapOperation(method="insert",at=@At(value="INVOKE",target="Lappeng/crafting/inv/ListCraftingInventory;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;)J"),require=0)
    private long waiting(ListCraftingInventory inv,AEKey key,long n,Actionable mode,Operation<Long> original){
        if(!InjectorPatternMatching.injector(key))return original.call(inv,key,n,mode);
        long accepted=0;
        var variants=new java.util.ArrayList<AEKey>();
        for(var entry:inv.list)if(entry.getLongValue()>0&&InjectorPatternMatching.same(key,entry.getKey()))variants.add(entry.getKey());
        for(var variant:variants){
            if(accepted>=n)break;
            accepted+=original.call(inv,variant,n-accepted,mode);
        }
        return accepted;
    }
    @WrapOperation(method="insert",at=@At(value="INVOKE",target="Lappeng/api/stacks/AEKey;matches(Lappeng/api/stacks/GenericStack;)Z"),require=0)
    private boolean finalOutput(AEKey key,GenericStack output,Operation<Boolean> original){return original.call(key,output)||output!=null&&InjectorPatternMatching.same(key,output.what());}
}
