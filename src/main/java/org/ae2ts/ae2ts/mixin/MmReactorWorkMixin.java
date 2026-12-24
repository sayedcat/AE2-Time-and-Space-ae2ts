package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.reactor.ReactorProcessor",remap=false)
public abstract class MmReactorWorkMixin {
 // MM 1.4 moved the same progress write from tick into processTick.
 @WrapOperation(method={"tick(Lcom/appliedmoremachines/ReactorControllerBlockEntity;)V","processTick(Lcom/appliedmoremachines/ReactorControllerBlockEntity;Lcom/appliedmoremachines/ReactorControllerBlockEntity;Lnet/minecraft/server/level/ServerLevel;)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/reactor/ReactorProcessor;elapsed:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"elapsed",0),total=AddonWorkReports.number(owner,"duration",0),base=160;original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
