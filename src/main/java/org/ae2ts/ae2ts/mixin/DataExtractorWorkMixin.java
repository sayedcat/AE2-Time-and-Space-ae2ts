package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.fish_dan_.data_energistics.common.blockentity.machine.DataExtractorBlockEntity",remap=false)
public abstract class DataExtractorWorkMixin {
 @WrapOperation(method={"performProductionWork()V"},at=@At(value="FIELD",target="Lcom/fish_dan_/data_energistics/common/blockentity/machine/DataExtractorBlockEntity;workTicks:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"workTicks",0),total=AddonWorkReports.call(owner,"getWorkIntervalTicks",200),base=AddonWorkReports.staticNumber(owner,"computeWorkIntervalSeconds",0,10)*20;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
