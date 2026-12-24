package org.ae2ts.ae2ts;

import java.util.ArrayList;
import java.util.List;
import Item.ModItem;
import appeng.core.definitions.AEItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrainInterfaceRecipeGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void nineProcessorCraftingRecipe(GameTestHelper h) {
        var holder = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "brain_interface")).orElseThrow();
        h.assertTrue(holder.value() instanceof ShapedRecipe, "Brain interface must use a shaped workbench recipe");
        var recipe = (ShapedRecipe) holder.value();
        Item t = ModItem.TIME_PROCESSOR.get();
        Item l = AEItems.LOGIC_PROCESSOR.asItem();
        Item c = AEItems.CALCULATION_PROCESSOR.asItem();
        Item e = AEItems.ENGINEERING_PROCESSOR.asItem();
        List<ItemStack> items = new ArrayList<>();
        for (Item item : new Item[]{t,l,t,c,e,c,t,l,t}) items.add(new ItemStack(item));
        var input = CraftingInput.of(3,3,items);
        h.assertTrue(recipe.matches(input,h.getLevel()), "Image arrangement TLT/CEC/TLT must craft");
        h.assertTrue(recipe.getWidth() == 3 && recipe.getHeight() == 3, "Recipe must occupy all nine workbench slots");
        var output = recipe.assemble(input,h.getLevel().registryAccess());
        h.assertTrue(output.is(Ae2ts.BRAIN_INTERFACE.get()) && output.getCount() == 1, "Nine processors must produce exactly one brain interface");
        h.assertTrue(BrainInterfaceItem.connection(output) == null, "Crafted interface must be disconnected");
        h.assertTrue(recipe.getRemainingItems(input).stream().allMatch(ItemStack::isEmpty), "All nine processors must be consumed without reusable ingredients");
        for (int slot=0; slot<9; slot++) {
            var missing = new ArrayList<>(items);
            missing.set(slot,ItemStack.EMPTY);
            h.assertFalse(recipe.matches(CraftingInput.of(3,3,missing),h.getLevel()), "Each of the nine slots is required: " + slot);
            var wrong = new ArrayList<>(items);
            wrong.set(slot,new ItemStack(Items.IRON_INGOT));
            h.assertFalse(recipe.matches(CraftingInput.of(3,3,wrong),h.getLevel()), "Wrong material must reject slot " + slot);
        }
        var misplaced = new ArrayList<>(items);
        misplaced.set(1,new ItemStack(c));
        misplaced.set(3,new ItemStack(l));
        h.assertFalse(recipe.matches(CraftingInput.of(3,3,misplaced),h.getLevel()), "Correct ingredients in wrong positions must not craft");
        h.assertFalse(recipe.canCraftInDimensions(2,2), "Player inventory 2x2 grid must not craft interface");
        h.succeed();
    }
}