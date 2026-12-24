package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.transform.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeTransformGameTests {
    private static TimeCrystalDisplay display(GameTestHelper h) {
        return h.getLevel().getEntitiesOfClass(TimeCrystalDisplay.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(0, 0, 0))).inflate(7))
                .stream().filter(e -> !e.isRemoved()).findFirst().orElseThrow();
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void vanillaCrystalsCannotBePlacedAndOldDisplaysRemainRetrievable(GameTestHelper h) {
        var support = new BlockPos(2, 1, 2);
        h.setBlock(support, Blocks.STONE);
        var player = GameTestPlayers.create(h);
        player.setShiftKeyDown(true);
        var absolute = h.absolutePos(support);
        for (var item : new Item[]{AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(),
                AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem(), AEItems.FLUIX_CRYSTAL.asItem()}) {
            for (var face : Direction.values()) {
                var stack = new ItemStack(item, 64);
                var hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
                h.assertFalse(TimeTransformPlacement.place(player, stack, hit), "Vanilla crystals must no longer place on any face");
                h.assertTrue(stack.getCount() == 64, "Rejected placement must not consume a crystal");
            }
            var old = new TimeCrystalDisplay(h.getLevel(), absolute, Direction.UP, new ItemStack(item));
            var saved = new CompoundTag();
            old.save(saved);
            saved.putInt("TimeElapsed", 1199);
            saved.putString("TimeRecipe", "ae2ts:transform/certus_quartz_crystal");
            var loaded = (TimeCrystalDisplay) EntityType.loadEntityRecursive(saved, h.getLevel(), e -> e);
            h.assertTrue(loaded != null, "Old placed crystal must load");
            h.getLevel().addFreshEntity(loaded);
            for (int i = 0; i < 1200; i++) loaded.tick();
            h.assertTrue(!loaded.isConverted() && loaded.elapsedTicks() == 0 && loaded.getItem().is(item),
                    "Previously placed crystals must stop converting and retain their original item");
            loaded.interact(player, InteractionHand.MAIN_HAND);
            h.assertTrue(loaded.isRemoved() && player.getInventory().countItem(item) == 1,
                    "Previously placed crystals must still be retrievable");
        }
        h.succeed();
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void timeTransformation(GameTestHelper h) {
        BlockPos support = new BlockPos(2, 1, 2);
        h.setBlock(support, Blocks.STONE);
        var player = GameTestPlayers.create(h);
        player.setShiftKeyDown(true);
        BlockPos absolute = h.absolutePos(support);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
        h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(TimeTransformRegistration.TYPE.get()).size() == 1,
                "Only the circuit transformation recipe must remain");
        for (Item input : new Item[]{ModItem.FIXED_TIME_CIRCUIT.get()}) {
            Item output = ModItem.TIME_INFUSED_CIRCUIT.get();
            ItemStack stack = new ItemStack(input, 64);
            h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must place circuit on stone");
            h.assertTrue(stack.getCount() == 63, "Placement must consume exactly one from a stack of 64");
            h.assertFalse(TimeTransformPlacement.place(player, stack, hit), "Cannot overlap circuits on a face");
            h.assertTrue(stack.getCount() == 63, "Rejected overlap must not consume items");
            var circuit = display(h);
            h.assertTrue(circuit.isInvisible() && circuit.getItem().getCount() == 1, "Display must contain one circuit and no frame");
            for (int i = 0; i < 1199; i++) circuit.tick();
            h.assertTrue(circuit.getItem().is(input), "Crystal must not convert before 1200 ticks");
            circuit.tick();
            h.assertTrue(circuit.isConverted() && circuit.getItem().is(output), "Crystal must convert at exactly 60 seconds");
            for (int i = 0; i < 10; i++) circuit.tick();
            h.assertTrue(circuit.getItem().getCount() == 1, "Conversion must never multiply result");
            player.setShiftKeyDown(false);
            int before = player.getInventory().countItem(output);
            circuit.interact(player, InteractionHand.MAIN_HAND);
            h.assertTrue(player.getInventory().countItem(output) == before + 1, "Right-click must put the finished circuit directly in inventory");
            h.assertTrue(circuit.isRemoved() && circuit.getItem().isEmpty(), "Taking the result must remove the display");
            circuit.interact(player, InteractionHand.OFF_HAND);
            h.assertTrue(player.getInventory().countItem(output) == before + 1, "Repeated clicks must not duplicate results");
            player.setShiftKeyDown(true);
        }
        ItemStack stack = new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 64);
        h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must place another circuit");
        var circuit = display(h);
        for (int i = 0; i < 600; i++) circuit.tick();
        circuit.interact(player, InteractionHand.MAIN_HAND);
        h.assertTrue(circuit.isRemoved(), "Early retrieval must cancel conversion");
        for (int i = 0; i < 1300; i++) circuit.tick();
        h.assertTrue(circuit.getItem().isEmpty(), "Cancelled entity must never generate a result");
        h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must be able to place again");
        circuit = display(h);
        h.assertTrue(circuit.elapsedTicks() == 0, "Replaced circuit must start at zero");
        for (int i = 0; i < 400; i++) circuit.tick();
        CompoundTag saved = new CompoundTag();
        circuit.save(saved);
        circuit.discard();
        var loaded = (TimeCrystalDisplay) EntityType.loadEntityRecursive(saved, h.getLevel(), e -> e);
        h.assertTrue(loaded != null && loaded.elapsedTicks() == 400, "Save/reload must preserve elapsed ticks");
        h.getLevel().addFreshEntity(loaded);
        for (int i = 0; i < 799; i++) loaded.tick();
        h.assertFalse(loaded.isConverted(), "Reload must not finish early");
        loaded.tick();
        h.assertTrue(loaded.isConverted(), "Reload must finish at total 1200 ticks");
        loaded.interact(player, InteractionHand.MAIN_HAND);

        h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must place for full inventory test");
        var fullInventoryDisplay = display(h);
        for (int i = 0; i < 1200; i++) fullInventoryDisplay.tick();
        for (int i = 0; i < player.getInventory().items.size(); i++) player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        player.setShiftKeyDown(false);
        fullInventoryDisplay.interact(player, InteractionHand.MAIN_HAND);
        h.assertFalse(fullInventoryDisplay.isRemoved(), "Full inventory must leave the completed circuit on the block");
        h.assertTrue(fullInventoryDisplay.getItem().is(ModItem.TIME_INFUSED_CIRCUIT.get()), "Full inventory must retain the time circuit");
        player.getInventory().setItem(0, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 63));
        fullInventoryDisplay.interact(player, InteractionHand.MAIN_HAND);
        h.assertTrue(fullInventoryDisplay.isRemoved() && player.getInventory().getItem(0).getCount() == 64, "Retrieval must merge into an existing stack even without an empty slot");
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must place for empty slot test");
        var emptySlotDisplay = display(h);
        for (int i = 0; i < 1200; i++) emptySlotDisplay.tick();
        for (int i = 0; i < player.getInventory().items.size(); i++) player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        player.getInventory().setItem(9, ItemStack.EMPTY);
        player.setShiftKeyDown(false);
        emptySlotDisplay.interact(player, InteractionHand.MAIN_HAND);
        h.assertTrue(emptySlotDisplay.isRemoved() && player.getInventory().getItem(9).is(ModItem.TIME_INFUSED_CIRCUIT.get()), "Retrieval must use an available main-inventory slot");
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        h.assertFalse(TimeTransformPlacement.place(player, stack, hit), "Normal right-click must not place");
        player.setShiftKeyDown(true);
        h.assertFalse(TimeTransformPlacement.place(player, new ItemStack(Items.DIAMOND), hit), "Unsupported items must not place");
        for (var block : new net.minecraft.world.level.block.Block[]{Blocks.CHEST, Blocks.FURNACE, Blocks.CRAFTING_TABLE, Blocks.ANVIL}) {
            h.setBlock(support, block);
            h.assertFalse(TimeTransformPlacement.place(player, stack, hit), "Work blocks must reject circuits: " + block);
        }
        h.setBlock(support, Blocks.STONE);
        for (Direction face : Direction.values()) {
            BlockHitResult faceHit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
            h.assertTrue(TimeTransformPlacement.place(player, stack, faceHit), "Must place on block face " + face);
            var placed = display(h);
            placed.interact(player, InteractionHand.MAIN_HAND);
        }
        h.assertTrue(TimeTransformPlacement.place(player, stack, hit), "Must place for support break test");
        var brokenSupport = display(h);
        h.setBlock(support, Blocks.AIR);
        brokenSupport.tick();
        h.assertTrue(brokenSupport.isRemoved() && brokenSupport.getItem().isEmpty(), "Breaking support must drop item and remove timer");
        h.succeed();
    }
}
