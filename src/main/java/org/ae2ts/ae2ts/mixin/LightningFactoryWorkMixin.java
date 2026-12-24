package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.OverloadProcessingFactoryBlockEntity",remap=false)
public abstract class LightningFactoryWorkMixin {
 @WrapOperation(method={"addConsumedEnergyUnchecked(J)Z"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/OverloadProcessingFactoryBlockEntity;consumedEnergy:J",opcode=181),require=0)
 private void work(@Coerce Object owner,long value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"consumedEnergy",0),total=AddonWorkReports.number(owner,"lockedRecipe.totalEnergy",0),base=AddonWorkReports.ceil(total,ae2ts$baseRate(owner));original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
 @Unique private static long ae2ts$baseRate(Object owner){try{var config=Class.forName("com.moakiee.ae2lt.config.AE2LTCommonConfig");return ((Number)config.getMethod("overloadFactoryFePerTickNoSpeedCard").invoke(null)).longValue();}catch(ReflectiveOperationException e){return 0;}}
}
