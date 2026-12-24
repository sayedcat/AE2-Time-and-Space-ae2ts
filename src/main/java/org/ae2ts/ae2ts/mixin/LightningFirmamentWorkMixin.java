package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.FirmamentConversionCoreBlockEntity",remap=false)
public abstract class LightningFirmamentWorkMixin {
 @WrapOperation(method={"tickServer()V"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/FirmamentConversionCoreBlockEntity;progress:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.number(owner,"lockedRecipe.processTime",0),base=AddonWorkReports.number(owner,"lockedRecipe.processTime",0);original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
}
