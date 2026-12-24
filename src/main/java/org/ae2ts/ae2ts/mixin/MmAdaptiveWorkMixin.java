package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.appliedmoremachines.AdaptiveCompactFactoryBlockEntity",remap=false)
public abstract class MmAdaptiveWorkMixin {
 @WrapOperation(method={"process()V","processCatalyzerBatch(Lappeng/api/storage/MEStorage;Lappeng/api/networking/security/IActionSource;)V","processTesla()V"},at=@At(value="FIELD",target="Lcom/appliedmoremachines/AdaptiveCompactFactoryBlockEntity$Work;ticks:I",opcode=181),require=1)
 private void work(@Coerce Object owner,int value,Operation<Void> original){
  long before=AddonWorkReports.number(owner,"ticks",0),total=AddonWorkReports.number(owner,"duration",0),base=ae2ts$base(owner);original.call(owner,value);
  AddonWorkReports.progress(owner,before,value,total,base);
 }
 @Unique private long ae2ts$base(Object work){
  if(Boolean.TRUE.equals(OptionalWorkAdapters.field(work,"catalyzer"))){var machine=(net.minecraft.world.level.block.entity.BlockEntity)(Object)this;var input=OptionalWorkAdapters.field(work,"catalyzerCatalyst");var fluid=OptionalWorkAdapters.field(work,"catalyzerFluid");var dust=OptionalWorkAdapters.field(this,"catalyzerDust");try{var helper=Class.forName("com.appliedmoremachines.adaptive.CrystalCatalyzerRecipes");for(var m:helper.getMethods())if(m.getName().equals("matching")&&m.getParameterCount()==4){var recipe=m.invoke(null,machine.getLevel(),input,dust,fluid);return AddonWorkReports.call(recipe,"ticks",0);}}catch(ReflectiveOperationException ignored){}return 0;}
  return Boolean.TRUE.equals(OptionalWorkAdapters.field(work,"tesla"))?5:80;
 }
}
