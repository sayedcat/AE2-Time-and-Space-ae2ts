package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.AECapabilities;
import appeng.api.networking.GridHelper;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.injector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInjectorGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);
    private static TimeInjectorBlockEntity machine(GameTestHelper h) { return (TimeInjectorBlockEntity) h.getBlockEntity(POS); }
    private static void work(GameTestHelper h, TimeInjectorBlockEntity be, int ticks) {
        for (int i = 0; i < ticks; i++) TimeInjectorBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void batchTimingPowerAutomationPersistenceAndCancellation(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.runAtTickTime(25, () -> {
            var be = machine(h);
            var inv = be.inventory();
            var auto = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), Direction.UP);
            h.assertTrue(auto != null, "Machine must expose automation inventory");
            h.assertTrue(GridHelper.getNodeHost(h.getLevel(), be.getBlockPos()) == be, "AE capability must expose actual network node");
            h.assertTrue(inv.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "Reject inputs without a recipe");
            var remainder = auto.insertItem(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 300), false);
            h.assertTrue(remainder.getCount() == 44 && inv.getStackInSlot(0).getCount() == 256, "Buffer accepts exactly 256 inputs");
            h.assertTrue(auto.extractItem(0, 16, false).isEmpty(), "Automation must not remove unprocessed inputs");
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 16));
            work(h, be, 700);
            h.assertTrue(be.data.get(0) == 0 && inv.getStackInSlot(1).isEmpty() && be.data.get(3) == 2, "No power must pause without crafting");
            h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        });
        h.runAtTickTime(45, () -> {
            var be = machine(h);
            var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            if (be.mainNode().getGrid() != energy.getActionableNode().getGrid()) GridHelper.createConnection(be.mainNode().getNode(), energy.getActionableNode());
            var inv = be.inventory();
            inv.setStackInSlot(0, ItemStack.EMPTY);
            for (var input : new net.minecraft.world.item.Item[]{ModItem.FIXED_TIME_CIRCUIT.get()}) {
                inv.setStackInSlot(1, ItemStack.EMPTY);
                inv.setStackInSlot(0, new ItemStack(input, 16));
                work(h, be, 599);
                h.assertTrue(inv.getStackInSlot(1).isEmpty() && be.data.get(0) == 599, "Circuit batch must require all six hundred powered ticks");
                work(h, be, 1);
                h.assertTrue(inv.getStackInSlot(0).isEmpty() && inv.getStackInSlot(1).is(ModItem.TIME_INFUSED_CIRCUIT.get()) && inv.getStackInSlot(1).getCount() == 16,
                        "Sixteen fixed circuits must produce exactly sixteen infused circuits");
                h.assertTrue(be.automation().insertItem(1, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get()), false).getCount() == 1, "Output must reject automation insertions");
            }
            for (var block : new net.minecraft.world.level.block.Block[]{Ae2ts.TIME_CRYSTAL_BLOCK.get()}) {
                inv.setStackInSlot(1, ItemStack.EMPTY);
                inv.setStackInSlot(0, new ItemStack(block, 16));
                work(h, be, 1199);
                h.assertTrue(inv.getStackInSlot(1).isEmpty() && be.data.get(0) == 1199, "Block batch requires twelve hundred ticks");
                work(h, be, 1);
                h.assertTrue(inv.getStackInSlot(1).is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get()) && inv.getStackInSlot(1).getCount() == 16, "Block output must remain blocks");
            }
            inv.setStackInSlot(1, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 64));
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 16));
            work(h, be, 600);
            h.assertTrue(be.data.get(0) == 0 && be.data.get(3) == 3 && inv.getStackInSlot(0).getCount() == 16, "Full output must pause and preserve input");
            inv.setStackInSlot(1, ItemStack.EMPTY);
            work(h, be, 123);
            var tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
            var restored = new TimeInjectorBlockEntity(be.getBlockPos(), be.getBlockState());
            restored.setLevel(h.getLevel());
            restored.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(restored.data.get(0) == 123 && restored.data.get(1) == 600 && restored.data.get(2) == 16 && restored.inventory().getStackInSlot(0).getCount() == 16,
                    "Saved machine must restore inventory, batch and progress");
            restored.setRemoved();
            inv.extractItem(0, 1, false);
            h.assertTrue(be.data.get(0) == 0, "Removing input must cancel progress");
            work(h, be, 600);
            h.assertTrue(inv.getStackInSlot(1).getCount() == 15, "Changed input must craft only remaining fifteen");
            var extracted = be.automation().extractItem(1, 64, false);
            h.assertTrue(extracted.getCount() == 15 && inv.getStackInSlot(1).isEmpty(), "Automation must extract exact output");
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 4));
            inv.setStackInSlot(1, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 7));
            h.destroyBlock(POS);
            h.assertItemEntityCountIs(ModItem.FIXED_TIME_CIRCUIT.get(), POS, 3, 4);
            h.assertItemEntityCountIs(ModItem.TIME_INFUSED_CIRCUIT.get(), POS, 3, 7);
            h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bufferedInputUpgradesSaveOutputAndDrops(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS.relative(Direction.SOUTH), net.minecraft.world.level.block.Blocks.CHEST);
        h.runAtTickTime(40, () -> {
            var be = machine(h);
            var inv = be.inventory();
            inv.insertItem(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 256), false);
            h.assertTrue(inv.insertItem(2, new ItemStack(Items.DIRT), false).getCount() == 1, "Upgrade slot rejects ordinary items");
            for (int slot = 2; slot < 6; slot++) h.assertTrue(inv.insertItem(slot, new ItemStack(AEItems.SPEED_CARD.asItem(), 2), false).getCount() == 1, "Each independent upgrade slot accepts one card");
            be.toggleAutoOutput();
            h.assertTrue(be.outputMask() == 0, "Enabling a new machine must not select any output face");
            be.toggleOutputSide(1);
            var saved = be.saveWithoutMetadata(h.getLevel().registryAccess());
            var restored = new TimeInjectorBlockEntity(be.getBlockPos(), be.getBlockState());
            restored.setLevel(h.getLevel());
            restored.loadWithComponents(saved, h.getLevel().registryAccess());
            h.assertTrue(restored.inventory().getStackInSlot(0).getCount() == 256 && restored.speedMultiplier() == 16 && restored.inventory().getSlots() == 6,
                    "NBT must preserve 256 inputs and four upgrade cards");
            h.assertTrue(restored.autoOutput() && restored.outputMask() == 2, "Output settings must survive a world save");
            restored.setRemoved();
            var legacy = saved.copy();
            var oldInventory = legacy.getCompound("inventory");
            oldInventory.remove("LayoutVersion");
            var oldItems = oldInventory.getList("StoredItems", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = oldItems.size() - 1; i >= 0; i--) {
                int slot = oldItems.getCompound(i).getInt("Slot");
                if (slot == 2) oldItems.getCompound(i).putInt("StoredCount", 4);
                else if (slot > 2) oldItems.remove(i);
            }
            var migrated = new TimeInjectorBlockEntity(be.getBlockPos(), be.getBlockState());
            migrated.setLevel(h.getLevel()); migrated.loadWithComponents(legacy, h.getLevel().registryAccess());
            h.assertTrue(migrated.speedMultiplier() == 16, "Old stacked upgrade cards must migrate without loss");
            for (int slot = 2; slot < 6; slot++) h.assertTrue(migrated.inventory().getStackInSlot(slot).getCount() == 1, "Migration distributes one card per independent slot");
            migrated.setRemoved();
            be.toggleAutoOutput();
            work(h, be, 37);
            h.assertTrue(be.data.get(0) == 592 && inv.getStackInSlot(1).isEmpty(), "Four cards accelerate work by sixteen without early output");
            work(h, be, 1);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 240 && inv.getStackInSlot(1).getCount() == 16,
                    "A full buffer still consumes only sixteen per reaction");
            h.assertTrue(be.data.get(6) > 0, "Completed clock remains visibly lit");
            for (int slot = 2; slot < 6; slot++) inv.setStackInSlot(slot, ItemStack.EMPTY);
            inv.setStackInSlot(1, ItemStack.EMPTY);
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 16));
            work(h, be, 100);
            inv.insertItem(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 64), false);
            h.assertTrue(be.data.get(0) == 100 && be.data.get(2) == 16, "Adding queued materials must preserve the current reaction");
            work(h, be, 500);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 64 && inv.getStackInSlot(1).getCount() == 16, "Top-ups must wait for the next batch");
            inv.setStackInSlot(0, ItemStack.EMPTY);
            var chest = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos().relative(Direction.SOUTH), Direction.NORTH);
            h.assertTrue(chest != null, "Test chest exposes item storage");
            work(h, be, 1);
            h.assertTrue(inv.getStackInSlot(1).getCount() == 16 && chest.getStackInSlot(0).isEmpty(), "Disabled auto-output keeps finished items");
            h.assertTrue(be.automation(Direction.UP).extractItem(1, 64, true).isEmpty(), "Disabled faces reject extraction");
            h.assertTrue(be.automation(Direction.SOUTH).extractItem(1, 64, true).getCount() == 16, "Enabled back face allows extraction");
            be.toggleAutoOutput();
            work(h, be, 1);
            h.assertTrue(inv.getStackInSlot(1).isEmpty() && chest.getStackInSlot(0).getCount() == 16, "Auto-output pushes finished items into the configured neighbor");
            for (int slot = 0; slot < chest.getSlots(); slot++) chest.insertItem(slot, new ItemStack(Items.COBBLESTONE, 64), false);
            // Fill the first slot too: its previous circuit stack only accepts matching items.
            chest.insertItem(0, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 64), false);
            inv.setStackInSlot(1, new ItemStack(ModItem.TIME_INFUSED_CIRCUIT.get(), 8));
            work(h, be, 1);
            h.assertTrue(inv.getStackInSlot(1).getCount() == 8, "A full destination must retain all output");
            be.toggleAutoOutput();
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 256));
            for (int slot = 2; slot < 6; slot++) inv.setStackInSlot(slot, new ItemStack(AEItems.SPEED_CARD.asItem()));
            h.destroyBlock(POS);
            h.assertItemEntityCountIs(ModItem.FIXED_TIME_CIRCUIT.get(), POS, 3, 256);
            h.assertItemEntityCountIs(AEItems.SPEED_CARD.asItem(), POS, 3, 4);
            h.assertItemEntityCountIs(ModItem.TIME_INFUSED_CIRCUIT.get(), POS, 3, 8);
            h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void menuTransfersAndClockStages(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.runAtTickTime(25, () -> {
            var be = machine(h);
            var inv = be.inventory();
            var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                    new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "injector-menu-test"));
            var absolute = h.absolutePos(POS);
            player.setPos(absolute.getX() + 0.5, absolute.getY() + 0.5, absolute.getZ() + 0.5);
            player.getInventory().clearContent();
            var menu = new TimeInjectorMenu(1, player.getInventory(), be);
            h.assertTrue(menu.slots.get(0).getMaxStackSize(new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get())) == 256, "Menu accepts the full input buffer");
            inv.setStackInSlot(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 256));
            menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().getCount() == 64 && inv.getStackInSlot(0).getCount() == 192, "Left-click withdraws a legal stack without item loss");
            menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().isEmpty() && inv.getStackInSlot(0).getCount() == 256, "Putting carried items back restores all 256");
            menu.clicked(0, 1, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().getCount() == 64 && inv.getStackInSlot(0).getCount() == 192, "Right-click also caps oversized withdrawals");
            menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            menu.quickMoveStack(player, 0);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 192 && player.getInventory().getItem(8).getCount() == 64, "Shift-withdraw moves one normal stack");
            menu.quickMoveStack(player, 41);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 256 && player.getInventory().getItem(8).isEmpty(), "Shift-deposit replenishes the input buffer");
            player.getInventory().setItem(0, ItemStack.EMPTY);
            menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, player);
            h.assertTrue(player.getInventory().getItem(0).getCount() == 64 && inv.getStackInSlot(0).getCount() == 192, "Hotbar swap withdraws at most one normal stack");
            menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, player);
            h.assertTrue(player.getInventory().getItem(0).isEmpty() && inv.getStackInSlot(0).getCount() == 256, "Hotbar deposit loses no items");
            player.getInventory().setItem(0, new ItemStack(AEItems.SPEED_CARD.asItem(), 8));
            menu.quickMoveStack(player, 33);
            h.assertTrue(be.speedMultiplier() == 16 && player.getInventory().getItem(0).getCount() == 4, "Shift-click distributes cards among the four independent upgrade slots");
            for (int slot = 2; slot < 6; slot++) h.assertTrue(inv.getStackInSlot(slot).getCount() == 1 && menu.slots.get(slot).getMaxStackSize() == 1, "Upgrade slots contain at most one card each");
            menu.clicked(4, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().getCount() == 1 && inv.getStackInSlot(4).isEmpty() && be.speedMultiplier() == 8, "Removing one independent card reduces speed immediately");
            menu.clicked(4, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().isEmpty() && be.speedMultiplier() == 16, "Reinserting a card restores speed without loss");
            menu.setConfiguring(true);
            for (var slot : menu.slots) h.assertTrue(!slot.isActive(), "Configuration panel must hide all inventory slots");
            menu.setConfiguring(false);
            for (var slot : menu.slots) h.assertTrue(slot.isActive(), "Returning to machine must reactivate slots");
            int initialMask = be.outputMask();
            h.assertTrue(initialMask == 0, "New machines require manual output face selection");
            h.assertTrue(!menu.clickMenuButton(player, 14) && !menu.clickMenuButton(player, 16)
                    && be.outputMask() == initialMask, "Disabled auto-output must reject face changes and clearing");
            h.assertTrue(menu.clickMenuButton(player, 0) && be.autoOutput(), "Auto-output button changes server state");
            h.assertTrue(be.outputMask() == 0, "Enabling auto-output must leave every face unselected");
            h.assertTrue(menu.clickMenuButton(player, 14) && be.outputMask() == 16, "Face button changes only the chosen output bit");
            h.assertTrue(menu.clickMenuButton(player, 16) && be.outputMask() == 0, "Clear button disables all output faces");
            h.assertTrue(menu.clickMenuButton(player, 0) && !be.autoOutput(), "Auto-output may be disabled again");
            h.assertTrue(!menu.clickMenuButton(player, 14) && be.outputMask() == 0,
                    "Hidden face controls must stop accepting clicks after auto-output is disabled");
            h.assertTrue(menu.clickMenuButton(player, 0) && be.autoOutput(), "Re-enable auto-output after validation");
            h.assertTrue(!menu.clickMenuButton(player, 999), "Unknown configuration buttons are rejected");
            be.data.set(1, 600); be.data.set(6, 0);
            for (int stage = 0; stage < 6; stage++) {
                be.data.set(0, stage * 100);
                h.assertTrue(menu.clockStage() == stage, "Clock must light exactly one clockwise sector per sixth of a reaction");
            }
            be.data.set(6, 6);
            h.assertTrue(menu.clockStage() == 6, "Completion lights the full circle");
            player.setPos(absolute.getX() + 30, absolute.getY(), absolute.getZ());
            h.assertTrue(!menu.clickMenuButton(player, 0) && be.autoOutput(), "Distant players cannot alter machine settings");
            h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 750)
    public static void serverTickerProcessesCircuits(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(30, () -> machine(h).inventory().insertItem(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 16), false));
        h.runAtTickTime(620, () -> h.assertTrue(machine(h).inventory().getStackInSlot(1).isEmpty(), "Natural ticker must not craft before thirty seconds"));
        h.succeedWhen(() -> {
            var be = machine(h);
            h.assertTrue(be.inventory().getStackInSlot(1).is(ModItem.TIME_INFUSED_CIRCUIT.get()) && be.inventory().getStackInSlot(1).getCount() == 16, "Server ticker must complete the full batch through a real AE power connection");
        });
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void removedCrystalRecipesRejectInputsAndPreserveOldInventory(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(40, () -> {
            var be = machine(h);
            var removed = new java.util.ArrayList<net.minecraft.world.item.Item>(java.util.List.of(
                    AEItems.CERTUS_QUARTZ_CRYSTAL.asItem(), AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem(),
                    AEItems.FLUIX_CRYSTAL.asItem(), AEBlocks.QUARTZ_BLOCK.asItem(), AEBlocks.FLUIX_BLOCK.asItem()));
            if (net.neoforged.fml.ModList.get().isLoaded("ae2cs")) removed.add(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("ae2cs:charged_certus_quartz_block")));
            for (var item : removed) {
                var input = new ItemStack(item, 16);
                h.assertFalse(be.inventory().isItemValid(0, input), "Removed ingredient must not enter the input slot: " + item);
                h.assertTrue(be.automation().insertItem(0, input, false).getCount() == 16,
                        "Automation must return the complete rejected stack");
                // Simulate a saved in-progress batch from before the recipes were removed.
                be.inventory().setStackInSlot(0, input.copy());
                var saved = be.saveWithoutMetadata(h.getLevel().registryAccess());
                saved.putInt("progress", 599); saved.putInt("duration", 600); saved.putInt("batchSize", 16);
                saved.put("batchInput", input.copyWithCount(1).save(h.getLevel().registryAccess()));
                saved.putString("recipe", "ae2ts:time_injection/certus_quartz_crystal");
                be.loadWithComponents(saved, h.getLevel().registryAccess());
                work(h, be, 1200);
                h.assertTrue(be.data.get(0) == 0 && be.data.get(2) == 0 && be.inventory().getStackInSlot(1).isEmpty(),
                        "An old batch must stop without generating time crystals");
                var returned = be.inventory().extractItem(0, 16, false);
                h.assertTrue(returned.is(item) && returned.getCount() == 16,
                        "All old ingredients must remain available for manual retrieval");
            }
            h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void optionalModRecipesLoadConditionally(GameTestHelper h) {
        var manager = h.getLevel().getRecipeManager();
        for (String mod : new String[]{"ae2cs", "ae2lt", "extendedae"}) {
            boolean installed = net.neoforged.fml.ModList.get().isLoaded(mod);
            var recipe = manager.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts", "compat/" + mod + "/time_processor"));
            h.assertTrue(recipe.isPresent() == installed, "Processor compatibility must follow mod presence: " + mod);
            if (recipe.isPresent()) {
                var output = recipe.get().value().getResultItem(h.getLevel().registryAccess());
                int expected = mod.equals("ae2cs") ? 32 : mod.equals("ae2lt") ? 36 : 4;
                h.assertTrue(output.is(ModItem.TIME_PROCESSOR.get()) && output.getCount() == expected, "Native serializer must load exact batch output: " + mod);
            }
        }
        var chargedRecipe = manager.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts", "time_injection/charged_certus_quartz_block"));
        h.assertTrue(chargedRecipe.isEmpty(), "Charged certus block injection must remain removed even when AE2CS is installed");
        h.succeed();
    }
}
