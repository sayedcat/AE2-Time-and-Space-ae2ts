package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.SetStockAmountMenu;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlock;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceMenu;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration;

import java.util.ArrayList;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeTechInterfaceGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);

    private static TimeTechInterfaceBlock block(int variant) {
        return switch (variant) {
            case 0 -> TimeTechInterfaceRegistration.TIME_BLOCK.get();
            case 1 -> TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();
            default -> TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
        };
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public static void timeInterfaceStocksItemsFluidsAndReturnsInputs(GameTestHelper h) { network(h, 0); }
    @GameTest(template = "empty", timeoutTicks = 280)
    public static void catchupInterfaceStocksItemsFluidsAndReturnsInputs(GameTestHelper h) { network(h, 1); }
    @GameTest(template = "empty", timeoutTicks = 280)
    public static void surpassInterfaceStocksItemsFluidsAndReturnsInputs(GameTestHelper h) { network(h, 2); }

    private static void network(GameTestHelper h, int variant) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS, block(variant));
        h.runAtTickTime(100, () -> {
            var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS);
            var node = be.getGridNode(Direction.WEST);
            h.assertTrue(node != null && node.isActive() && node.hasFlag(GridFlags.REQUIRE_CHANNEL),
                    "The interface uses real ME power and a channel");
            for (var side : Direction.values()) {
                h.assertTrue(be.getGridNode(side) == node, "Every face passes ME connectivity");
                h.assertTrue(h.getLevel().getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST, be.getBlockPos()) == be,
                        "Grid capability exposes the interface");
                h.assertTrue(h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), side) != null,
                        "Every face exposes item automation");
                h.assertTrue(h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), side) != null,
                        "Every face exposes fluid automation");
            }
            var diamond = AEItemKey.of(Items.DIAMOND);
            var iron = AEItemKey.of(Items.IRON_INGOT);
            var water = AEFluidKey.of(Fluids.WATER);
            var counts = new KeyCounter();
            counts.add(diamond, 256); counts.add(water, 8000);
            node.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Interface test network"); }
                @Override public long insert(AEKey key, long amount, Actionable mode, IActionSource source) {
                    if (mode == Actionable.MODULATE) counts.add(key, amount);
                    return amount;
                }
                @Override public long extract(AEKey key, long amount, Actionable mode, IActionSource source) {
                    long result = Math.min(amount, counts.get(key));
                    if (mode == Actionable.MODULATE) counts.remove(key, result);
                    return result;
                }
                @Override public void getAvailableStacks(KeyCounter out) { out.addAll(counts); }
            }));
            h.assertTrue(h.getLevel().getCapability(AECapabilities.ME_STORAGE, be.getBlockPos(), Direction.UP) != null,
                    "An unconfigured interface exposes the ME inventory");
            be.getConfig().setStack(0, new GenericStack(diamond, 12));
            be.getConfig().setStack(1, new GenericStack(water, 2000));
            h.runAfterDelay(40, () -> {
                h.assertTrue(be.getStorage().getAmount(0) == 12 && be.getStorage().getAmount(1) == 2000,
                        "Real AE interface logic stocks configured items and fluids");
                var items = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), Direction.NORTH);
                var fluids = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), Direction.SOUTH);
                h.assertTrue(items.extractItem(0, 5, false).getCount() == 5, "Adjacent automation extracts stocked items");
                var drained = fluids.drain(500, IFluidHandler.FluidAction.EXECUTE);
                h.assertTrue(drained.is(Fluids.WATER) && drained.getAmount() == 500,
                        "Adjacent automation extracts stocked fluid");
                h.assertTrue(items.insertItem(2, new ItemStack(Items.IRON_INGOT, 7), false).isEmpty(),
                        "Unconfigured slots accept incoming material");
                h.runAfterDelay(40, () -> {
                    h.assertTrue(be.getStorage().getAmount(0) == 12 && be.getStorage().getAmount(1) == 2000,
                            "The interface automatically replenishes consumed stock");
                    h.assertTrue(counts.get(iron) == 7 && be.getStorage().getAmount(2) == 0,
                            "Unrequested material is returned to network storage");
                    be.getConfig().setStack(0, null); be.getConfig().setStack(1, null);
                    h.runAfterDelay(40, () -> {
                        h.assertTrue(be.getStorage().isEmpty() && counts.get(diamond) == 251 && counts.get(water) == 7500,
                                "Clearing stock configuration returns exact remaining contents without duplication");
                        h.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void timeInterfaceMenuReloadUpgradesAndDrops(GameTestHelper h) { persistence(h, 0); }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void catchupInterfaceMenuReloadUpgradesAndDrops(GameTestHelper h) { persistence(h, 1); }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void surpassInterfaceMenuReloadUpgradesAndDrops(GameTestHelper h) { persistence(h, 2); }

    private static void persistence(GameTestHelper h, int variant) {
        var block = block(variant);
        h.setBlock(POS, block);
        var be = (TimeTechInterfaceBlockEntity) h.getBlockEntity(POS);
        var diamond = AEItemKey.of(Items.DIAMOND);
        var water = AEFluidKey.of(Fluids.WATER);
        var original = new appeng.blockentity.misc.InterfaceBlockEntity(
                appeng.core.definitions.AEBlockEntities.INTERFACE.get(), be.getBlockPos(),
                AEBlocks.INTERFACE.block().defaultBlockState());
        original.setLevel(h.getLevel());
        try {
            h.assertTrue(be.getConfig().size() == original.getConfig().size()
                            && be.getStorage().size() == original.getStorage().size()
                            && be.getUpgrades().size() == original.getUpgrades().size(),
                    "Slots match the original AE interface, including installed addons' interface changes");
        } finally { original.setRemoved(); }
        h.assertTrue(be.getName().equals(block.asItem().getDescription()) && be.getMainMenuIcon().is(block.asItem()),
                "Each variant uses its own name and menu icon");
        h.assertTrue(Upgrades.getMaxInstallable(AEItems.CRAFTING_CARD, block) == 1
                        && Upgrades.getMaxInstallable(AEItems.FUZZY_CARD, block) == 1
                        && Upgrades.getMaxInstallable(AEItems.SPEED_CARD, block) == 0,
                "Only the upgrades supported by the original interface are enabled");
        be.getConfig().setStack(0, new GenericStack(diamond, 32));
        be.getConfig().setStack(1, new GenericStack(water, 2000));
        be.getStorage().setStack(0, new GenericStack(diamond, 17));
        be.getStorage().setStack(1, new GenericStack(water, 1000));
        be.getUpgrades().setItemDirect(0, AEItems.CRAFTING_CARD.stack());
        be.setPriority(42);
        be.setName("Saved interface " + variant);
        var restored = new TimeTechInterfaceBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel());
        try {
            restored.loadWithComponents(be.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            h.assertTrue(restored.getConfig().getAmount(0) == 32 && restored.getConfig().getAmount(1) == 2000
                            && restored.getStorage().getAmount(0) == 17 && restored.getStorage().getAmount(1) == 1000
                            && restored.getUpgrades().isInstalled(AEItems.CRAFTING_CARD) && restored.getPriority() == 42
                            && restored.getName().getString().equals("Saved interface " + variant),
                    "Stock, fluids, upgrades, priority and custom name survive an actual save/load round trip");
        } finally { restored.setRemoved(); }

        var player = GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY() + .5, be.getBlockPos().getZ() + .5);
            be.openMenu(player, MenuLocators.forBlockEntity(be));
            h.assertTrue(player.containerMenu instanceof TimeTechInterfaceMenu
                            && player.containerMenu.getType() == TimeTechInterfaceRegistration.MENU.get(),
                    "The interface opens the registered AE-compatible menu");
            var menu = (TimeTechInterfaceMenu) player.containerMenu;
            h.assertTrue(menu.getSlots(SlotSemantics.CONFIG).size() == 9 && menu.getSlots(SlotSemantics.STORAGE).size() == 9,
                    "Configuration and live stock slots are present");
            h.assertTrue(menu.getSlots(TimeTechInterfaceMenu.RETURN).size() == 9, "Independent return row is present");
            menu.quickMoveStack(player, menu.slots.indexOf(menu.getSlots(SlotSemantics.STORAGE).getFirst()));
            h.assertTrue(be.getStorage().getAmount(0) == 0
                            && player.getInventory().countItem(Items.DIAMOND) == 17,
                    "Shift-click moves real stock into the player's inventory without crashing");
            for (var slot : menu.slots) {
                if (menu.isPlayerSideSlot(slot) && slot.getItem().is(Items.DIAMOND)) {
                    menu.quickMoveStack(player, menu.slots.indexOf(slot)); break;
                }
            }
            h.assertTrue(be.getStorage().getAmount(0) == 17 && player.getInventory().countItem(Items.DIAMOND) == 0,
                    "Shift-click returns the same stock without loss or duplication");
            menu.openSetAmountMenu(0);
            h.assertTrue(player.containerMenu instanceof SetStockAmountMenu, "AE2's stock amount submenu opens");
            ((SetStockAmountMenu) player.containerMenu).confirm(24);
            h.assertTrue(be.getConfig().getAmount(0) == 24 && player.containerMenu instanceof TimeTechInterfaceMenu,
                    "Changing stock quantity returns to the correct custom interface menu");
        } finally {
            player.closeContainer();
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        var state = be.getBlockState();
        h.assertTrue(state.requiresCorrectToolForDrops() && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                        && state.is(BlockTags.NEEDS_IRON_TOOL)
                        && !new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state)
                        && new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state),
                "Every interface requires an iron pickaxe or better");
        var blockDrops = Block.getDrops(state, h.getLevel(), be.getBlockPos(), be, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(be.packReturnsInItem() ? blockDrops.isEmpty()
                        : blockDrops.size() == 1 && blockDrops.getFirst().is(block.asItem()),
                "Mining emits either the normal interface or the single packed interface from additional drops");
        var contents = new ArrayList<ItemStack>();
        be.addAdditionalDrops(h.getLevel(), be.getBlockPos(), contents);
        h.assertTrue(contents.stream().filter(s -> s.is(AEItems.CRAFTING_CARD.asItem())).mapToInt(ItemStack::getCount).sum() == 1,
                "Dismantling retains installed upgrades");
        var packed = contents.stream().filter(s -> s.is(block.asItem())).findFirst().orElseThrow();
        var unpacked = new TimeTechInterfaceBlockEntity(be.getBlockPos(), state);
        unpacked.setLevel(h.getLevel());
        try {
            unpacked.importSettings(appeng.util.SettingsFrom.DISMANTLE_ITEM, packed.getComponents(), player);
            h.assertTrue(unpacked.getStorage().getAmount(0) == 17 && unpacked.getStorage().getAmount(1) == 1000,
                    "Dismantling retains real item and fluid stock in the single interface item");
        } finally { unpacked.setRemoved(); }
        h.succeed();
    }
}
