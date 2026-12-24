package org.ae2ts.ae2ts;

import java.util.ArrayList;
import java.util.List;
import appeng.api.config.LockCraftingMode;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionHost;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.provider.*;
import org.ae2ts.ae2ts.injector.*;
import org.ae2ts.ae2ts.engraver.TimeEngraverRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConjugateRemoteGameTests {
    private static final BlockPos PROVIDER = new BlockPos(2, 1, 1);
    private static final BlockPos FIRST = new BlockPos(4, 1, 1), SECOND = new BlockPos(4, 1, 3);
    private static final BlockPos UNCONNECTED = new BlockPos(4, 3, 4), WRONG = new BlockPos(4, 1, 4);

    private record Fixture(PatternProviderBlockEntity be, ConjugatePatternProviderLogic logic,
            TimeInjectorBlockEntity first, TimeInjectorBlockEntity second, IPatternDetails pattern) {}

    private static void setup(GameTestHelper h, boolean extended, java.util.function.Consumer<Fixture> test) {
        setup(h, extended, true, test);
    }

    private static void setup(GameTestHelper h, boolean extended, boolean bridge, java.util.function.Consumer<Fixture> test) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER, extended ? ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()
                : ConjugatePatternProviderRegistration.BLOCK.get());
        for (var pos : List.of(FIRST, SECOND, UNCONNECTED)) h.setBlock(pos, TimeInjectorRegistration.BLOCK.get());
        h.setBlock(WRONG, TimeEngraverRegistration.BLOCK.get());
        h.runAtTickTime(5, () -> {
            var energy = GridHelper.getNodeHost(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))).getGridNode(Direction.EAST);
            for (var pos : List.of(FIRST, SECOND)) {
                var machine = (TimeInjectorBlockEntity) h.getBlockEntity(pos);
                GridHelper.createConnection(energy, machine.mainNode().getNode());
            }
            var wrong = (org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) h.getBlockEntity(WRONG);
            GridHelper.createConnection(energy, wrong.mainNode().getNode());
        });
        h.runAtTickTime(100, () -> {
            var be = (PatternProviderBlockEntity) h.getBlockEntity(PROVIDER);
            var logic = (ConjugatePatternProviderLogic) be.getLogic();
            logic.getMachineMarker().setItemDirect(0, TimeInjectorRegistration.ITEM.toStack());
            h.assertFalse(logic.isNetworkBridge(), "Newly placed providers start in normal mode even after marking a machine");
            logic.setNetworkBridge(bridge);
            var encoded = PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get()), 1)),
                    List.of(new GenericStack(AEItemKey.of(Item.ModItem.TIME_INFUSED_CIRCUIT.get()), 1)));
            logic.getPatternInv().setItemDirect(logic.getPatternInv().size() - 1, encoded);
            logic.updatePatterns();
            var pattern = PatternDetailsHelper.decodePattern(encoded, h.getLevel());
            test.accept(new Fixture(be, logic, (TimeInjectorBlockEntity) h.getBlockEntity(FIRST),
                    (TimeInjectorBlockEntity) h.getBlockEntity(SECOND), pattern));
        });
    }
    private static KeyCounter[] input(long amount) {
        var input = new KeyCounter(); input.add(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get()), amount);
        return new KeyCounter[]{input};
    }
    private static int count(TimeInjectorBlockEntity machine) { return machine.inventory().getStackInSlot(0).getCount(); }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void pendingDeliverySurvivesReloadAndCannotSwitchMachineTypes(GameTestHelper h) {
        setup(h, false, f -> {
            var registries = h.getLevel().registryAccess();
            var saved = new net.minecraft.nbt.CompoundTag(); f.logic.writeToNBT(saved, registries);
            var list = new net.minecraft.nbt.ListTag(); var delivery = new net.minecraft.nbt.CompoundTag();
            delivery.putString("dimension", h.getLevel().dimension().location().toString());
            delivery.putLong("pos", f.first.getBlockPos().asLong()); delivery.putString("block", "ae2ts:time_injector");
            delivery.putInt("face", Direction.UP.ordinal());
            var stacks = new net.minecraft.nbt.ListTag();
            stacks.add(GenericStack.writeTag(registries, new GenericStack(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get()), 300)));
            delivery.put("stacks", stacks); list.add(delivery); saved.put("Ae2tsRemoteDeliveries", list);
            f.logic.readFromNBT(saved, registries);
            f.logic.getMachineMarker().setItemDirect(0, TimeEngraverRegistration.ITEM.toStack());
            f.logic.setNetworkBridge(false);
            f.logic.onMainNodeStateChanged();
            h.runAfterDelay(25, () -> {
                h.assertTrue(count(f.first) == 256 && f.logic.pendingFor(f.first).get(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get())) == 44
                        && f.logic.isBusy() && !f.logic.isNetworkBridge(), "Switching to normal mode retains the already accepted remote remainder");
                h.assertTrue(((org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) h.getBlockEntity(WRONG)).inventory().getStackInSlot(0).isEmpty(),
                        "Changing the marker never redirects pending ingredients to another machine type");
                var persisted = new net.minecraft.nbt.CompoundTag(); f.logic.writeToNBT(persisted, registries);
                f.logic.readFromNBT(persisted, registries);
                var drops = new ArrayList<ItemStack>(); f.logic.addDrops(drops);
                h.assertTrue(drops.stream().filter(stack -> stack.is(Item.ModItem.FIXED_TIME_CIRCUIT.get())).mapToInt(ItemStack::getCount).sum() == 44,
                        "Breaking drops only the buffered remainder, without duplicating the inserted 256 items");
                f.first.inventory().setStackInSlot(0, ItemStack.EMPTY); f.logic.onMainNodeStateChanged();
                h.runAfterDelay(25, () -> {
                    h.assertTrue(count(f.first) == 44 && !f.logic.isBusy() && !f.logic.isNetworkBridge(),
                            "Saved remainder resumes exactly once while the provider remains in normal mode");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void normalAndBridgeMenuSwitchBaseProvider(GameTestHelper h) { modeSwitch(h, false); }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void normalAndBridgeMenuSwitchExtendedProvider(GameTestHelper h) { modeSwitch(h, true); }

    private static void modeSwitch(GameTestHelper h, boolean extended) {
        setup(h, extended, false, f -> {
            h.setBlock(3, 1, 1, net.minecraft.world.level.block.Blocks.CHEST);
            var chest = h.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                    h.absolutePos(new BlockPos(3, 1, 1)), Direction.WEST);
            h.assertTrue(f.logic.hasMachineMarker() && f.logic.remoteTargets().isEmpty(), "Normal mode ignores an installed marker");
            h.assertTrue(f.logic.pushPattern(f.pattern, input(1)) && chest.getStackInSlot(0).getCount() == 1
                    && count(f.first) + count(f.second) == 0, "Normal mode only sends to the actual adjacent chest");
            var player = GameTestPlayers.create(h);
            try {
                player.setPos(f.be.getBlockPos().getX() + .5, f.be.getBlockPos().getY() + .5, f.be.getBlockPos().getZ() + .5);
                f.be.openMenu(player, appeng.menu.locator.MenuLocators.forBlockEntity(f.be));
                var menu = (ConjugatePatternProviderMenu) player.containerMenu;
                h.assertFalse(menu.isNetworkBridge(), "The menu initially synchronizes normal mode");
                if (menu instanceof ExtendedConjugatePatternProviderMenu paged) paged.selectPage(1);
                menu.receiveClientAction(ConjugatePatternProviderMenu.TOGGLE_MODE, null);
                h.assertTrue(menu.isNetworkBridge() && f.logic.isNetworkBridge(), "The actual registered client action enables network bridge");
                h.assertTrue(f.logic.pushPattern(f.pattern, input(4)) && count(f.first) == 2 && count(f.second) == 2
                        && chest.getStackInSlot(0).getCount() == 1, "Bridge mode distributes the same batch to distant marked machines and ignores the chest");
                if (menu instanceof ExtendedConjugatePatternProviderMenu paged)
                    h.assertTrue(paged.getCurrentPage() == 1, "Mode switches preserve the extended provider's current page");
                var registries = h.getLevel().registryAccess();
                var saved = new net.minecraft.nbt.CompoundTag(); f.logic.writeToNBT(saved, registries);
                f.logic.setNetworkBridge(false); f.logic.readFromNBT(saved, registries);
                h.assertTrue(f.logic.isNetworkBridge(), "Bridge mode survives reload");
                menu.receiveClientAction(ConjugatePatternProviderMenu.TOGGLE_MODE, null);
                h.assertTrue(!menu.isNetworkBridge() && !f.logic.isNetworkBridge() && f.logic.hasMachineMarker(),
                        "A second click returns to normal mode without clearing the marker");
                h.assertTrue(f.logic.pushPattern(f.pattern, input(1)) && chest.getStackInSlot(0).getCount() == 2
                        && count(f.first) + count(f.second) == 4, "Normal routing resumes immediately after switching back");
                saved = new net.minecraft.nbt.CompoundTag(); f.logic.writeToNBT(saved, registries);
                f.logic.setNetworkBridge(true); f.logic.readFromNBT(saved, registries);
                h.assertFalse(f.logic.isNetworkBridge(), "Explicit normal mode survives reload despite a retained marker");
                saved.remove("Ae2tsNetworkBridge"); f.logic.readFromNBT(saved, registries);
                h.assertTrue(f.logic.isNetworkBridge(), "Old saves with a marker retain their previous remote behavior");
                f.logic.getMachineMarker().clear(); f.logic.writeToNBT(saved, registries); saved.remove("Ae2tsNetworkBridge");
                f.logic.readFromNBT(saved, registries);
                h.assertFalse(f.logic.isNetworkBridge(), "Old saves without a marker retain normal behavior");
                f.logic.setNetworkBridge(true);
                h.assertFalse(f.logic.pushPattern(f.pattern, input(1)), "An empty bridge marker cannot fall through to an adjacent chest");
            } finally {
                player.closeContainer(); h.getLevel().getServer().getPlayerList().remove(player);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void bothVariantsSplitSameBatchAndExcludeOtherNetworks(GameTestHelper h) {
        setup(h, true, f -> {
            h.assertTrue(f.logic.remoteTargets().size() == 12, "Only the two live matching machines are selected, with six candidate faces each");
            var inputs = input(7);
            h.assertTrue(f.logic.pushPattern(f.pattern, inputs), "A seven-operation batch can be delivered remotely");
            h.assertTrue(count(f.first) > 0 && count(f.second) > 0 && count(f.first) + count(f.second) == 7,
                    "The same batch is split across both nonadjacent machines, conserving every ingredient");
            h.assertTrue(count((TimeInjectorBlockEntity) h.getBlockEntity(UNCONNECTED)) == 0
                            && ((org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity) h.getBlockEntity(WRONG)).inventory().getStackInSlot(0).isEmpty(),
                    "A disconnected matching machine and a connected different type receive nothing");
            f.first.inventory().setStackInSlot(0, ItemStack.EMPTY);
            f.second.inventory().setStackInSlot(0, ItemStack.EMPTY);
            h.assertTrue(f.logic.pushPattern(f.pattern, input(1)) && f.logic.pushPattern(f.pattern, input(1)),
                    "Individual CPU pushes are also accepted");
            h.assertTrue(count(f.first) == 1 && count(f.second) == 1, "Successive one-operation pushes rotate between machines");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void fullTargetsBlockingLocksAndRejectedInputRemainCorrect(GameTestHelper h) {
        setup(h, false, f -> {
            f.first.inventory().setStackInSlot(0, new ItemStack(Item.ModItem.FIXED_TIME_CIRCUIT.get(), 256));
            h.assertTrue(f.logic.pushPattern(f.pattern, input(8)) && count(f.first) == 256 && count(f.second) == 8,
                    "Full targets are skipped and complete shares go to available capacity");
            f.second.inventory().setStackInSlot(0, new ItemStack(Item.ModItem.FIXED_TIME_CIRCUIT.get(), 256));
            var rejected = input(3);
            h.assertFalse(f.logic.pushPattern(f.pattern, rejected), "No space rejects the complete batch");
            h.assertTrue(rejected[0].get(AEItemKey.of(Item.ModItem.FIXED_TIME_CIRCUIT.get())) == 3,
                    "A rejected batch leaves CPU-owned ingredients untouched");
            f.first.inventory().setStackInSlot(0, new ItemStack(Item.ModItem.FIXED_TIME_CIRCUIT.get(), 240));
            f.second.inventory().setStackInSlot(0, new ItemStack(Item.ModItem.FIXED_TIME_CIRCUIT.get(), 255));
            h.assertTrue(f.logic.pushPattern(f.pattern, input(10)) && count(f.first) + count(f.second) == 505,
                    "Unequal capacities redistribute the second machine's excess share to the first");
            f.be.getConfigManager().putSetting(Settings.BLOCKING_MODE, YesNo.YES);
            h.assertFalse(f.logic.pushPattern(f.pattern, input(1)), "Blocking mode checks marked machines too");
            f.be.getConfigManager().putSetting(Settings.BLOCKING_MODE, YesNo.NO);
            f.be.getConfigManager().putSetting(Settings.LOCK_CRAFTING_MODE, LockCraftingMode.LOCK_UNTIL_RESULT);
            f.first.inventory().setStackInSlot(0, ItemStack.EMPTY); f.second.inventory().setStackInSlot(0, ItemStack.EMPTY);
            h.assertTrue(f.logic.pushPattern(f.pattern, input(1)), "The first push is allowed before the result lock");
            h.assertFalse(f.logic.pushPattern(f.pattern, input(1)), "Remote success sets the original AE2 crafting lock");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void markerIsGhostValidatedSynchronizedAndSaved(GameTestHelper h) {
        setup(h, false, f -> {
            var player = GameTestPlayers.create(h);
            try {
                player.setPos(f.be.getBlockPos().getX() + .5, f.be.getBlockPos().getY() + .5, f.be.getBlockPos().getZ() + .5);
                f.be.openMenu(player, appeng.menu.locator.MenuLocators.forBlockEntity(f.be));
                var menu = (ConjugatePatternProviderMenu) player.containerMenu;
                var marker = menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();
                menu.setCarried(TimeInjectorRegistration.ITEM.toStack(64));
                menu.doAction(player, appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN, marker.index, 0);
                h.assertTrue(menu.getCarried().getCount() == 64 && marker.getItem().getCount() == 1,
                        "Marking copies one filter item without taking it from the cursor");
                menu.setCarried(new ItemStack(Items.DIRT)); menu.doAction(player, appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN, marker.index, 0);
                h.assertTrue(marker.getItem().is(TimeInjectorRegistration.ITEM.get()), "Nonmachine items cannot replace the marker");
                h.assertFalse(ConjugatePatternProviderLogic.isMachineItem(ConjugatePatternProviderRegistration.ITEM.toStack())
                        || ConjugatePatternProviderLogic.isMachineItem(AEBlocks.INTERFACE.stack()), "Providers and interfaces cannot be machine markers");
                var saved = f.be.saveWithoutMetadata(h.getLevel().registryAccess());
                var restored = new ConjugatePatternProviderBlockEntity(f.be.getBlockPos(), f.be.getBlockState());
                restored.setLevel(h.getLevel());
                try {
                    restored.loadWithComponents(saved, h.getLevel().registryAccess());
                    h.assertTrue(((ConjugatePatternProviderLogic) restored.getLogic()).getMachineMarker().getStackInSlot(0)
                            .is(TimeInjectorRegistration.ITEM.get()), "The marker survives save/reload");
                    var drops = new ArrayList<ItemStack>(); restored.addAdditionalDrops(h.getLevel(), f.be.getBlockPos(), drops);
                    h.assertTrue(drops.stream().noneMatch(stack -> stack.is(TimeInjectorRegistration.ITEM.get())),
                            "A ghost marker never creates an extra machine item on breaking");
                } finally { restored.setRemoved(); }
                menu.setCarried(ItemStack.EMPTY); menu.doAction(player, appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN, marker.index, 0);
                h.assertTrue(marker.getItem().isEmpty() && !f.logic.hasMachineMarker(), "Empty cursor clears the machine filter");
                h.assertFalse(f.logic.pushPattern(f.pattern, input(1)), "Bridge mode with no marker has no destination");
            } finally {
                player.closeContainer(); h.getLevel().getServer().getPlayerList().remove(player);
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void remoteInscribersKeepCompleteIngredientSets(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER, ConjugatePatternProviderRegistration.BLOCK.get());
        for (var pos : List.of(FIRST, SECOND)) h.setBlock(pos, AEBlocks.INSCRIBER.block());
        h.runAtTickTime(5, () -> {
            var energy = GridHelper.getNodeHost(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))).getGridNode(Direction.EAST);
            for (var pos : List.of(FIRST, SECOND)) GridHelper.createConnection(energy, ((IActionHost) h.getBlockEntity(pos)).getActionableNode());
        });
        h.runAtTickTime(100, () -> {
            var logic = (ConjugatePatternProviderLogic) ((PatternProviderBlockEntity) h.getBlockEntity(PROVIDER)).getLogic();
            logic.getMachineMarker().setItemDirect(0, AEBlocks.INSCRIBER.stack());
            logic.setNetworkBridge(true);
            var materials = List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT), 1),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT), 1), new GenericStack(AEItemKey.of(Items.REDSTONE), 1));
            var encoded = PatternDetailsHelper.encodeProcessingPattern(materials,
                    List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR), 1)));
            logic.getPatternInv().setItemDirect(0, encoded); logic.updatePatterns();
            var pattern = PatternDetailsHelper.decodePattern(encoded, h.getLevel());
            var inputs = new KeyCounter[pattern.getInputs().length];
            for (int i = 0; i < inputs.length; i++) {
                inputs[i] = new KeyCounter(); var stack = pattern.getInputs()[i].getPossibleInputs()[0];
                inputs[i].add(stack.what(), stack.amount() * pattern.getInputs()[i].getMultiplier() * 2);
            }
            h.assertTrue(logic.pushPattern(pattern, inputs), "A two-operation processor batch reaches remote inscribers");
            for (var pos : List.of(FIRST, SECOND)) {
                var inv = ((InscriberBlockEntity) h.getBlockEntity(pos)).getInternalInventory();
                for (int slot = 0; slot < 3; slot++) h.assertTrue(inv.getStackInSlot(slot).getCount() == 1,
                        "Every inscriber receives its own complete board/silicon/redstone set");
            }
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void optionalCrystalAssemblersSplitFourfoldRecipes(GameTestHelper h) {
        var id = net.minecraft.resources.ResourceLocation.parse("extendedae:crystal_assembler");
        if (!net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(id)) { h.succeed(); return; }
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id);
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(PROVIDER, ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
        for (var pos : List.of(FIRST, SECOND)) h.setBlock(pos, block);
        h.runAtTickTime(5, () -> {
            var energy = GridHelper.getNodeHost(h.getLevel(), h.absolutePos(new BlockPos(1, 1, 1))).getGridNode(Direction.EAST);
            for (var pos : List.of(FIRST, SECOND)) GridHelper.createConnection(energy, ((IActionHost) h.getBlockEntity(pos)).getActionableNode());
        });
        h.runAtTickTime(100, () -> {
            var logic = (ConjugatePatternProviderLogic) ((PatternProviderBlockEntity) h.getBlockEntity(PROVIDER)).getLogic();
            logic.getMachineMarker().setItemDirect(0, new ItemStack(block));
            logic.setNetworkBridge(true);
            var encoded = PatternDetailsHelper.encodeProcessingPattern(List.of(
                    new GenericStack(AEItemKey.of(Item.ModItem.TIME_INFUSED_CIRCUIT.get()), 4),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT), 4),
                    new GenericStack(AEItemKey.of(Items.REDSTONE), 4)),
                    List.of(new GenericStack(AEItemKey.of(Item.ModItem.TIME_PROCESSOR.get()), 4)));
            logic.getPatternInv().setItemDirect(71, encoded); logic.updatePatterns();
            var pattern = PatternDetailsHelper.decodePattern(encoded, h.getLevel());
            var inputs = new KeyCounter[pattern.getInputs().length];
            for (int i = 0; i < inputs.length; i++) {
                var stack = pattern.getInputs()[i].getPossibleInputs()[0]; inputs[i] = new KeyCounter();
                inputs[i].add(stack.what(), stack.amount() * pattern.getInputs()[i].getMultiplier() * 3);
            }
            h.assertTrue(logic.pushPattern(pattern, inputs), "An actual optional EAE machine receives remote batches");
            long total = 0;
            for (var pos : List.of(FIRST, SECOND)) {
                var contents = org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.machineContents(h.getBlockEntity(pos));
                long circuit = contents.get(AEItemKey.of(Item.ModItem.TIME_INFUSED_CIRCUIT.get()));
                h.assertTrue(circuit > 0 && circuit % 4 == 0 && contents.get(AEItemKey.of(AEItems.SILICON_PRINT)) == circuit
                        && contents.get(AEItemKey.of(Items.REDSTONE)) == circuit,
                        "Each assembler receives complete fourfold recipe groups");
                total += circuit;
            }
            h.assertTrue(total == 12, "Three fourfold operations keep exactly twelve of each ingredient");
            h.succeed();
        });
    }
}
