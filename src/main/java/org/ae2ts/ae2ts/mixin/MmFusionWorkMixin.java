package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.fusion.CoreProcessor",remap=false)
public abstract class MmFusionWorkMixin {
 @WrapOperation(method={"advance(Lnet/minecraft/world/Container;Lappeng/api/networking/energy/IAEPowerStorage;Ljava/util/List;Ljava/util/function/BiFunction;IILjava/util/function/Consumer;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/fusion/CoreProcessor;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
