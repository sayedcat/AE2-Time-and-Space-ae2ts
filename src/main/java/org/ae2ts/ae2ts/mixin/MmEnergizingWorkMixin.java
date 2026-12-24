package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.energizing.EnergizingProcessor",remap=false)
public abstract class MmEnergizingWorkMixin {
 @WrapOperation(method={"tick(Lnet/minecraft/world/Container;Lappeng/api/networking/energy/IAEPowerStorage;Ljava/util/List;ZJ)V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/energizing/EnergizingProcessor;paid:J",opcode=181),require=1)
 private void work(@Coerce Object owner,long value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"paid",0),total=AddonWorkReports.number(owner,"cost",0),base=AddonWorkReports.ceil(total,ae2ts$rodRate());original.call(owner,value);
  AddonWorkReports.progress(owner,before,(long)value,total,base);
 }
 @Unique private static long ae2ts$rodRate(){var machine=WorkTimeAcceleration.currentMachine();if(machine==null)return 0;try{var helper=Class.forName("com.appliedmoremachines.energizing.EnergizingRecipes");var rods=helper.getMethod("totals",net.minecraft.world.Container.class).invoke(null,machine);return AddonWorkReports.call(rods,"rate",0);}catch(ReflectiveOperationException e){return 0;}}
}
