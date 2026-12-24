package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.MiningFactoryBlockEntity",remap=false)
public abstract class LightningMiningWorkMixin {
 @WrapOperation(method={"process(Lnet/minecraft/server/level/ServerLevel;)V"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/MiningFactoryBlockEntity;progressTicks:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progressTicks",0),total=5,base=5;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
