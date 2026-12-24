package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.storage.SpacetimeCellInventory;
import org.ae2ts.ae2ts.storage.SpacetimeCellRegistration;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpacetimeCellGameTests {
    @GameTest(template = "empty")
    public static void mixedFiniteCellsNeverHideUnlimitedStock(GameTestHelper h) {
        var stack=SpacetimeCellRegistration.ITEM.toStack();
        var key=AEItemKey.of(Items.OAK_LOG);
        SpacetimeCellRegistration.ITEM.get().getConfigInventory(stack).setStack(0,new GenericStack(key,1));
        var infinite=StorageCells.getCellInventory(stack,null);
        var finite=StorageCells.getCellInventory(appeng.core.definitions.AEItems.ITEM_CELL_4K.stack(),null);
        finite.insert(key,64,Actionable.MODULATE,IActionSource.empty());
        for(boolean infiniteFirst:new boolean[]{true,false}){
            var network=new appeng.me.storage.NetworkStorage();
            network.mount(0,infiniteFirst?infinite:finite);
            network.mount(0,infiniteFirst?finite:infinite);
            h.assertTrue(network.getAvailableStacks().get(key)==Long.MAX_VALUE,
                    "Finite and unlimited cell aggregation stays positive, infiniteFirst="+infiniteFirst);
            network.unmount(infinite);
            h.assertTrue(network.getAvailableStacks().get(key)==64,"Removing unlimited cell reveals finite stock");
            network.mount(100,infinite);
            h.assertTrue(network.getAvailableStacks().get(key)==Long.MAX_VALUE,"High-priority unlimited stock survives later finite count");
            network.unmount(infinite);network.mount(-100,infinite);
            h.assertTrue(network.getAvailableStacks().get(key)==Long.MAX_VALUE,"Low-priority unlimited stock survives earlier finite count");
        }
        var wrapped=new appeng.me.storage.NetworkStorage();
        wrapped.mount(0,new appeng.me.storage.DriveWatcher(infinite,()->{}));
        wrapped.mount(0,new appeng.me.storage.DriveWatcher(finite,()->{}));
        h.assertTrue(wrapped.getAvailableStacks().get(key)==Long.MAX_VALUE,"Real drive wrapper is recognized");
        var old=new KeyCounter();old.add(key,Long.MIN_VALUE);infinite.getAvailableStacks(old);
        h.assertTrue(old.get(key)==Long.MAX_VALUE,"Virtual cell normalizes already overflowed totals");
        h.succeed();
    }
    @GameTest(template = "empty")
    public static void emptyCellAndUnmarkedItemsProvideNothing(GameTestHelper h) {
        var stack = SpacetimeCellRegistration.ITEM.toStack();
        var inv = StorageCells.getCellInventory(stack,null);
        h.assertTrue(inv instanceof SpacetimeCellInventory, "Registered handler supplies the custom inventory");
        h.assertTrue(inv.getAvailableStacks().isEmpty() && inv.canFitInsideCell(), "Unconfigured cell is empty");
        var item = AEItemKey.of(Items.DIAMOND);
        for (var action : Actionable.values()) {
            h.assertTrue(inv.extract(item,64,action,IActionSource.empty()) == 0
                    && inv.insert(item,64,action,IActionSource.empty()) == 0, "Unmarked resources are rejected");
        }
        h.assertTrue(StorageCells.getCellInventory(new ItemStack(Items.DIAMOND),null) == null,
                "The handler never captures unrelated items");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void configuredItemsAreUnlimitedExactAndSurviveSerialization(GameTestHelper h) {
        h.assertTrue(SpacetimeCellInventory.SUPPLY == Long.MAX_VALUE,
                "9.2E means the exact signed long maximum, not a rounded decimal quantity");
        var stack = SpacetimeCellRegistration.ITEM.toStack();
        var config = SpacetimeCellRegistration.ITEM.get().getConfigInventory(stack);
        h.assertTrue(config.size() == 63, "Same 63 marking slots as the creative cell");
        var diamond = AEItemKey.of(Items.DIAMOND);
        config.setStack(0,new GenericStack(diamond,1));
        config.setStack(1,new GenericStack(diamond,1));
        config.setStack(62,new GenericStack(AEItemKey.of(Items.REDSTONE),1));
        config.setStack(2,new GenericStack(AEFluidKey.of(Fluids.WATER),1));
        config.setStack(3,new GenericStack(TimeKey.INSTANCE,1));
        var saved = ItemStack.parseOptional(h.getLevel().registryAccess(),
                (net.minecraft.nbt.CompoundTag)stack.save(h.getLevel().registryAccess()));
        var inv = StorageCells.getCellInventory(saved,null);
        h.assertTrue(inv.getAvailableStacks().get(diamond) == SpacetimeCellInventory.SUPPLY
                && inv.getAvailableStacks().size() == 2, "Duplicate markers do not multiply stock; only items are allowed");
        for (var action : Actionable.values()) {
            h.assertTrue(inv.extract(diamond,Long.MAX_VALUE,action,IActionSource.empty()) == Long.MAX_VALUE,
                    "Large extractions retain full long precision");
            h.assertTrue(inv.insert(diamond,64,action,IActionSource.empty()) == 64, "Configured items behave like a creative cell");
            h.assertTrue(inv.extract(AEFluidKey.of(Fluids.WATER),1,action,IActionSource.empty()) == 0
                    && inv.extract(TimeKey.INSTANCE,1,action,IActionSource.empty()) == 0, "Fluids and time cannot be supplied");
        }
        var total = new KeyCounter(); total.add(diamond,64); inv.getAvailableStacks(total); inv.getAvailableStacks(total);
        h.assertTrue(total.get(diamond) == SpacetimeCellInventory.SUPPLY, "Multiple identical cells cannot overflow counts");
        h.assertTrue(inv.getAvailableStacks().get(diamond) == SpacetimeCellInventory.SUPPLY && !inv.canFitInsideCell(),
                "Extraction never reduces the virtual quantity; configured cells cannot be nested");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void realWorkbenchMarksItemsAndDriveMountsNinePointTwoE(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.DRIVE.block());
        h.setBlock(3,1,1,AEBlocks.CELL_WORKBENCH.block());
        h.runAtTickTime(100, () -> {
            var bench = (CellWorkbenchBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var cellSlot = bench.getSubInventory(ISegmentedInventory.CELLS);
            cellSlot.setItemDirect(0,SpacetimeCellRegistration.ITEM.toStack());
            h.assertTrue(bench.getCell() == SpacetimeCellRegistration.ITEM.get(), "Original workbench recognizes the cell");
            bench.getConfig().setStack(0,new GenericStack(AEItemKey.of(Items.DIAMOND),1));
            bench.getConfig().setStack(62,new GenericStack(AEItemKey.of(Items.REDSTONE),1));
            var configured = cellSlot.getStackInSlot(0).copy();
            cellSlot.setItemDirect(0,ItemStack.EMPTY);
            var drive = (DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            h.assertTrue(drive.getInternalInventory().isItemValid(0,configured), "Real ME drive accepts the cell");
            drive.getInternalInventory().setItemDirect(0,configured);
            drive.getInternalInventory().setItemDirect(1,configured.copy());
            var finite=appeng.core.definitions.AEItems.ITEM_CELL_4K.stack();
            StorageCells.getCellInventory(finite,null).insert(AEItemKey.of(Items.DIAMOND),64,Actionable.MODULATE,IActionSource.empty());
            drive.getInternalInventory().setItemDirect(2,finite);
            h.runAfterDelay(20, () -> {
                var node = GridHelper.getNodeHost(h.getLevel(),h.absolutePos(new BlockPos(2,1,1))).getGridNode(Direction.UP);
                var storage = node.getGrid().getStorageService().getInventory();
                var diamond = AEItemKey.of(Items.DIAMOND);
                h.assertTrue(storage.getAvailableStacks().get(diamond) == SpacetimeCellInventory.SUPPLY,
                        "Two drive cells advertise exactly 9.2E rather than negative/overflowed stock");
                h.assertTrue(storage.extract(diamond,10000,Actionable.MODULATE,IActionSource.empty()) == 10000,
                        "The live ME network can withdraw the marked item");
                h.assertTrue(storage.getAvailableStacks().get(diamond) == SpacetimeCellInventory.SUPPLY,
                        "Live network stock remains 9.2E after extraction");
                h.assertTrue(storage.extract(AEItemKey.of(Items.EMERALD),1,Actionable.MODULATE,IActionSource.empty()) == 0,
                        "Network cannot withdraw an unmarked item");
                h.succeed();
            });
        });
    }
}
