package org.ae2ts.ae2ts;

import java.util.*;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class RecipeRemovalGameTests {
    @GameTest(template="empty",timeoutTicks=60)
    public static void removedEngravingAndShapelessLongMaxCell(GameTestHelper h){
        var level=h.getLevel();var manager=level.getRecipeManager();
        for(String id:List.of("e14","e15"))h.assertTrue(manager.byKey(ResourceLocation.parse("ae2ts:progression/"+id)).isEmpty(),"Removed engraving recipe absent: "+id);
        var holder=manager.byKey(ResourceLocation.parse("ae2ts:progression/time_cell_long_max")).orElseThrow();
        h.assertTrue(holder.value() instanceof ShapelessRecipe,"Long Max cell is workbench shapeless");
        var recipe=(ShapelessRecipe)holder.value();
        h.assertTrue(recipe.getIngredients().size()==2,"Exactly two required ingredients");
        var housing=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:time_storage_housing"));
        var component=ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.get();
        for(int a=0;a<9;a++)for(int b=0;b<9;b++)if(a!=b){
            var slots=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
            slots.set(a,new ItemStack(housing));slots.set(b,new ItemStack(component));
            var input=CraftingInput.of(3,3,slots);
            h.assertTrue(recipe.matches(input,level),"Any two workbench positions: "+a+","+b);
            h.assertTrue(manager.getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow().id().equals(holder.id()),"Actual crafting lookup selects recipe");
            var output=recipe.assemble(input,level.registryAccess());
            h.assertTrue(output.is(ModItem.TIME_STORAGE_CELL_LONG_MAX.get())&&output.getCount()==1,"Exactly one cell crafted");
            h.assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty),"Both materials consumed");
        }
        for(var slots:List.of(List.of(new ItemStack(housing),ItemStack.EMPTY),List.of(ItemStack.EMPTY,new ItemStack(component)),List.of(new ItemStack(housing),new ItemStack(Items.IRON_INGOT)),List.of(new ItemStack(component),new ItemStack(component))))
            h.assertFalse(recipe.matches(CraftingInput.of(2,1,slots),level),"Missing or wrong material rejected");
        h.assertTrue(manager.getAllRecipesFor(org.ae2ts.ae2ts.factory.FactoryRegistration.TYPE.get()).stream().noneMatch(r->r.id().equals(holder.id())),"No old factory recipe remains");
        for(String kind:List.of("time","lux"))h.assertTrue(manager.byKey(ResourceLocation.parse("ae2ts:progression/stonecutting_polished_"+kind+"_crystal_pillar_to_polished_"+kind+"_crystal_block")).isPresent(),"Existing stonecutting stays available");
        h.succeed();
    }
}
