package org.ae2ts.ae2ts;
import java.util.*;
import Item.ModItem;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ComponentConfigGameTests {
 @GameTest(template="empty") public static void actualServerRecipesEmbeddingAndRefund(GameTestHelper h){
  boolean enabled=Boolean.parseBoolean(System.getProperty("ae2ts.componentEnabled","true"));
  h.assertTrue(ServerConfig.SPEC.isLoaded()&&ServerConfig.timeComponentSubstitution()==enabled,"Actual SERVER config loaded with expected value");
  var l=h.getLevel();int checked=0;
  for(var holder:l.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
   if(!(holder.value() instanceof ShapedRecipe||holder.value() instanceof ShapelessRecipe))continue;
   if(!TimeCellComponents.isCell(holder.value().getResultItem(l.registryAccess())))continue;
   int w=holder.value() instanceof ShapedRecipe s?s.getWidth():3,ht=holder.value() instanceof ShapedRecipe s?s.getHeight():3;
   var ordinary=new ArrayList<ItemStack>(Collections.nCopies(w*ht,ItemStack.EMPTY));var timed=new ArrayList<ItemStack>(ordinary);boolean changed=false;
   for(int i=0;i<holder.value().getIngredients().size();i++){
    var ingredient=holder.value().getIngredients().get(i);if(ingredient.isEmpty())continue;
    var stack=Arrays.stream(ingredient.getItems()).filter(s->!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("ae2ts")).findFirst().orElse(ingredient.getItems()[0]);ordinary.set(i,stack);timed.set(i,stack);
    var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();var replacement=TimeComponentRecipes.replacement(id);
    if(replacement!=null){timed.set(i,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(replacement))));changed=true;}
   }
   if(!changed)continue;
   h.assertTrue(holder.value().matches(CraftingInput.of(w,ht,ordinary),l),"Original component recipe still matches "+holder.id());
   boolean portable=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(holder.value().getResultItem(l.registryAccess()).getItem()).getPath().contains("portable");
   h.assertTrue(holder.value().matches(CraftingInput.of(w,ht,timed),l)==(enabled&&!portable),"Time recipe follows actual server config "+holder.id());checked++;
  }
  for(var holder:l.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING))if(holder.value() instanceof appeng.recipes.game.StorageCellUpgradeRecipe upgrade){
   var replacement=TimeComponentRecipes.replacement(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(upgrade.getInputComponent()).toString());if(replacement==null)continue;
   var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts","compat/time_components/"+holder.id().getNamespace()+"/"+holder.id().getPath());
   boolean portable=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(upgrade.getResultCell()).getPath().contains("portable");
   h.assertTrue(l.getRecipeManager().byKey(id).isPresent()==(enabled&&!portable),"Actual upgrade aliases follow config "+id);
  }
  h.assertTrue(checked>=10,"Actual loaded disk recipes checked: "+checked);
  var held=ModItem.TIME_STORAGE_COMPONENT_1K.toStack();
  var block=TimeCraftingEmbedding.target(l,AEBlocks.CRAFTING_UNIT.block(),held);
  h.assertTrue((block==AEBlocks.CRAFTING_STORAGE_1K.block())==enabled,"CPU embedding follows server switch");
  var old=TimeCellComponents.assembled(CraftingInput.of(1,1,List.of(held)),AEItems.ITEM_CELL_1K.stack());
  var refund=TimeCellComponents.refund(old,AEItems.CELL_COMPONENT_1K.stack());
  h.assertTrue(refund.is(held.getItem()),"Existing time-component provenance refunds remain intact even when disabled");
  System.out.println("COMPONENT CONFIG PASSED enabled="+enabled+" recipes="+checked);h.succeed();
 }
}

