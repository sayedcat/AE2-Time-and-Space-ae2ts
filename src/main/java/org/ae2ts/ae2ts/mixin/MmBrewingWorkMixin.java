package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.brewing.BrewingProcessor",remap=false)
public abstract class MmBrewingWorkMixin {
 @WrapOperation(method={"tick(Lnet/minecraft/world/Container;Lappeng/api/networking/energy/IAEPowerStorage;Lnet/minecraft/world/item/alchemy/PotionBrewing;Lnet/minecraft/world/level/Level;ZILjava/util/function/ToLongBiFunction;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/brewing/BrewingProcessor;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=total==1?1:400;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
