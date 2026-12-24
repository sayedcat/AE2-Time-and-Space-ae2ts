package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.fish_dan_.data_energistics.common.blockentity.machine.DataMimeticFieldBlockEntity",remap=false)
public abstract class DataMimeticWorkMixin {
 @WrapOperation(method={"advanceServerTicks(I)V"},at=@At(value="FIELD",target="Lcom/fish_dan_/data_energistics/common/blockentity/machine/DataMimeticFieldBlockEntity;workTicks:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"workTicks",0),total=AddonWorkReports.call(owner,"getWorkMaxProgress",200),base=200;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value==0?total:value,total,base);
 }
}
