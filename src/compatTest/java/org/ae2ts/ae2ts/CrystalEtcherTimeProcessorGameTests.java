package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import io.github.lounode.ae2cs.common.block.entity.CircuitEtcherBlockEntity;
import io.github.lounode.ae2cs.common.recipe.circuit_etcher.CircuitEtcherRecipe;
import io.github.lounode.ae2cs.common.recipe.input.ThreeItemStackRecipeInput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrystalEtcherTimeProcessorGameTests {
    private static final ResourceLocation RECIPE =
            ResourceLocation.parse("ae2ts:compat/ae2cs/circuit_etcher/time_processor");

    private static CircuitEtcherRecipe recipe(GameTestHelper helper) {
        return (CircuitEtcherRecipe) helper.getLevel().getRecipeManager()
                .byKey(RECIPE).orElseThrow().value();
    }

    private static CircuitEtcherBlockEntity machine(GameTestHelper helper) {
        var pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2cs:circuit_etcher")));
        return (CircuitEtcherBlockEntity) helper.getBlockEntity(pos);
    }

    private static ItemStack[] inputs(CircuitEtcherRecipe recipe) {
        return recipe.required().stream().map(ingredient ->
                ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count()))
                .toArray(ItemStack[]::new);
    }

    private static void load(CircuitEtcherBlockEntity machine, ItemStack[] input) {
        for (int slot = 0; slot < input.length; slot++) {
            machine.getInputInv().setItemDirect(slot, input[slot].copy());
        }
    }

    private static void tick(CircuitEtcherBlockEntity machine, int count) {
        for (int tick = 0; tick < count; tick++) machine.serverTick();
    }

    @GameTest(template = "empty")
    public static void recipeLoadsAndRequiresAllIngredients(GameTestHelper helper) {
        var recipe = recipe(helper);
        helper.assertTrue(recipe.energyCost() == 57600, "Standard etcher energy cost");
        helper.assertTrue(recipe.required().size() == 3, "Three required inputs");
        helper.assertTrue(recipe.required().stream().allMatch(ingredient ->
                ingredient.count() == 4 && ingredient.ingredient().getItems().length > 0),
                "All counted ingredients and tags resolve");
        helper.assertTrue(ItemStack.matches(recipe.result(), ModItem.TIME_PROCESSOR.toStack(36)),
                "One batch produces exactly 36 time processors");
        var input = inputs(recipe);
        for (int a = 0; a < 3; a++) {
            for (int b = 0; b < 3; b++) {
                if (a == b) continue;
                int c = 3 - a - b;
                helper.assertTrue(recipe.matches(ThreeItemStackRecipeInput.of(
                        input[a], input[b], input[c]), helper.getLevel()),
                        "Input order is flexible");
            }
        }
        for (int slot = 0; slot < 3; slot++) {
            var shortInput = inputs(recipe);
            shortInput[slot].shrink(1);
            helper.assertFalse(recipe.matches(ThreeItemStackRecipeInput.of(
                    shortInput[0], shortInput[1], shortInput[2]), helper.getLevel()),
                    "Missing one item rejects the recipe in slot " + slot);
        }
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                "ae2ts:compat/ae2cs/time_processor")).isPresent(), "Existing aggregator route remains");
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ResourceLocation.parse(
                "ae2ts:inscriber/time_processor")).isPresent(), "Existing inscriber route remains");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void actualEtcherConsumesOneBatchAndExactEnergy(GameTestHelper helper) {
        var machine = machine(helper);
        helper.runAtTickTime(80, () -> {
            load(machine, inputs(recipe(helper)));
            tick(machine, 10);
            helper.assertTrue(machine.getOutputInv().isEmpty() && machine.getRecipeProgress() == 0,
                    "No power produces no output or progress");
            helper.assertTrue(machine.getInputInv().getStackInSlot(0).getCount() == 4,
                    "No power retains ingredients");
            machine.injectAEPower(60000, Actionable.MODULATE);
            tick(machine, 287);
            helper.assertTrue(machine.getOutputInv().isEmpty() && machine.getRecipeProgress() == 57400,
                    "Unupgraded machine needs 288 work ticks");
            tick(machine, 1);
            helper.assertTrue(ItemStack.matches(machine.getOutputInv().getStackInSlot(0),
                    ModItem.TIME_PROCESSOR.toStack(36)), "Actual machine outputs 36 processors");
            helper.assertTrue(machine.getInputInv().isEmpty(), "Actual machine consumes four of each input");
            helper.assertTrue(Math.abs(machine.getAECurrentPower() - 2400) < 0.001,
                    "Exactly 57600 AE consumed");
            tick(machine, 20);
            helper.assertTrue(machine.getOutputInv().getStackInSlot(0).getCount() == 36,
                    "Idle machine never repeats the output");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void fullOutputRetainsInputsAndResumesOnce(GameTestHelper helper) {
        var machine = machine(helper);
        helper.runAtTickTime(80, () -> {
            load(machine, inputs(recipe(helper)));
            machine.getOutputInv().setItemDirect(0, ModItem.TIME_PROCESSOR.toStack(64));
            machine.injectAEPower(60000, Actionable.MODULATE);
            tick(machine, 320);
            helper.assertTrue(machine.getOutputInv().getStackInSlot(0).getCount() == 64,
                    "Full output receives no extra items");
            for (int slot = 0; slot < 3; slot++) {
                helper.assertTrue(machine.getInputInv().getStackInSlot(slot).getCount() == 4,
                        "Full output retains input slot " + slot);
            }
            double remaining = machine.getAECurrentPower();
            helper.assertTrue(Math.abs(remaining - 2400) < 0.001,
                    "Blocked completion pays only once");
            machine.getOutputInv().setItemDirect(0, ItemStack.EMPTY);
            tick(machine, 1);
            helper.assertTrue(ItemStack.matches(machine.getOutputInv().getStackInSlot(0),
                    ModItem.TIME_PROCESSOR.toStack(36)) && machine.getInputInv().isEmpty(),
                    "Cleared output resumes one batch with exact consumption");
            helper.assertTrue(Math.abs(machine.getAECurrentPower() - remaining) < 0.001,
                    "Resumed completion does not repay energy");
            tick(machine, 20);
            helper.assertTrue(machine.getOutputInv().getStackInSlot(0).getCount() == 36,
                    "No duplicate output after recovery");
            helper.succeed();
        });
    }
}
