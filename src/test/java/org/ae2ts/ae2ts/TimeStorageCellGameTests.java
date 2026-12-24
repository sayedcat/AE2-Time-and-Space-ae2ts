package org.ae2ts.ae2ts;

import java.math.BigInteger;
import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.CellState;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.storage.TimeStorageCellItem;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeStorageCellGameTests {
    private static final IActionSource SOURCE = IActionSource.empty();
    private static final BigInteger MAX = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger THOUSAND = BigInteger.valueOf(1000);

    private static TimeStorageCellInventory inventory(ItemStack stack) {
        return (TimeStorageCellInventory) StorageCells.getCellInventory(stack, null);
    }
    private static ItemStack roundTrip(GameTestHelper h, ItemStack stack) {
        return ItemStack.parseOptional(h.getLevel().registryAccess(),
                (CompoundTag) stack.save(h.getLevel().registryAccess()));
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void creativeTimeFixedFullSupplyNeverWritesOrConsumes(GameTestHelper h){
        var stack=ModItem.CREATIVE_TIME_CELL.toStack();var original=stack.copy();int[] saves={0};
        var cell=(TimeStorageCellInventory)StorageCells.getCellInventory(stack,()->saves[0]++);
        h.assertTrue(stack.getMaxStackSize()==1&&cell.creative()&&cell.amountMilliBuckets().equals(MAX.multiply(THOUSAND)),"Creative cell starts full at Long.MAX_VALUE B");
        for(int i=0;i<1001;i++)for(var action:Actionable.values())
            h.assertTrue(cell.extract(TimeKey.INSTANCE,Long.MAX_VALUE,action,SOURCE)==Long.MAX_VALUE,"Repeated maximum extraction inexhaustible");
        for(var action:Actionable.values())
            h.assertTrue(cell.insert(TimeKey.INSTANCE,Long.MAX_VALUE,action,SOURCE)==Long.MAX_VALUE,"Creative cell accepts and voids returned time without storing it");
        h.assertTrue(cell.insert(AEItemKey.of(Items.DIAMOND),1,Actionable.MODULATE,SOURCE)==0
                &&cell.insert(TimeKey.INSTANCE,0,Actionable.MODULATE,SOURCE)==0
                &&cell.insert(TimeKey.INSTANCE,-1,Actionable.MODULATE,SOURCE)==0,"Sink accepts only positive time");
        h.assertTrue(cell.extract(AEItemKey.of(Items.DIAMOND),1,Actionable.MODULATE,SOURCE)==0
                &&cell.extract(TimeKey.INSTANCE,-1,Actionable.MODULATE,SOURCE)==0,"Only positive time supplied");
        h.assertTrue(ItemStack.matches(stack,original)&&saves[0]==0&&cell.getStatus()==CellState.FULL&&!cell.canFitInsideCell(),"Extraction does not write stack or host, nesting blocked");
        var lines=new java.util.ArrayList<net.minecraft.network.chat.Component>();
        stack.getItem().appendHoverText(stack,net.minecraft.world.item.Item.TooltipContext.EMPTY,lines,
                net.minecraft.world.item.TooltipFlag.NORMAL);
        h.assertTrue(lines.isEmpty(),"Creative tooltip omits byte/type usage text");
        var tooltip=(org.ae2ts.ae2ts.storage.CreativeTimeCellTooltip)stack.getItem().getTooltipImage(stack).orElseThrow();
        h.assertTrue(tooltip.amountB()==Long.MAX_VALUE&&tooltip.amountLabel().equals("9.2E")
                &&((TimeStorageCellItem)stack.getItem()).usedBytes(stack)==Long.MAX_VALUE,
                "Resource icon overlay uses full Long.MAX_VALUE B, not saturated mB divided by 1000");
        var out=new KeyCounter();cell.getAvailableStacks(out);cell.getAvailableStacks(out);
        h.assertTrue(out.get(TimeKey.INSTANCE)==Long.MAX_VALUE&&inventory(roundTrip(h,stack)).creative(),"Saturated aggregation and item reload");h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void creativeDisplayTracksRealMountsWithoutChangingNetworkAmounts(GameTestHelper h) {
        var network=new appeng.me.storage.NetworkStorage();
        var display=(org.ae2ts.ae2ts.storage.CreativeTimeDisplay)(Object)network;
        var finite=inventory(ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        finite.insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE);
        network.mount(100,finite);
        h.assertTrue(!display.ae2ts$hasCreativeTime()&&network.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE,
                "Finite saturated stock must not be mistaken for creative capacity");
        var creative=inventory(ModItem.CREATIVE_TIME_CELL.toStack());network.mount(-100,creative);
        h.assertTrue(display.ae2ts$hasCreativeTime()&&network.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE,
                "Creative metadata is independent of priority and actual long mB count");
        var tooltip=new org.ae2ts.ae2ts.storage.CreativeTimeCellTooltip(Long.MAX_VALUE);
        h.assertTrue(tooltip.formatAmount(appeng.api.stacks.AmountFormat.SLOT).equals(tooltip.amountLabel())
                &&tooltip.formatAmount(appeng.api.stacks.AmountFormat.SLOT_LARGE_FONT).equals("9E")
                &&tooltip.formatAmount(appeng.api.stacks.AmountFormat.FULL).equals(
                    java.text.NumberFormat.getIntegerInstance().format(Long.MAX_VALUE)+" B"),
                "Terminal and cell share short labels and exact full B amount");
        network.unmount(creative);
        h.assertTrue(!display.ae2ts$hasCreativeTime()&&network.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE,
                "Removing creative clears display metadata even when finite network count stays saturated");
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=220)
    public static void creativeRealDriveInfiniteSupplyRemovalAndFinitePriority(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.DRIVE.block());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());h.setBlock(4,1,1,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.runAtTickTime(80,()->{
            var finite=(DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var creative=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            finite.setPriority(100);creative.setPriority(-100);
            var stack=ModItem.TIME_STORAGE_CELL_1K.toStack();inventory(stack).insert(TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE);
            finite.getInternalInventory().setItemDirect(0,stack);creative.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
            creative.getInternalInventory().setItemDirect(1,ModItem.CREATIVE_TIME_CELL.toStack());
            h.runAfterDelay(10,()->{
                var host=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                var net=host.timeLogic().grid().getStorageService().getInventory();var source=host.timeLogic().source();
                for(int i=0;i<1001;i++)h.assertTrue(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,source)==Long.MAX_VALUE,"Mounted creative cell repeatedly supplies maximum");
                h.assertTrue(inventory(finite.getInternalInventory().getStackInSlot(0)).amountMilliBuckets().longValueExact()==1000,"Higher priority finite stock never consumed");
                for(var action:Actionable.values())
                    h.assertTrue(net.insert(TimeKey.INSTANCE,Long.MAX_VALUE,action,source)==Long.MAX_VALUE,"Online creative cell accepts maximum return despite lower priority");
                h.assertTrue(inventory(finite.getInternalInventory().getStackInSlot(0)).amountMilliBuckets().longValueExact()==1000,"Returned time is voided instead of filling finite storage");
                h.assertTrue(net.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE)==0,"Creative sink retains network source authorization");
                h.assertTrue(net.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE&&net.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE)==0,"Multiple creative drives saturate, source authorization retained");
                var saved=creative.saveWithFullMetadata(h.getLevel().registryAccess());
                var reload=new DriveBlockEntity(creative.getType(),creative.getBlockPos(),creative.getBlockState());reload.setLevel(h.getLevel());
                try{reload.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(inventory(reload.getInternalInventory().getStackInSlot(0)).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==Long.MAX_VALUE,"Drive reload retains supply");}finally{reload.setRemoved();}
                creative.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);creative.getInternalInventory().setItemDirect(1,ItemStack.EMPTY);
                h.runAfterDelay(10,()->{
                    h.assertTrue(net.insert(TimeKey.INSTANCE,999,Actionable.MODULATE,source)==999,"Without creative cell, returned time enters finite storage");
                    h.assertTrue(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,source)==1999&&net.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,source)==0,"Removing creative cells leaves only real finite balance");
                    creative.getInternalInventory().setItemDirect(0,ModItem.CREATIVE_TIME_CELL.toStack());
                    h.runAfterDelay(10,()->{h.assertTrue(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,source)==Long.MAX_VALUE,"Reinsert instantly restores infinite supply");h.succeed();});
                });
            });
        });
    }

    private static void assertTooltip(GameTestHelper h, ItemStack stack, long used, long total, long types) {
        var item = (TimeStorageCellItem) stack.getItem();
        var lines = new java.util.ArrayList<net.minecraft.network.chat.Component>();
        item.appendHoverText(stack, net.minecraft.world.item.Item.TooltipContext.EMPTY, lines,
                net.minecraft.world.item.TooltipFlag.NORMAL);
        h.assertTrue(item.usedBytes(stack) == used, "Used bytes follow exact B capacity and ceil fractional mB");
        h.assertTrue(lines.equals(java.util.List.of(
                appeng.core.localization.Tooltips.bytesUsed(used,total),
                appeng.core.localization.Tooltips.typesUsed(types,1))),
                "Exactly two native AE tooltip components, with original colors and localization");
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void nativeTooltipBytesTrackAllElevenCellsAndReload(GameTestHelper h) {
        for (var entry : ModItem.TIME_STORAGE_CELLS) {
            var stack = entry.toStack();
            var item = (TimeStorageCellItem) stack.getItem();
            var inv = inventory(stack);
            h.assertTrue(item.getTooltipImage(stack).isEmpty(),"Finite cells retain their original text tooltip");
            long total = item.capacityB();
            assertTooltip(h,stack,0,total,0);
            inv.insert(TimeKey.INSTANCE,1,Actionable.SIMULATE,SOURCE);
            assertTooltip(h,stack,0,total,0);
            inv.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE);
            assertTooltip(h,stack,1,total,1);
            inv.insert(TimeKey.INSTANCE,999,Actionable.MODULATE,SOURCE);
            assertTooltip(h,stack,1,total,1);
            inv.insert(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE);
            assertTooltip(h,stack,2,total,1);
            inv.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE);
            assertTooltip(h,roundTrip(h,stack),1,total,1);
            inv.extract(TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE);
            assertTooltip(h,stack,0,total,0);
            // Seed the exact persisted near-full boundary without a lossy double.
            CustomData.update(DataComponents.CUSTOM_DATA,stack,t -> {
                var tag = new CompoundTag();
                tag.putLong("Buckets",total-1);
                tag.putInt("MilliBucketRemainder",999);
                t.put(TimeStorageCellInventory.DATA_KEY,tag);
            });
            assertTooltip(h,stack,total,total,1);
            h.assertTrue(inv.insert(TimeKey.INSTANCE,2,Actionable.MODULATE,SOURCE)==1,
                    "Displaying rounded-up final byte does not remove the final mB of headroom");
            assertTooltip(h,roundTrip(h,stack),total,total,1);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void allTenCapacitiesFiltersSimulationAndPersistence(GameTestHelper h) {
        long expectedB = 1024;
        for (int index = 0; index < 10; index++, expectedB *= 4) {
            var stack = ModItem.TIME_STORAGE_CELLS.get(index).toStack();
            var item = (TimeStorageCellItem) stack.getItem();
            h.assertTrue(item.capacityB() == expectedB, "Exact 1024-based capacity for tier " + index);
            h.assertTrue(stack.getMaxStackSize() == 1, "Cells cannot stack");
            long capacity = expectedB * 1000;
            int[] saves = {0};
            var inv = (TimeStorageCellInventory) StorageCells.getCellInventory(stack, () -> saves[0]++);
            h.assertTrue(inv.getStatus() == CellState.EMPTY && inv.canFitInsideCell(), "Empty cell state");
            h.assertTrue(inv.insert(TimeKey.INSTANCE, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == capacity
                    && inv.amountMilliBuckets().signum() == 0 && saves[0] == 0, "Simulation does not write");
            h.assertTrue(inv.insert(AEItemKey.of(Items.DIAMOND), 1, Actionable.MODULATE, SOURCE) == 0
                    && inv.insert(AEFluidKey.of(Fluids.WATER), 1000, Actionable.MODULATE, SOURCE) == 0,
                    "Fixed one time type rejects items and ordinary fluids");
            h.assertTrue(inv.insert(TimeKey.INSTANCE, -1, Actionable.MODULATE, SOURCE) == 0
                    && inv.extract(TimeKey.INSTANCE, 0, Actionable.MODULATE, SOURCE) == 0, "Invalid amounts rejected");
            h.assertTrue(inv.insert(TimeKey.INSTANCE, capacity-1, Actionable.MODULATE, SOURCE) == capacity-1,
                    "Fill to one mB below capacity");
            h.assertTrue(inv.getStatus() == CellState.TYPES_FULL && !inv.canFitInsideCell(), "One occupied type and nesting blocked");
            h.assertTrue(inv.insert(TimeKey.INSTANCE, Long.MAX_VALUE, Actionable.MODULATE, SOURCE) == 1
                    && inv.getStatus() == CellState.FULL && saves[0] == 2, "No overhead, exact last mB, host saves");
            h.assertTrue(inv.insert(TimeKey.INSTANCE, 1, Actionable.MODULATE, SOURCE) == 0, "Full refuses excess");
            var restored = inventory(roundTrip(h, stack));
            h.assertTrue(restored.amountMilliBuckets().equals(BigInteger.valueOf(capacity)), "Full balance survives ItemStack NBT");
            h.assertTrue(restored.extract(TimeKey.INSTANCE, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE) == capacity
                    && restored.getStatus() == CellState.FULL, "Extraction simulation preserves balance");
            h.assertTrue(restored.extract(TimeKey.INSTANCE, Long.MAX_VALUE, Actionable.MODULATE, SOURCE) == capacity
                    && restored.getStatus() == CellState.EMPTY, "Drain exact finite amount");
            h.assertTrue(restored.extract(TimeKey.INSTANCE, 1, Actionable.MODULATE, SOURCE) == 0, "Empty cannot generate time");
        }
        h.assertTrue(StorageCells.getCellInventory(ModItem.TIME_STORAGE_COMPONENT_LONG_MAX.toStack(), null) == null,
                "A component is not a storage cell");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void longMaxBFullFiniteDrainAndFractionalBoundary(GameTestHelper h) {
        var stack = ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack();
        var inv = inventory(stack);
        var capacity = MAX.multiply(THOUSAND);
        h.assertTrue(inv.capacityMilliBuckets().equals(capacity), "Long.MAX_VALUE B, not mB");
        // 1000 genuine bounded AE transactions reach the entire exact capacity.
        for (int j = 0; j < 1000; j++)
            h.assertTrue(inv.insert(TimeKey.INSTANCE, Long.MAX_VALUE, Actionable.MODULATE, SOURCE) == Long.MAX_VALUE,
                    "Every real max-size transfer accepted until full: " + j);
        h.assertTrue(inv.amountMilliBuckets().equals(capacity) && inv.getStatus() == CellState.FULL,
                "Full real balance is exactly 9,223,372,036,854,775,807 B");
        h.assertTrue(inv.insert(TimeKey.INSTANCE, 1, Actionable.MODULATE, SOURCE) == 0, "No fractional amount above max B");
        var data = stack.get(DataComponents.CUSTOM_DATA).copyTag().getCompound(TimeStorageCellInventory.DATA_KEY);
        h.assertTrue(data.getLong("Buckets") == Long.MAX_VALUE && data.getInt("MilliBucketRemainder") == 0,
                "Persisted whole-B counter reaches Long.MAX_VALUE without overflow");
        var restoredStack = roundTrip(h,stack);
        var restored = inventory(restoredStack);
        h.assertTrue(restored.amountMilliBuckets().equals(capacity), "Long Max total survives full ItemStack NBT");
        h.assertTrue(restored.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE) == 1, "Withdraw exactly one mB");
        h.assertTrue(TimeStorageCellItem.formatB(restored.amountMilliBuckets()).equals("9,223,372,036,854,775,806.999"),
                "Exact tooltip formatting beyond floating-point precision");
        restored = inventory(roundTrip(h,restoredStack));
        h.assertTrue(restored.insert(TimeKey.INSTANCE,2,Actionable.MODULATE,SOURCE) == 1, "One mB of headroom near max B");
        for (int j = 0; j < 1000; j++)
            h.assertTrue(restored.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE) == Long.MAX_VALUE,
                    "Return every retained mB: " + j);
        h.assertTrue(restored.amountMilliBuckets().signum() == 0
                && restored.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE) == 0, "Finite full drain, no creative supply");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void sharedStackHandlesAndMalformedData(GameTestHelper h) {
        var stack = ModItem.TIME_STORAGE_CELL_1K.toStack();
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t -> t.putString("OtherModData","preserved"));
        var a = inventory(stack);
        var b = inventory(stack);
        a.insert(TimeKey.INSTANCE, 1001, Actionable.MODULATE, SOURCE);
        h.assertTrue(b.extract(TimeKey.INSTANCE, 2, Actionable.MODULATE, SOURCE) == 2
                && a.amountMilliBuckets().equals(BigInteger.valueOf(999)), "Separate handlers see the latest shared ItemStack state");
        a.extract(TimeKey.INSTANCE, 999, Actionable.MODULATE, SOURCE);
        h.assertTrue(stack.get(DataComponents.CUSTOM_DATA).copyTag().getString("OtherModData").equals("preserved"),
                "Clearing time preserves other item data");
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t -> {
            var broken = new CompoundTag();
            broken.putLong("Buckets",Long.MAX_VALUE);
            broken.putInt("MilliBucketRemainder",Integer.MAX_VALUE);
            t.put(TimeStorageCellInventory.DATA_KEY,broken);
        });
        h.assertTrue(a.amountMilliBuckets().equals(a.capacityMilliBuckets()), "Over-capacity saved data safely clamped");
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t -> {
            var broken = new CompoundTag();
            broken.putLong("Buckets",-1);
            broken.putInt("MilliBucketRemainder",-500);
            t.put(TimeStorageCellInventory.DATA_KEY,broken);
        });
        h.assertTrue(a.amountMilliBuckets().signum() == 0, "Negative saved data cannot create negative inventory");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void saturatedCountersLeaveExactBalancesIntact(GameTestHelper h) {
        var first=inventory(ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        var second=inventory(ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack());
        for (var inv : new TimeStorageCellInventory[]{first,second}) {
            inv.insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE);
            inv.insert(TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE);
        }
        var out=new KeyCounter();
        out.add(TimeKey.INSTANCE,32);
        first.getAvailableStacks(out);
        second.getAvailableStacks(out);
        h.assertTrue(out.get(TimeKey.INSTANCE)==Long.MAX_VALUE, "Multiple cells saturate AE long-mB report rather than overflow");
        h.assertTrue(first.amountMilliBuckets().equals(MAX.add(THOUSAND)), "Reported cap cannot truncate retained exact balance");
        h.assertTrue(first.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==Long.MAX_VALUE
                && first.amountMilliBuckets().equals(THOUSAND), "Hidden headroom remains really withdrawable");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void realPoweredDriveInsertExtractRemovalAndReload(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.DRIVE.block());
        h.setBlock(3,1,1,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.runAtTickTime(80, () -> {
            var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            h.assertTrue(drive.getMainNode().isOnline(), "Real drive online");
            drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_1K.toStack());
            h.runAfterDelay(10,() -> {
                var interfaceHost=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
                var SOURCE=interfaceHost.timeLogic().source();
                var net=drive.getMainNode().getGrid().getStorageService().getInventory();
                h.assertTrue(net.insert(TimeKey.INSTANCE,2_000_000,Actionable.MODULATE,SOURCE)==1_024_000,
                        "Real network inserts only exact usable capacity");
                h.assertTrue(net.extract(TimeKey.INSTANCE,1001,Actionable.MODULATE,SOURCE)==1001,
                        "Real network withdraws time, including mB precision");
                var savedDrive=drive.saveWithFullMetadata(h.getLevel().registryAccess());
                h.assertTrue(savedDrive.toString().contains(TimeStorageCellInventory.DATA_KEY), "Host save includes cell balance");
                var loadedDrive=new DriveBlockEntity(drive.getType(),drive.getBlockPos(),drive.getBlockState());
                loadedDrive.setLevel(h.getLevel());
                try {
                    loadedDrive.loadWithComponents(savedDrive,h.getLevel().registryAccess());
                    h.assertTrue(inventory(loadedDrive.getInternalInventory().getStackInSlot(0)).amountMilliBuckets()
                            .equals(BigInteger.valueOf(1_022_999)), "Drive block entity save/load preserves exact balance");
                } finally { loadedDrive.setRemoved(); }
                var removed=drive.getInternalInventory().getStackInSlot(0).copy();
                drive.getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
                h.assertTrue(inventory(roundTrip(h,removed)).amountMilliBuckets().equals(BigInteger.valueOf(1_022_999)),
                        "Removed cell holds exact saved time");
                h.runAfterDelay(10,() -> {
                    h.assertTrue(net.extract(TimeKey.INSTANCE,1,Actionable.MODULATE,SOURCE)==0, "Removed cell not left mounted");
                    drive.getInternalInventory().setItemDirect(0,roundTrip(h,removed));
                    h.runAfterDelay(10,() -> {
                        h.assertTrue(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==1_022_999,
                                "Reinserted/reloaded cell exposes exact remaining finite stock");
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 220)
    public static void realMultiDriveLongMaxAggregationAndVanillaExclusion(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,AEBlocks.DRIVE.block());
        h.setBlock(3,1,1,AEBlocks.DRIVE.block());
        h.setBlock(4,1,1,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_BLOCK.get());
        h.runAtTickTime(80,() -> {
            var first=(DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var second=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            for (var drive : new DriveBlockEntity[]{first,second}) {
                var stack=ModItem.TIME_STORAGE_CELL_LONG_MAX.toStack();
                var inv=inventory(stack);
                inv.insert(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE);
                inv.insert(TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE);
                drive.getInternalInventory().setItemDirect(0,stack);
            }
            h.runAfterDelay(10,() -> {
                var storage=first.getMainNode().getGrid().getStorageService();
                var interfaceHost=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
                var SOURCE=interfaceHost.timeLogic().source();
                var net=storage.getInventory();
                h.assertTrue(storage.getCachedInventory().get(TimeKey.INSTANCE)==Long.MAX_VALUE
                        && net.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE,
                        "Two real drive cells aggregate without signed overflow");
                h.assertTrue(net.extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.MODULATE,SOURCE)==Long.MAX_VALUE,
                        "Native network supports maximum bounded extraction");
                var total=inventory(first.getInternalInventory().getStackInSlot(0)).amountMilliBuckets()
                        .add(inventory(second.getInternalInventory().getStackInSlot(0)).amountMilliBuckets());
                h.assertTrue(total.equals(MAX.add(BigInteger.valueOf(2000))), "Only real extracted amount deducted across drives");
                h.assertTrue(net.getAvailableStacks().get(TimeKey.INSTANCE)==Long.MAX_VALUE, "Further retained stock still visible");
                for (var stack : new ItemStack[]{AEItems.ITEM_CELL_1K.stack(),AEItems.FLUID_CELL_1K.stack()})
                    h.assertTrue(StorageCells.getCellInventory(stack,null).insert(TimeKey.INSTANCE,1000,Actionable.MODULATE,SOURCE)==0,
                            "Vanilla item/fluid storage rules unaffected");
                h.succeed();
            });
        });
    }
}
