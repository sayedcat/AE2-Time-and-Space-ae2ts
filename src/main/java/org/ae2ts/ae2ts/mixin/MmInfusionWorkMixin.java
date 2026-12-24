package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.processing.InfusionProcessor",remap=false)
public abstract class MmInfusionWorkMixin {
 @WrapOperation(method={"advance(Lnet/minecraft/world/Container;Lcom/appliedmoremachines/InfusionEnergyStorage;Ljava/util/List;Ljava/util/function/Function;I)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/processing/InfusionProcessor;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=80;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
