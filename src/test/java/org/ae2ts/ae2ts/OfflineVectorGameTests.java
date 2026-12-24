package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OfflineVectorGameTests {
    private static final BlockPos POS = new BlockPos(2, 2, 2), SOURCE = new BlockPos(5, 2, 2), DEST = new BlockPos(5, 2, 4);
    private static final AEItemKey IRON = AEItemKey.of(Items.IRON_INGOT), GOLD = AEItemKey.of(Items.GOLD_INGOT);
    private static TimeTechInterfaceBlock block(int type) { return switch (type) {
        case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
        case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();
        default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
    }; }
    private static void mode(VectorConnections links, int port, boolean output, VectorResourceMode desired) {
        for (int n = 0; n < 4; n++) {
            var settings = links.settings(port);
            if ((output ? settings.output() : settings.input()) == desired
                    && (output ? settings.outputEnabled() : settings.inputEnabled()) == (desired != VectorResourceMode.REJECT)) return;
            links.cyclePortMode(port, output);
        }
        throw new AssertionError("Mode setup failed");
    }
    private static long returns(TimeTechInterfaceBlockEntity be, AEKey key) {
        long result = 0; for (int i = 0; i < be.getReturnInventory().size(); i++) if (key.equals(be.getReturnInventory().getKey(i))) result += be.getReturnInventory().getAmount(i); return result;
    }
    private static long chest(ChestBlockEntity chest, Item item) {
        long count = 0; for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(item)) count += chest.getItem(slot).getCount(); return count;
    }
    @GameTest(template="empty", timeoutTicks=230) public static void timeOfflineStoreFilterOutputAndReconnect(GameTestHelper h) { lifecycle(h, 0); }
    @GameTest(template="empty", timeoutTicks=230) public static void catchupOfflineStoreFilterOutputAndReconnect(GameTestHelper h) { lifecycle(h, 1); }
    @GameTest(template="empty", timeoutTicks=230) public static void surpassOfflineStoreFilterOutputAndReconnect(GameTestHelper h) { lifecycle(h, 2); }
    private static void lifecycle(GameTestHelper h, int type) {
        h.setBlock(POS, block(type)); h.setBlock(SOURCE, Blocks.CHEST); h.setBlock(DEST, Blocks.CHEST);
        var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS); var links = be.vectorConnections();
        var input = (ChestBlockEntity) h.getBlockEntity(SOURCE); var output = (ChestBlockEntity) h.getBlockEntity(DEST);
        links.connect(links.reserve(Direction.EAST), input.getBlockPos(), Direction.WEST);
        links.connect(links.reserve(Direction.SOUTH), output.getBlockPos(), Direction.UP);
        mode(links, 1, false, VectorResourceMode.ITEMS); mode(links, 1, true, VectorResourceMode.REJECT);
        mode(links, 2, false, VectorResourceMode.REJECT); mode(links, 2, true, VectorResourceMode.REJECT);
        h.runAtTickTime(20, () -> {
            h.assertTrue(!be.getMainNode().isActive(), "Unpowered real interface is offline");
            input.setItem(0, new ItemStack(Items.IRON_INGOT, 47)); input.setItem(1, new ItemStack(Items.GOLD_INGOT, 9));
        });
        h.runAtTickTime(45, () -> {
            h.assertTrue(input.isEmpty() && returns(be, IRON) == 47 && returns(be, GOLD) == 9 && output.isEmpty(), "Offline input stores real material; rejected output sends nothing");
            // Open the real offline menu and set the native config ghost slot.
            var player = GameTestPlayers.create(h); player.setPos(be.getBlockPos().getCenter());
            try {
                h.assertTrue(appeng.menu.MenuOpener.open(TimeTechInterfaceRegistration.MENU.get(), player, appeng.menu.locator.MenuLocators.forBlockEntity(be)), "Offline interface menu opens");
                var menu = (TimeTechInterfaceMenu) player.containerMenu;
                menu.setCarried(new ItemStack(Items.IRON_INGOT, 16));
                var slot = menu.getSlots(appeng.menu.SlotSemantics.CONFIG).getFirst();
                menu.doAction(player, appeng.helpers.InventoryAction.PICKUP_OR_SET_DOWN, slot.index, 0);
                h.assertTrue(IRON.equals(be.getConfig().getKey(0)) && !menu.getCarried().isEmpty(), "Offline native marker accepts item without consuming carried stack");
                be.getConfig().setStack(0, new GenericStack(IRON, 16));
            } finally { player.closeContainer(); player.getServer().getPlayerList().remove(player); }
            var view = be.getOfflineVectorInventory();
            h.assertTrue(view.extract(0, IRON, 100, Actionable.SIMULATE) == 47 && returns(be, IRON) == 47, "Real returns are available without configuration quantity cap");
            h.assertTrue(view.extract(0, GOLD, 100, Actionable.MODULATE) == 0, "Marker cannot emit other resources");
            h.assertTrue(!be.getReturnInventory().canExtract(), "Return inventory remains protected from arbitrary automation");
            mode(links, 2, true, VectorResourceMode.ITEMS);
        });
        h.runAtTickTime(95, () -> {
            h.assertTrue(chest(output, Items.IRON_INGOT) == 47 && returns(be, IRON) == 0 && returns(be, GOLD) == 0 && chest(output, Items.GOLD_INGOT) == 9, "Offline output emits all actual returns including unconfigured gold and conserves all counts");
            mode(links, 2, true, VectorResourceMode.REJECT);
            be.getReturnInventory().setStack(0,new GenericStack(GOLD,9));
            h.assertTrue(be.getStorage().isEmpty(), "Offline vector never creates or moves projected network stock");
            var copy = new TimeTechInterfaceBlockEntity(be.getBlockPos(), be.getBlockState()); copy.setLevel(h.getLevel());
            try {
                copy.loadWithComponents(be.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
                h.assertTrue(returns(copy, GOLD) == 9 && IRON.equals(copy.getConfig().getKey(0)), "Offline returns and filter survive NBT");
            } finally { copy.setRemoved(); }
            h.setBlock(POS.west(), AEBlocks.CREATIVE_ENERGY_CELL.block()); h.setBlock(POS.north(), AEBlocks.DRIVE.block());
            var drive = (DriveBlockEntity) h.getBlockEntity(POS.north()); drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_4K.stack());
        });
        h.runAtTickTime(180, () -> {
            h.assertTrue(be.getMainNode().isActive(), "Reconnected actual AE node becomes online");
            var inventory = be.getMainNode().getGrid().getStorageService().getInventory();
            h.assertTrue(inventory.getAvailableStacks().get(GOLD) == 9 && returns(be, GOLD) == 0, "Reconnection deposits pending return material into real disk");
            h.succeed();
        });
    }
    @GameTest(template="empty", timeoutTicks=120)
    public static void vectorInterfaceToInterfaceTargetsReturnRowAndRespectsFullness(GameTestHelper h) {
        h.setBlock(POS, block(0)); h.setBlock(DEST, block(1));
        var source = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS); var target = (TimeTechInterfaceBlockEntity) h.getBlockEntity(DEST);
        source.getConfig().setStack(0, new GenericStack(IRON, 64)); source.getReturnInventory().setStack(0, new GenericStack(IRON, 100));
        source.vectorConnections().connect(source.vectorConnections().reserve(Direction.EAST), target.getBlockPos(), Direction.UP);
        mode(source.vectorConnections(), 1, false, VectorResourceMode.REJECT); mode(source.vectorConnections(), 1, true, VectorResourceMode.ITEMS);
        for (int i = 0; i < target.getReturnInventory().size(); i++) target.getReturnInventory().setStack(i, new GenericStack(GOLD, Integer.MAX_VALUE));
        h.runAtTickTime(30, () -> {
            h.assertTrue(returns(source, IRON) == 100 && target.getStorage().isEmpty(), "Full receiving return row preserves source; stock slots cannot absorb vector deposits");
            target.getReturnInventory().setStack(0, null);
        });
        h.runAtTickTime(65, () -> {
            h.assertTrue(returns(source, IRON) == 0 && returns(target, IRON) == 100 && source.getStorage().isEmpty() && target.getStorage().isEmpty(), "Two offline interfaces transfer exclusively between real return rows");
            h.succeed();
        });
    }
    @GameTest(template="empty")
    public static void offlineVectorRestoresRealRejectedRemainder(GameTestHelper h) {
        h.setBlock(POS, block(2)); var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS);
        be.getConfig().setStack(0, new GenericStack(IRON, 64)); be.getReturnInventory().setStack(0, new GenericStack(IRON, 100));
        var destination = new net.neoforged.neoforge.items.ItemStackHandler(1) {
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (simulate) return ItemStack.EMPTY;
                int taken = Math.min(3, stack.getCount()); super.insertItem(slot, stack.copyWithCount(taken), false);
                return stack.copyWithCount(stack.getCount() - taken);
            }
        };
        VectorTransfer.pushItems(be.getOfflineVectorInventory(), destination, VectorResourceMode.ITEMS);
        h.assertTrue(destination.getStackInSlot(0).getCount() == 3 && returns(be, IRON) == 97, "Actual destination rejection rolls remainder back into returns exactly once");
        h.succeed();
    }
}
