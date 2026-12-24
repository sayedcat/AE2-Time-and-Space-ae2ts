package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.moakiee.ae2lt.blockentity.CrystalCatalyzerBlockEntity",remap=false)
public abstract class LightningFreeWorkMixin {
 @WrapOperation(method={"advanceEnergyFreeProcessingTick()V"},at=@At(value="FIELD",target="Lcom/moakiee/ae2lt/blockentity/CrystalCatalyzerBlockEntity;processingTicksSpent:I",opcode=181),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original){long before=AddonWorkReports.number(owner,"processingTicksSpent",0);original.call(owner,value);AddonWorkReports.progress(owner,before,value,100,100);}
}
