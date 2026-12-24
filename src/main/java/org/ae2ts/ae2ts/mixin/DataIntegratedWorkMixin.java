package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.fish_dan_.data_energistics.common.blockentity.machine.DataIntegratedChargerBlockEntity",remap=false)
public abstract class DataIntegratedWorkMixin {
 @WrapOperation(method={"serverTick()V"},at=@At(value="FIELD",target="Lcom/fish_dan_/data_energistics/common/blockentity/machine/DataIntegratedChargerBlockEntity;progress:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.call(owner,"getMaxProgress",200),base=200;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
