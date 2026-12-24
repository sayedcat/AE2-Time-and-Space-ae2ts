package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration;
import org.ae2ts.ae2ts.logic.*;
import org.ae2ts.ae2ts.request.NetworkRequestRule;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LogicGateGameTests {
    @GameTest(template = "empty", batch = "logicChannels", timeoutTicks = 240)
    public static void everyFaceCarriesEightChannelsAndGateConsumesNone(GameTestHelper h) {
        var level = h.getLevel();
        var gates = new java.util.ArrayList<SpacetimeLogicGateBlockEntity>();
        var consumers = new java.util.ArrayList<java.util.List<appeng.api.networking.IManagedGridNode>>();
        var origin = h.absolutePos(new BlockPos(0, 8, 0));
        for (int x = (origin.getX() - 16) >> 4; x <= (origin.getX() + 80) >> 4; x++)
            for (int z = (origin.getZ() - 16) >> 4; z <= (origin.getZ() + 16) >> 4; z++) {
                level.setChunkForced(x, z, true); level.getChunk(x, z);
            }
        for (int i = 0; i < 6; i++) {
            var pos = origin.offset(i * 12, 0, 0); var side = Direction.values()[i];
            level.setBlock(pos, SpacetimeLogicGateRegistration.BLOCK.get().defaultBlockState(), 3);
            gates.add((SpacetimeLogicGateBlockEntity) level.getBlockEntity(pos));
            level.setBlock(pos.relative(side), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
            level.setBlock(pos.relative(side, 2), AEBlocks.CONTROLLER.block().defaultBlockState(), 3);
            consumers.add(new java.util.ArrayList<>());
        }
        h.runAtTickTime(30, () -> {
            for (int i = 0; i < 6; i++) {
                var be = gates.get(i); var node = be.node.getNode();
                for (var face : Direction.values()) h.assertTrue(appeng.api.networking.GridHelper.getExposedNode(level, be.getBlockPos(), face) == node, "Real AE capability on " + face);
                h.assertTrue(node.getMaxChannels() == 8 && !node.hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL)
                        && !node.hasFlag(appeng.api.networking.GridFlags.DENSE_CAPACITY), "Eight-channel conductor has no channel reservation");
                for (int n = 0; n < 8; n++) {
                    var target = appeng.api.networking.GridHelper.createManagedNode(new Object(), new appeng.api.networking.IGridNodeListener<Object>() {
                        @Override public void onSaveChanges(Object owner, appeng.api.networking.IGridNode changed) {}
                    }).setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
                    target.create(level, be.getBlockPos().relative(Direction.values()[i].getOpposite()));
                    consumers.get(i).add(target); appeng.api.networking.GridHelper.createConnection(node, target.getNode());
                }
            }
        });
        h.runAtTickTime(115, () -> {
            for (int i = 0; i < 6; i++) {
                var node = gates.get(i).node.getNode(); var side = Direction.values()[i];
                var connection = node.getInWorldConnections().get(side);
                h.assertTrue(gates.get(i).node.isActive() && consumers.get(i).stream().allMatch(appeng.api.networking.IManagedGridNode::isActive), "Gate and all eight consumers are active on " + side);
                h.assertTrue(connection != null && connection.isInWorld() && connection.getUsedChannels() == 8 && node.getUsedChannels() == 8, "Physical face carries eight channels: " + side);
            }
            var be = gates.getFirst(); var state = be.getBlockState(); var tag = be.saveWithoutMetadata(level.registryAccess());
            var restored = new SpacetimeLogicGateBlockEntity(be.getBlockPos(), state); restored.setLevel(level); restored.loadWithComponents(tag, level.registryAccess());
            level.removeBlockEntity(be.getBlockPos()); level.setBlockEntity(restored);
            h.runAfterDelay(65, () -> {
                try {
                    h.assertTrue(restored.node.isActive() && restored.node.getNode().getMaxChannels() == 8
                            && !restored.node.getNode().hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL), "Reload retains channel-free eight-channel AE node");
                    h.succeed();
                } finally { consumers.forEach(list -> list.forEach(appeng.api.networking.IManagedGridNode::destroy)); }
            });
        });
    }
    private static SpacetimeLogicGateBlockEntity setup(GameTestHelper h) {
        h.setBlock(1, 2, 2, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2, 2, 2, SpacetimeLogicGateRegistration.BLOCK.get());
        h.setBlock(3, 2, 2, AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) h.getBlockEntity(new BlockPos(3, 2, 2));
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_16K.stack());
        h.setBlock(2, 2, 1, AEBlocks.CRAFTING_STORAGE_64K.block());
        h.setBlock(2, 2, 3, AEBlocks.PATTERN_PROVIDER.block());
        h.setBlock(2, 2, 4, AEBlocks.MOLECULAR_ASSEMBLER.block());
        var provider = (PatternProviderBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 3));
        @SuppressWarnings("unchecked") var recipe = (RecipeHolder<CraftingRecipe>)(Object) h.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse("minecraft:oak_planks")).orElseThrow();
        ItemStack[] input = new ItemStack[9]; java.util.Arrays.fill(input, ItemStack.EMPTY); input[0] = new ItemStack(Items.OAK_LOG);
        provider.getLogic().getPatternInv().setItemDirect(0, PatternDetailsHelper.encodeCraftingPattern(recipe, input, new ItemStack(Items.OAK_PLANKS, 4), false, false));
        provider.getLogic().updatePatterns();
        var be = (SpacetimeLogicGateBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 2));
        pair(be, 0, Items.OAK_LOG, NetworkRequestRule.AT_LEAST, 1, Items.OAK_PLANKS, 4);
        return be;
    }
    private static void pair(SpacetimeLogicGateBlockEntity be, int row, Item input, NetworkRequestRule rule, long threshold, Item output, long amount) {
        be.markers.setItemDirect(row * 2, new ItemStack(input)); be.markers.setItemDirect(row * 2 + 1, new ItemStack(output));
        be.configure(row * 2, rule.ordinal(), threshold); be.configure(row * 2 + 1, 0, amount);
    }
    private static long stock(SpacetimeLogicGateBlockEntity be, Item item) {
        var counter = new KeyCounter(); be.node.getGrid().getStorageService().getInventory().getAvailableStacks(counter);
        return counter.get(AEItemKey.of(item));
    }
    private static void insert(SpacetimeLogicGateBlockEntity be, Item item, long count) {
        long result = be.node.getGrid().getStorageService().getInventory().insert(AEItemKey.of(item), count, Actionable.MODULATE, IActionSource.ofMachine(be));
        if (result != count) throw new AssertionError("Actual drive rejected inputs: " + result);
    }

    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void pairedRealCraftingRepeatsUntilConditionFails(GameTestHelper h) {
        var be = setup(h);
        h.runAtTickTime(70, () -> {
            h.assertTrue(be.node.isActive(), "Real channel-powered gate active");
            insert(be, Items.OAK_LOG, 3);
            h.succeedWhen(() -> {
                h.assertTrue(stock(be, Items.OAK_PLANKS) == 12 && stock(be, Items.OAK_LOG) == 0 && !be.busy(0),
                        "Three batches really execute through molecular assembler and return twelve planks without duplication; status=" + be.status(0));
            });
        });
    }
    @GameTest(template = "empty", timeoutTicks = 1100)
    public static void correspondingRowsAndTogglesAreIndependent(GameTestHelper h) {
        var be = setup(h);
        pair(be, 0, Items.DIAMOND, NetworkRequestRule.AT_LEAST, 1, Items.OAK_PLANKS, 4);
        pair(be, 1, Items.OAK_LOG, NetworkRequestRule.AT_LEAST, 1, Items.OAK_PLANKS, 4);
        be.toggle(3);
        h.runAtTickTime(70, () -> insert(be, Items.OAK_LOG, 2));
        h.runAtTickTime(180, () -> {
            h.assertTrue(stock(be, Items.OAK_PLANKS) == 0 && !be.busy(0) && !be.busy(1), "Right switch disables the entire matching pair, unmatched other row cannot start crafting");
            h.assertTrue(!be.enabled(2) && !be.enabled(3) && be.enabled(0) && be.enabled(1), "Pair switch preserves other rows");
        });
        h.runAtTickTime(240, () -> {
            h.assertTrue(stock(be, Items.OAK_PLANKS) == 0 && !be.busy(1), "Disabled pair remains idle"); be.toggle(3);
            h.assertTrue(be.enabled(2) && be.enabled(3), "Right switch enables both halves together");
            h.succeedWhen(() -> h.assertTrue(stock(be, Items.OAK_PLANKS) == 8 && !be.busy(1) && !be.busy(0), "Only the matching enabled second row crafts twice"));
        });
    }
    @GameTest(template = "empty", timeoutTicks = 850)
    public static void missingMaterialsRecheckedAndUnmetConditionsCancelPlanning(GameTestHelper h) {
        var be = setup(h);
        pair(be, 0, Items.DIAMOND, NetworkRequestRule.EQUAL, 1, Items.OAK_PLANKS, 8);
        h.runAtTickTime(70, () -> insert(be, Items.DIAMOND, 1));
        h.runAtTickTime(240, () -> {
            h.assertTrue(stock(be, Items.OAK_PLANKS) == 0 && be.getRequestedJobs().isEmpty(), "Missing materials never start a partial batch");
            be.node.getGrid().getStorageService().getInventory().extract(AEItemKey.of(Items.DIAMOND), 1, Actionable.MODULATE, IActionSource.ofMachine(be));
            insert(be, Items.OAK_LOG, 2);
        });
        h.runAtTickTime(330, () -> {
            h.assertTrue(stock(be, Items.OAK_PLANKS) == 0 && !be.busy(0), "Fresh stock condition is rechecked before submitting a previously missing plan");
            insert(be, Items.DIAMOND, 1);
            h.succeedWhen(() -> h.assertTrue(stock(be, Items.OAK_PLANKS) == 8, "Restored condition and materials allow the exact batch"));
        });
    }
    @GameTest(template = "empty", timeoutTicks = 230)
    public static void stockComparisonsZeroQuantityAndNoPattern(GameTestHelper h) {
        var be = setup(h);
        var stock = new KeyCounter(); stock.add(AEItemKey.of(Items.OAK_LOG), 10);
        for (var rule : NetworkRequestRule.values()) for (long threshold : new long[]{9, 10, 11, Long.MAX_VALUE}) {
            be.configure(0, rule.ordinal(), threshold);
            h.assertTrue(be.condition(0, stock) == rule.matches(10, threshold), "Comparison direction and long thresholds: " + rule + "/" + threshold);
        }
        pair(be, 0, Items.OAK_LOG, NetworkRequestRule.AT_LEAST, 1, Items.OAK_PLANKS, 0);
        pair(be, 1, Items.OAK_LOG, NetworkRequestRule.AT_LEAST, 1, Items.NETHER_STAR, 1);
        h.runAtTickTime(70, () -> insert(be, Items.OAK_LOG, 10));
        h.runAtTickTime(200, () -> {
            h.assertTrue(stock(be, Items.OAK_LOG) == 10 && stock(be, Items.OAK_PLANKS) == 0 && !be.busy(0) && !be.busy(1), "Zero output and absent pattern consume no materials or CPU");
            h.assertTrue(be.status(1).equals("no_pattern"), "Missing pattern reported"); h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 160)
    public static void realMenuMarkersValidationAndConfigPersistence(GameTestHelper h) {
        var be = setup(h);
        h.runAtTickTime(70, () -> {
            var player = GameTestPlayers.create(h); player.setPos(be.getBlockPos().getCenter());
            h.assertTrue(appeng.menu.MenuOpener.open(SpacetimeLogicGateRegistration.MENU.get(), player, appeng.menu.locator.MenuLocators.forBlockEntity(be)), "AE menu opens on gate");
            var menu = (SpacetimeLogicGateMenu) player.containerMenu;
            h.assertTrue(menu.slots.size() == 100, "Two independent markers per pair and 36 player slots");
            menu.configure("62:1:9223372036854775807"); menu.configure("63:0:64");
            menu.slots.get(62).set(new ItemStack(Items.DIAMOND, 64)); menu.slots.get(63).set(new ItemStack(Items.EMERALD, 64));
            menu.toggle(63);
            h.assertTrue(be.markers.getStackInSlot(62).getCount() == 1 && be.amount(62) == Long.MAX_VALUE && !be.enabled(63), "Last row ghost marker, long target and toggle synchronize");
            for (String invalid : java.util.List.of("62:0:-1", "62:0:9223372036854775808", "64:0:9", "62:9:9", "bad", "x".repeat(65))) menu.configure(invalid);
            h.assertTrue(be.amount(62) == Long.MAX_VALUE && be.rule(31) == NetworkRequestRule.EQUAL, "Invalid requests preserve server config");
            var copy = new SpacetimeLogicGateBlockEntity(be.getBlockPos(), be.getBlockState()); copy.setLevel(h.getLevel()); copy.loadWithComponents(be.itemData(), h.getLevel().registryAccess());
            h.assertTrue(copy.amount(62) == Long.MAX_VALUE && copy.amount(63) == 64 && !copy.enabled(62) && !copy.enabled(63) && copy.key(62).equals(AEItemKey.of(Items.DIAMOND)) && copy.getRequestedJobs().isEmpty(), "Item data preserves pair toggle and never duplicates running jobs");
            var legacy = be.itemData(); legacy.putBoolean("Enabled62", false); legacy.putBoolean("Enabled63", true);
            copy.loadWithComponents(legacy, h.getLevel().registryAccess());
            h.assertTrue(!copy.enabled(62) && !copy.enabled(63), "Old disabled input migrates to disabled pair rather than a hidden switch");
            copy.toggle(63);
            h.assertTrue(copy.enabled(62) && copy.enabled(63), "Visible right switch re-enables both halves of migrated pair");
            player.closeContainer(); menu.configure("62:0:1"); menu.toggle(63);
            h.assertTrue(be.amount(62) == Long.MAX_VALUE && !be.enabled(63), "Closed menu cannot configure");
            player.getServer().getPlayerList().remove(player); h.succeed();
        });
    }
    @GameTest(template = "empty", timeoutTicks = 450)
    public static void pendingJobPersistsAndRelinksAfterRealBlockEntityReload(GameTestHelper h) {
        var be = setup(h);
        pair(be, 0, Items.OAK_LOG, NetworkRequestRule.AT_LEAST, 1, Items.OAK_PLANKS, 4);
        h.runAtTickTime(70, () -> {
            // Prevent the physical machine from accepting inputs while the real CPU owns the job.
            h.setBlock(2, 2, 4, Blocks.STONE); insert(be, Items.OAK_LOG, 1);
        });
        h.runAtTickTime(190, () -> {
            h.assertTrue(be.getRequestedJobs().size() == 1, "One native request waits for physical machine");
            var saved = be.saveWithoutMetadata(h.getLevel().registryAccess());
            var originalId = be.getRequestedJobs().iterator().next().getCraftingID();
            var copy = new SpacetimeLogicGateBlockEntity(be.getBlockPos(), be.getBlockState()); copy.setLevel(h.getLevel()); copy.loadWithComponents(saved, h.getLevel().registryAccess());
            h.assertTrue(copy.getRequestedJobs().size() == 1 && copy.getRequestedJobs().iterator().next().getCraftingID().equals(originalId), "NBT restores native job identity for AE relinking");
            h.getLevel().removeBlockEntity(be.getBlockPos());
            h.getLevel().setBlockEntity(copy);
            h.runAfterDelay(50, () -> {
                h.assertTrue(copy.node.isActive() && copy.getRequestedJobs().size() == 1
                        && copy.getRequestedJobs().iterator().next().getCraftingID().equals(originalId), "Reloaded real node relinks the same CPU job without duplicate submission");
                copy.toggle(1); h.setBlock(2, 2, 4, AEBlocks.MOLECULAR_ASSEMBLER.block());
                h.succeedWhen(() -> h.assertTrue(stock(copy, Items.OAK_PLANKS) == 4 && copy.getRequestedJobs().isEmpty(), "Disable permits relinked batch to finish and return actual outputs"));
            });
        });
    }
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void fullStorageWaitsWithoutLosingOutputs(GameTestHelper h) {
        var be = setup(h); h.setBlock(2, 2, 4, Blocks.STONE);
        h.runAtTickTime(70, () -> insert(be, Items.OAK_LOG, 1));
        h.runAtTickTime(190, () -> {
            h.assertTrue(be.getRequestedJobs().size() == 1, "CPU owns one pending job");
            var drive = (DriveBlockEntity) h.getBlockEntity(new BlockPos(3, 2, 2));
            var cell = drive.getInternalInventory().getStackInSlot(0).copy(); drive.getInternalInventory().setItemDirect(0, ItemStack.EMPTY);
            h.setBlock(2, 2, 4, AEBlocks.MOLECULAR_ASSEMBLER.block());
            h.runAfterDelay(110, () -> {
                h.assertTrue(stock(be, Items.OAK_PLANKS) == 0 && be.pendingReturn(AEItemKey.of(Items.OAK_PLANKS)) == 4 && be.getRequestedJobs().isEmpty(), "No storage safely holds exactly four actual products after AE completes the job");
                var copy = new SpacetimeLogicGateBlockEntity(be.getBlockPos(), be.getBlockState()); copy.setLevel(h.getLevel()); copy.loadWithComponents(be.itemData(), h.getLevel().registryAccess());
                h.assertTrue(copy.pendingReturn(AEItemKey.of(Items.OAK_PLANKS)) == 4, "Pending real outputs persist in break-item data");
                drive.getInternalInventory().setItemDirect(0, cell);
                h.succeedWhen(() -> h.assertTrue(stock(be, Items.OAK_PLANKS) == 4 && !be.busy(0), "Restoring cell returns four products exactly once"));
            });
        });
    }
    @GameTest(template = "empty", timeoutTicks = 360)
    public static void offlineAndBusyCpuWaitThenRecover(GameTestHelper h) {
        var be = setup(h); h.setBlock(2, 2, 1, Blocks.AIR);
        h.runAtTickTime(70, () -> insert(be, Items.OAK_LOG, 1));
        h.runAtTickTime(200, () -> {
            h.assertTrue(be.getRequestedJobs().isEmpty() && stock(be, Items.OAK_LOG) == 1, "Unavailable CPU never consumes input");
            h.setBlock(1, 2, 2, Blocks.AIR);
        });
        h.runAtTickTime(230, () -> {
            h.assertTrue(!be.node.isActive() && !be.busy(0), "Loss of network power clears unsubmitted planning");
            h.setBlock(2, 2, 1, AEBlocks.CRAFTING_STORAGE_64K.block()); h.setBlock(1, 2, 2, AEBlocks.CREATIVE_ENERGY_CELL.block());
            h.succeedWhen(() -> h.assertTrue(stock(be, Items.OAK_PLANKS) == 4 && !be.busy(0), "Power and CPU restoration resumes real request"));
        });
    }
    @GameTest(template = "empty", timeoutTicks = 230)
    public static void removalCancelsRealRequest(GameTestHelper h) {
        var be = setup(h); h.setBlock(2, 2, 4, Blocks.STONE);
        h.runAtTickTime(70, () -> insert(be, Items.OAK_LOG, 1));
        h.runAtTickTime(190, () -> {
            h.assertTrue(be.getRequestedJobs().size() == 1, "Real pending request exists before removal");
            var link = be.getRequestedJobs().iterator().next();
            h.setBlock(2, 2, 2, Blocks.AIR);
            h.assertTrue(link.isCanceled() && be.getRequestedJobs().isEmpty(), "Breaking gate cancels native request rather than leaving an orphan"); h.succeed();
        });
    }
}
