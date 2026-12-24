package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.latex.LatexProcessor",remap=false)
public abstract class MmLatexRubberWorkMixin {
 @WrapOperation(method={"tick(Lcom/appliedmoremachines/latex/LatexProcessor$Host;ZLcom/appliedmoremachines/latex/LatexUpgrades$Stats;Lcom/appliedmoremachines/latex/LatexRecipes$Extraction;Lcom/appliedmoremachines/latex/LatexRecipes$Rubber;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/latex/LatexProcessor;rubberTicks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"rubberTicks",0),total=AddonWorkReports.number(owner,"rubberDuration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
