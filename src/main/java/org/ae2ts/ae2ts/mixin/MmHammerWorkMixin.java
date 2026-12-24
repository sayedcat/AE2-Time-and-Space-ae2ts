package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.hammer.HammerWork",remap=false)
public abstract class MmHammerWorkMixin {
 // Match both the older void and newer boolean processing methods.
 @WrapOperation(method="tick",at=@At(value="FIELD",target="Lcom/appliedmoremachines/hammer/HammerWork;progress:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.number(owner,"duration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
