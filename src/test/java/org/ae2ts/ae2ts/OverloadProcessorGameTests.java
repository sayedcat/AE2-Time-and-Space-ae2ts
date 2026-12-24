package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OverloadProcessorGameTests {
    @GameTest(template="empty", timeoutTicks=40)
    public static void injectedBlockRecipeFollowsNativeCrystalBatch(GameTestHelper h) throws ReflectiveOperationException {
        var manager=h.getLevel().getRecipeManager();
        var holder=manager.byKey(ResourceLocation.parse("ae2ts:compat/ae2lt/time_processor"));
        if (!ModList.get().isLoaded("ae2lt")) {
            h.assertTrue(holder.isEmpty(),"Optional factory recipe must be skipped without AE2LT");h.succeed();return;
        }
        var recipe=holder.orElseThrow().value();
        var nativeRecipe=manager.byKey(ResourceLocation.parse("ae2lt:overload_processing/ae2_calculation_processor")).orElseThrow().value();
        var type=recipe.getClass();
        var inputs=(List<?>)type.getMethod("itemInputs").invoke(recipe);
        var nativeInputs=(List<?>)type.getMethod("itemInputs").invoke(nativeRecipe);
        h.assertTrue(inputs.size()==3,"Factory must have three ingredients");
        int[] counts={9,4,4};
        for(int i=0;i<3;i++) {
            var input=inputs.get(i);var inputType=input.getClass();
            int count=(int)inputType.getMethod("count").invoke(input);
            h.assertTrue(count==counts[i] && count==(int)inputType.getMethod("count").invoke(nativeInputs.get(i)),"Ingredient quantities must match the native crystal processor batch");
            var ingredient=(Ingredient)inputType.getMethod("ingredient").invoke(input);
            if(i==0) {
                h.assertTrue(ingredient.test(new ItemStack(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get())),"First ingredient must accept injected time crystal blocks");
                h.assertTrue(!ingredient.test(new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get())) && !ingredient.test(new ItemStack(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get())),"Old circuits and untreated blocks must not substitute for injected blocks");
            } else if(i==1) h.assertTrue(ingredient.test(new ItemStack(Items.REDSTONE_BLOCK)) && !ingredient.test(new ItemStack(Items.REDSTONE)),"Redstone must be supplied as blocks");
            else {
                var nativeIngredient=(Ingredient)inputType.getMethod("ingredient").invoke(nativeInputs.get(i));
                h.assertTrue(ingredient.getItems().length>0,"Silicon block tag must resolve to installed items");
                for(var stack:ingredient.getItems()) h.assertTrue(nativeIngredient.test(stack),"Silicon blocks must follow the native factory ingredient");
            }
        }
        var output=recipe.getResultItem(h.getLevel().registryAccess());
        h.assertTrue(output.is(ModItem.TIME_PROCESSOR.get()) && output.getCount()==36,"Factory output must be thirty-six time processors");
        for(String field:new String[]{"totalEnergy","lightningCost","lightningTier"})
            h.assertTrue(type.getMethod(field).invoke(recipe).equals(type.getMethod(field).invoke(nativeRecipe)),"Power and lightning must match native processor costs");
        h.succeed();
    }
}
