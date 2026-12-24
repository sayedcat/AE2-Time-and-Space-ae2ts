package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.BeeNestBlockEntity",remap=false)
public abstract class MmBeeNestWorkMixin {
 @WrapOperation(method={"processTick(Z)Z","processTick(Ljava/util/List;)Z"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/BeeNestBlockEntity;progress:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.number(owner,"batch.duration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
