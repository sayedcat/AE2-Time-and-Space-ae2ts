package org.ae2ts.ae2ts.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Pseudo @Mixin(targets="com.fish_dan_.data_energistics.common.blockentity.machine.DataRipperReassemblerBlockEntity",remap=false)
public abstract class DataRipperWorkMixin {
 @WrapOperation(method={"processRecipe(II)Lcom/fish_dan_/data_energistics/common/blockentity/machine/DataRipperReassemblerBlockEntity$RecipeAdvance;"},at=@At(value="FIELD",target="Lcom/fish_dan_/data_energistics/common/blockentity/machine/DataRipperReassemblerBlockEntity$ProcessingChannelState;progress:I",opcode=181,ordinal=2),require=0)
 private void work(@Coerce Object owner,int value,Operation<Void> original,int channel,int tickBudget){
  var machine=(net.minecraft.world.level.block.entity.BlockEntity)(Object)this;
  var id=OptionalWorkAdapters.field(owner,"activeRecipeId");
  long recipeTicks=0;if(id instanceof net.minecraft.resources.ResourceLocation location&&machine.getLevel()!=null){var recipe=machine.getLevel().getRecipeManager().byKey(location);if(recipe.isPresent())recipeTicks=AddonWorkReports.call(recipe.get().value(),"getProcessTicks",0);}
  if(recipeTicks<=0){var matched=AddonWorkReports.invoke(this,"getActiveOrMatchingRecipe",channel);var holder=AddonWorkReports.invoke(matched,"recipeHolder");if(holder instanceof net.minecraft.world.item.crafting.RecipeHolder<?> recipe)recipeTicks=AddonWorkReports.call(recipe.value(),"getProcessTicks",0);}
  long before=AddonWorkReports.number(owner,"progress",0),total=AddonWorkReports.number(owner,"maxProgress",0),base=recipeTicks;original.call(owner,value);
  AddonWorkReports.progress(machine,before,value==0?total:value,total,base);
 }
}
