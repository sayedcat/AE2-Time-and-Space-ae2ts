package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.TeslaCoilBlockEntity",remap=false)
public abstract class LightningTeslaWorkMixin {
 @WrapOperation(method={"advanceProgress(J)V"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/TeslaCoilBlockEntity;consumedEnergy:J",opcode=181),require=0)
 private void work(@Coerce Object owner,long value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"consumedEnergy",0),total=AddonWorkReports.call(owner,"getLockedTotalEnergy",AddonWorkReports.number(owner,"lockedType.totalEnergy",0)),base=5;original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
}
