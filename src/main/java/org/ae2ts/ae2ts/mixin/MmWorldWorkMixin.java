package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.WorldInteractionBlockEntity",remap=false)
public abstract class MmWorldWorkMixin {
 @WrapOperation(method={"serverTick()V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/WorldInteractionBlockEntity;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=AddonWorkReports.number(OptionalWorkAdapters.field(owner,"kind"),"baseTicks",0);original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
}
