package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="cn.dancingsnow.neoecoae.blocks.entity.ECOIntegratedWorkingStationBlockEntity",remap=false)
public abstract class EcoStationWorkMixin {
 @WrapOperation(method={"setProcessingTime(I)V"},at=@At(value="FIELD",target="Lcn/dancingsnow/neoecoae/blocks/entity/ECOIntegratedWorkingStationBlockEntity;processingTime:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"processingTime",0),total=AddonWorkReports.call(owner,"getMaxProcessingTime",200),base=AddonWorkReports.call(owner,"getMaxProcessingTime",200)/2;original.call(owner,value);
  if(!Boolean.TRUE.equals(OptionalWorkAdapters.field(owner,"formed")))AddonWorkReports.progress(owner,before,value,total,base);
 }
}
