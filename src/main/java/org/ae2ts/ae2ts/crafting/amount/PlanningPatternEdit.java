package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.*;

public final class PlanningPatternEdit {
 public static ItemStack encode(ItemStack original,List<ItemStack> inputs,List<ItemStack> outputs,boolean substitute,boolean fluids,Level level){
  var details=PatternDetailsHelper.decodePattern(original,level);
  if(original.isEmpty() || details instanceof AECraftingPattern || details instanceof AESmithingTablePattern || details instanceof AEStonecuttingPattern){
   if(inputs.stream().anyMatch(GenericStack::isWrapped))return ItemStack.EMPTY;
   if(inputs.size()==1){
    var input=new SingleRecipeInput(inputs.getFirst().copyWithCount(1));
    var recipe=level.getRecipeManager().getRecipesFor(RecipeType.STONECUTTING,input,level).stream().filter(r->outputs.isEmpty()||outputs.getFirst().isEmpty()||ItemStack.isSameItemSameComponents(r.value().assemble(input,level.registryAccess()),outputs.getFirst())).findFirst();
    if(recipe.isEmpty())return ItemStack.EMPTY;
    var result=recipe.get().value().assemble(input,level.registryAccess());
    return result.isEmpty()?ItemStack.EMPTY:PatternDetailsHelper.encodeStonecuttingPattern(recipe.get(),appeng.api.stacks.AEItemKey.of(input.item()),appeng.api.stacks.AEItemKey.of(result),substitute);
   }
   if(inputs.size()==3){
    var input=new SmithingRecipeInput(inputs.get(0),inputs.get(1),inputs.get(2));
    var recipe=level.getRecipeManager().getRecipeFor(RecipeType.SMITHING,input,level);
    if(recipe.isEmpty())return ItemStack.EMPTY;
    var result=recipe.get().value().assemble(input,level.registryAccess());
    return result.isEmpty()?ItemStack.EMPTY:PatternDetailsHelper.encodeSmithingTablePattern(recipe.get(),appeng.api.stacks.AEItemKey.of(inputs.get(0)),appeng.api.stacks.AEItemKey.of(inputs.get(1)),appeng.api.stacks.AEItemKey.of(inputs.get(2)),appeng.api.stacks.AEItemKey.of(result),substitute);
   }
   if(inputs.size()!=9)return ItemStack.EMPTY;
   var grid=inputs.stream().map(s->s.isEmpty()?ItemStack.EMPTY:s.copyWithCount(1)).toList();
   if(grid.stream().anyMatch(s->GenericStack.isWrapped(s)))return ItemStack.EMPTY;
   var input=CraftingInput.ofPositioned(3,3,grid).input();var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level);
   if(recipe.isEmpty())return ItemStack.EMPTY;
   var result=recipe.get().value().assemble(input,level.registryAccess());if(result.isEmpty())return ItemStack.EMPTY;
   return PatternDetailsHelper.encodeCraftingPattern(recipe.get(),grid.toArray(ItemStack[]::new),result,substitute,fluids);
  }
  if(details instanceof AEProcessingPattern){
   if(inputs.size()>81||outputs.size()>27)return ItemStack.EMPTY;
   var in=new ArrayList<GenericStack>();var out=new ArrayList<GenericStack>();
   for(var s:inputs)if(!s.isEmpty()){var g=GenericStack.fromItemStack(s);if(g==null||g.amount()<=0)return ItemStack.EMPTY;in.add(g);}
   for(var s:outputs)if(!s.isEmpty()){var g=GenericStack.fromItemStack(s);if(g==null||g.amount()<=0)return ItemStack.EMPTY;out.add(g);}
   if(in.isEmpty()||out.isEmpty())return ItemStack.EMPTY;
   return PatternDetailsHelper.encodeProcessingPattern(in,out);
  }
  return ItemStack.EMPTY;
 }
 private PlanningPatternEdit(){}
}
