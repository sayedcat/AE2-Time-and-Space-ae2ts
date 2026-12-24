package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.blockentity.misc.InscriberRecipes;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.recipes.handlers.InscriberProcessType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeCircuitGameTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void poweredInscriberKeepsTimePress(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, AEBlocks.INSCRIBER.block());
        h.runAtTickTime(10, () -> {
            var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            var inscriber = (InscriberBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            if (energy.getActionableNode().getGrid() != inscriber.getActionableNode().getGrid())
                appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(), inscriber.getActionableNode());
            var press = new ItemStack(ModItem.TIME_PRESS.get());
            var input = new ItemStack(ModItem.Time_Crystal.get());
            var recipe = InscriberRecipes.findRecipe(h.getLevel(), input, press, ItemStack.EMPTY, false);
            h.assertTrue(recipe != null && recipe.getResultItem().is(ModItem.FIXED_TIME_CIRCUIT.get()), "Native AE recipe must produce the time circuit");
            h.assertTrue(recipe.getProcessType() == InscriberProcessType.INSCRIBE, "Recipe must retain the press");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), input, ItemStack.EMPTY, press, false) == recipe, "AE must accept reversed press placement");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), input, ItemStack.EMPTY, ItemStack.EMPTY, false) == null, "Time crystal alone must not craft");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), input, new ItemStack(AEItems.CALCULATION_PROCESSOR_PRESS.asItem()), ItemStack.EMPTY, false) == null, "Wrong press must not craft time circuit");
            h.assertTrue(InscriberRecipes.isValidOptionalIngredient(h.getLevel(), press), "Inscriber press slot must accept the time press");
            var inventory = inscriber.getInternalInventory();
            inventory.setItemDirect(0, press);
            inventory.setItemDirect(2, new ItemStack(ModItem.Time_Crystal.get(), 2));
        });
        h.succeedWhen(() -> {
            var inscriber = (InscriberBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            var inventory = inscriber.getInternalInventory();
            var output = inventory.getStackInSlot(3);
            h.assertTrue(output.is(ModItem.FIXED_TIME_CIRCUIT.get()) && output.getCount() == 2, "Powered inscriber must craft two boards");
            h.assertTrue(inventory.getStackInSlot(2).isEmpty(), "Two crafts must consume exactly two time crystals");
            h.assertTrue(inventory.getStackInSlot(0).is(ModItem.TIME_PRESS.get()) && inventory.getStackInSlot(0).getCount() == 1,
                    "The same time press must survive both crafts");
            h.assertTrue(inventory.getStackInSlot(1).isEmpty(), "Bottom slot must remain empty");
        });
    }
}