package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.fishing.FishingProcessor",remap=false)
public abstract class MmFishingWorkMixin {
 @WrapOperation(method={"tick(Lnet/minecraft/world/Container;Lappeng/api/networking/energy/IAEPowerStorage;ZZIIILjava/util/function/IntFunction;Ljava/lang/Runnable;)V","tick(Lnet/minecraft/world/Container;Lappeng/api/networking/energy/IAEPowerStorage;ZZIIILjava/util/function/IntFunction;Ljava/lang/Runnable;Lnet/minecraft/world/level/Level;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/fishing/FishingProcessor;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=200;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
