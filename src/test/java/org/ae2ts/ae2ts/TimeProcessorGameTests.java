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
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeProcessorGameTests {
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void poweredInscriberConsumesProcessorIngredients(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 1, 1, AEBlocks.INSCRIBER.block());
        h.runAtTickTime(10, () -> {
            var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            var inscriber = (InscriberBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            if (energy.getActionableNode().getGrid() != inscriber.getActionableNode().getGrid())
                appeng.api.networking.GridHelper.createConnection(energy.getActionableNode(), inscriber.getActionableNode());
            var circuit = new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get());
            var silicon = new ItemStack(AEItems.SILICON_PRINT.asItem());
            var redstone = new ItemStack(Items.REDSTONE);
            var recipe = InscriberRecipes.findRecipe(h.getLevel(), redstone, circuit, silicon, false);
            h.assertTrue(recipe != null && recipe.getResultItem().is(ModItem.TIME_PROCESSOR.get()) && recipe.getResultItem().getCount() == 1,
                    "Native AE recipe must produce exactly one time processor");
            h.assertTrue(recipe.getProcessType() == InscriberProcessType.PRESS, "Assembly must consume all three ingredients");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), redstone, silicon, circuit, false) == recipe, "AE must accept reversed circuit/silicon placement");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), redstone, circuit, ItemStack.EMPTY, false) == null, "Missing silicon must not craft");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), redstone, ItemStack.EMPTY, silicon, false) == null, "Missing circuit must not craft");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), ItemStack.EMPTY, circuit, silicon, false) == null, "Missing redstone must not craft");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), redstone, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get()), silicon, false) == null,
                    "Untransformed circuit must not craft time processor");
            h.assertTrue(InscriberRecipes.findRecipe(h.getLevel(), redstone, circuit, new ItemStack(AEItems.SILICON.asItem()), false) == null,
                    "Raw silicon must not replace printed silicon");
            h.assertTrue(InscriberRecipes.isValidOptionalIngredient(h.getLevel(), circuit), "Press slot must accept infused circuit");
            var inventory = inscriber.getInternalInventory();
            inventory.setItemDirect(0, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 2));
            inventory.setItemDirect(1, new ItemStack(AEItems.SILICON_PRINT.asItem(), 2));
            inventory.setItemDirect(2, new ItemStack(Items.REDSTONE, 2));
        });
        h.succeedWhen(() -> {
            var inscriber = (InscriberBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
            var inventory = inscriber.getInternalInventory();
            var output = inventory.getStackInSlot(3);
            h.assertTrue(output.is(ModItem.TIME_PROCESSOR.get()) && output.getCount() == 2, "Powered inscriber must assemble two processors");
            for (int slot = 0; slot < 3; slot++) h.assertTrue(inventory.getStackInSlot(slot).isEmpty(), "Two crafts must consume two of each ingredient");
        });
    }
}