package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.CrystalCatalyzerBlockEntity",remap=false)
public abstract class LightningCatalyzerWorkMixin {
 @WrapOperation(method={"addConsumedEnergy(J)V"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/CrystalCatalyzerBlockEntity;consumedEnergy:J",opcode=181),require=0)
 private void work(@Coerce Object owner,long value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"consumedEnergy",0),total=AddonWorkReports.number(owner,"lockedRecipe.totalEnergy",0),base=Math.max(1,AddonWorkReports.ceil(total,200000));original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
}
