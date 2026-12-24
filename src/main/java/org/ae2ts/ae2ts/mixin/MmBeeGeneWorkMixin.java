package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.BeeGeneBankBlockEntity",remap=false)
public abstract class MmBeeGeneWorkMixin {
 @WrapOperation(method={"processActive()I"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/BeeGeneBankBlockEntity;progress:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.number(owner,"batch.duration",0),base=AddonWorkReports.number(owner,"batch.type",0)==1?80:160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
}
