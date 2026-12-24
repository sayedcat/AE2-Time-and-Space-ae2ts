package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.LightningSimulationChamberBlockEntity",remap=false)
public abstract class LightningSimulationWorkMixin {
 @WrapOperation(method={"addConsumedEnergyUnchecked(J)Z"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/LightningSimulationChamberBlockEntity;consumedEnergy:J",opcode=181),require=0)
 private void work(@Coerce Object owner,long value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"consumedEnergy",0),total=AddonWorkReports.number(owner,"lockedRecipe.totalEnergy",0),base=Math.max(4,AddonWorkReports.ceil(total,200));original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
}
