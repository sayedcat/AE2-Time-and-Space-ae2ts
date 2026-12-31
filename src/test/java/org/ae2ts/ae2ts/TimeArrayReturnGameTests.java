package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.block.SchedulerMaterials;
import org.ae2ts.ae2ts.block.TimeArrayModules;
import org.ae2ts.ae2ts.crafting.amount.ExactCount;
import org.ae2ts.ae2ts.crafting.amount.ExactCpuJob;
import org.ae2ts.ae2ts.crafting.amount.ExactCpuState;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeArrayReturnGameTests {
    private static final BlockPos PORT = new BlockPos(2, 2, 2);

    private static AccessPortBlockEntity place(GameTestHelper h, ItemStack item) {
        h.setBlock(PORT, AccessPortRegistration.TIME_CUBE.block().get());
        var port = (AccessPortBlockEntity) h.getBlockEntity(PORT);
        if (!item.isEmpty()) {
            h.assertTrue(BlockItem.updateCustomBlockEntityTag(h.getLevel(), null, port.getBlockPos(), item),
                    "Vanilla block placement restores the port data");
        }
        return port;
    }

    // Use the real AE cluster serializer, including the deferred split-task load path.
    private static void loadSplit(GameTestHelper h, AccessPortBlockEntity port, long items, long time) {
        var pool = port.craftingCpu();
        var inventory = pool.cluster.craftingLogic.getInventory();
        inventory.insert(AEItemKey.of(Items.COBBLESTONE), items, Actionable.MODULATE);
        if (time > 0) inventory.insert(TimeKey.INSTANCE, time, Actionable.MODULATE);
        var state = new CompoundTag();
        pool.cluster.writeToNBT(state, h.getLevel().registryAccess());
        inventory.clear();
        var task = new CompoundTag();
        task.putLong("Bytes", 300_000);
        task.putLong("Serial", 1);
        task.put("State", state);
        var tasks = new ListTag();
        tasks.add(task);
        var cpu = new CompoundTag();
        cpu.put("SplitTasks", tasks);
        var data = new CompoundTag();
        data.put("ArrayCraftingCpu", cpu);
        pool.load(data, h.getLevel().registryAccess());
    }

    private static ItemStack collect(GameTestHelper h, int modules) {
        var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(PORT)).inflate(2), ItemEntity::isAlive);
        int ports = 0, units = 0;
        var result = ItemStack.EMPTY;
        for (var entity : drops) {
            var stack = entity.getItem();
            if (stack.is(AccessPortRegistration.TIME_CUBE.item().get())) {
                ports += stack.getCount();
                result = stack.copy();
            } else if (stack.is(TimeArrayModules.item(0))) {
                units += stack.getCount();
            } else {
                h.fail("Unexpected loose CPU stock: " + stack);
            }
            entity.discard();
        }
        h.assertTrue(ports == 1 && units == modules, "One port and the original modules exactly once");
        return result;
    }

    private static CompoundTag packed(GameTestHelper h, ItemStack stack) {
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        h.assertTrue(data != null, "Unreturned stock must travel with the port");
        var tag = data.copyTag();
        h.assertTrue(!tag.contains("EmbeddedModules") && !tag.contains("ArrayCraftingCpu"),
                "Do not copy modules or a runnable job into the drop");
        return tag;
    }

    private static ExactCount held(GameTestHelper h, CompoundTag data, AEKey key) {
        var total = ExactCount.ZERO;
        for (var value : data.getList("TimeArrayReturns", Tag.TAG_COMPOUND)) {
            var row = (CompoundTag) value;
            if (key.equals(AEKey.fromTagGeneric(h.getLevel().registryAccess(), row.getCompound("Key")))) {
                total = total.add(ExactCount.decode(row.getString("Amount")));
            }
        }
        return total;
    }

    private static DriveBlockEntity connect(GameTestHelper h, AccessPortBlockEntity port, ItemStack cell) {
        h.setBlock(1, 2, 2, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(3, 2, 2, AEBlocks.DRIVE.block());
        var drive = (DriveBlockEntity) h.getBlockEntity(new BlockPos(3, 2, 2));
        drive.getInternalInventory().setItemDirect(0, cell);
        port.setSwitchedOn(true);
        return drive;
    }

    @GameTest(template = "empty", batch = "array_returns", timeoutTicks = 180)
    public static void offlineSplitSurvivesRebreakAndReturnsOnce(GameTestHelper h) {
        var level = h.getLevel();
        var port = place(h, ItemStack.EMPTY);
        var stone = AEItemKey.of(Items.COBBLESTONE);
        port.modules.setItem(0, new ItemStack(TimeArrayModules.item(0), 4));
        loadSplit(h, port, 100_000, 6_789);
        port.craftingCpu().refresh();
        var stock = port.craftingCpu().tasks().getFirst().cluster.craftingLogic.getInventory().list;
        h.assertTrue(!port.networkOnline() && stock.get(stone) == 100_000 && stock.get(TimeKey.INSTANCE) == 6_789,
                "Offline split owns all inputs");
        level.destroyBlock(port.getBlockPos(), true);
        var item = collect(h, 4);
        var tag = packed(h, item);
        h.assertTrue(stock.isEmpty() && held(h, tag, stone).compareTo(ExactCount.of(100_000)) == 0
                && held(h, tag, TimeKey.INSTANCE).compareTo(ExactCount.of(6_789)) == 0, "Both stocks moved in full");
        var restored = place(h, item);
        var saved = restored.saveWithoutMetadata(level.registryAccess());
        restored.loadWithComponents(saved, level.registryAccess());
        level.destroyBlock(restored.getBlockPos(), true);
        var online = place(h, collect(h, 0));
        var drive = connect(h, online, AEItems.ITEM_CELL_16K.stack());
        drive.getInternalInventory().setItemDirect(1, ModItem.TIME_STORAGE_CELL_16M.toStack());
        h.runAtTickTime(100, () -> {
            var network = drive.getMainNode().getGrid().getStorageService().getInventory().getAvailableStacks();
            h.assertTrue(network.get(stone) == 100_000 && network.get(TimeKey.INSTANCE) == 6_789,
                    "A real item cell and time cell receive the original amounts exactly once");
            h.assertTrue(online.craftingCpu().tasks().isEmpty(), "No canceled job was resurrected");
            level.destroyBlock(online.getBlockPos(), true);
            h.assertTrue(!collect(h, 0).has(DataComponents.BLOCK_ENTITY_DATA), "An emptied port drops normally");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "array_returns", timeoutTicks = 220)
    public static void fullDriveOnlyPacksTheRemainder(GameTestHelper h) {
        var port = place(h, ItemStack.EMPTY);
        var drive = connect(h, port, AEItems.ITEM_CELL_1K.stack());
        h.runAtTickTime(70, () -> {
            var stone = AEItemKey.of(Items.COBBLESTONE);
            loadSplit(h, port, 100_000, 0);
            h.getLevel().destroyBlock(port.getBlockPos(), true);
            var inCell = appeng.api.storage.StorageCells.getCellInventory(
                    drive.getInternalInventory().getStackInSlot(0), null).getAvailableStacks().get(stone);
            var item = collect(h, 0);
            var carried = held(h, packed(h, item), stone);
            h.assertTrue(inCell > 0 && inCell < 100_000 && carried.add(ExactCount.of(inCell)).compareTo(ExactCount.of(100_000)) == 0,
                    "Do not pack material already accepted by a partially full network");
            var restored = place(h, item);
            drive.getInternalInventory().setItemDirect(1, AEItems.ITEM_CELL_1K.stack());
            restored.setSwitchedOn(true);
            h.runAfterDelay(100, () -> {
                long stored = drive.getMainNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(stone);
                h.assertTrue(stored > inCell && stored < 100_000, "Recovered stock partially fills the second cell");
                h.getLevel().destroyBlock(restored.getBlockPos(), true);
                var left = held(h, packed(h, collect(h, 0)), stone);
                h.assertTrue(left.add(ExactCount.of(stored)).compareTo(ExactCount.of(100_000)) == 0,
                        "Retry and re-break preserve the total without double counting");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "array_returns")
    public static void playerBreakBeforeFirstRefreshKeepsFluid(GameTestHelper h) {
        var port = place(h, ItemStack.EMPTY);
        var water = AEFluidKey.of(Fluids.WATER);
        var cpu = port.craftingCpu();
        var inventory = cpu.cluster.craftingLogic.getInventory();
        inventory.insert(water, 1_234, Actionable.MODULATE);
        var single = new CompoundTag();
        cpu.cluster.writeToNBT(single, h.getLevel().registryAccess());
        inventory.clear();
        var data = new CompoundTag();
        data.put("ArrayCraftingCpu", single);
        cpu.load(data, h.getLevel().registryAccess());
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(port.getBlockPos().getCenter().add(0, 0, 2));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.NETHERITE_PICKAXE));
        h.assertTrue(player.gameMode.destroyBlock(port.getBlockPos()), "Survival harvest succeeds");
        var item = collect(h, 0);
        var carried = held(h, packed(h, item), water);
        h.assertTrue(carried.compareTo(ExactCount.of(1_234)) == 0, "Legacy pending inventory survives player harvest");
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var pos = port.getBlockPos();
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, item,
                new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        h.assertTrue(((BlockItem) item.getItem()).place(context).consumesAction() && item.isEmpty(),
                "A real survival placement consumes the loaded port");
        var replaced = h.getBlockEntity(PORT).saveWithoutMetadata(h.getLevel().registryAccess());
        h.assertTrue(held(h, replaced, water).compareTo(carried) == 0, "Placement restores the exact fluid amount");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "array_returns")
    public static void schedulerCannotSpendLoadedPort(GameTestHelper h) {
        var port = place(h, ItemStack.EMPTY);
        loadSplit(h, port, 100_000, 0);
        h.getLevel().destroyBlock(port.getBlockPos(), true);
        var item = collect(h, 0);
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getInventory().setItem(0, item);
        var needs = Map.of(item.getItem(), 1);
        try (var missing = SchedulerMaterials.reserveInventory(player, needs)) {
            h.assertTrue(missing == null && !item.isEmpty(), "A loaded port is not a blank construction material");
        }
        player.getInventory().setItem(1, new ItemStack(item.getItem()));
        try (var materials = SchedulerMaterials.reserveInventory(player, needs)) {
            h.assertTrue(materials != null && !item.isEmpty(), "Reservation skips the first, loaded port");
            materials.placed(item.getItem());
        }
        h.assertTrue(player.getInventory().getItem(1).isEmpty() && item.has(DataComponents.BLOCK_ENTITY_DATA),
                "Only the empty port is consumed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "array_returns")
    public static void exactAndNativeInventoryDoNotOverflow(GameTestHelper h) {
        var port = place(h, ItemStack.EMPTY);
        var key = AEItemKey.of(Items.IRON_INGOT);
        var registries = h.getLevel().registryAccess();
        var count = ExactCount.of(Long.MAX_VALUE).add(ExactCount.of(23));
        var row = key.toTagGeneric(registries);
        row.putString("Ae2tsExactCount", count.encode());
        var inventory = new ListTag();
        inventory.add(row);
        var job = new CompoundTag();
        job.put("output", key.toTagGeneric(registries));
        job.putString("requested", ExactCount.ONE.encode());
        job.putString("remaining", ExactCount.ONE.encode());
        job.put("inventory", inventory);
        job.putBoolean("recovering", true);
        var logic = port.craftingCpu().cluster.craftingLogic;
        ((ExactCpuState) logic).ae2ts$exactJob(ExactCpuJob.load(job, registries, h.getLevel()));
        logic.getInventory().insert(key, 19, Actionable.MODULATE);
        h.getLevel().destroyBlock(port.getBlockPos(), true);
        var carried = held(h, packed(h, collect(h, 0)), key);
        h.assertTrue(carried.compareTo(count.add(ExactCount.of(19))) == 0 && ExactCpuJob.get(logic) == null,
                "Both inventories transfer in full and the previous CPU relinquishes its ledger");
        h.succeed();
    }
}
