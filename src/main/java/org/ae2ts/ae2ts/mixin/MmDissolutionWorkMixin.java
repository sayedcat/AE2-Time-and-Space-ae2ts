package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.dissolution.DissolutionProcessor",remap=false)
public abstract class MmDissolutionWorkMixin {
 @WrapOperation(method={"tick(Lcom/appliedmoremachines/dissolution/DissolutionProcessor$Host;ZLcom/appliedmoremachines/latex/LatexUpgrades$Stats;Ljava/util/List;Lnet/minecraft/core/HolderLookup$Provider;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/dissolution/DissolutionProcessor;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
