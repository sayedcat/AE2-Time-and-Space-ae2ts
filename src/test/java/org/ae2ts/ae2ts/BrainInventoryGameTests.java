package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.blockentity.networking.CreativeEnergyCellBlockEntity;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.helpers.InventoryAction;
import appeng.menu.SlotSemantics;
import appeng.menu.me.crafting.CraftAmountMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crafting.memory.MemoryCrafting;
import org.ae2ts.ae2ts.crafting.memory.RecipeMemory;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class BrainInventoryGameTests {
    @GameTest(template = "empty", timeoutTicks = 250)
    public static void terminalLifecycle(GameTestHelper h) {
        var pos = new BlockPos(2, 1, 1);
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(pos, AEBlocks.WIRELESS_ACCESS_POINT.block());
        h.runAtTickTime(5, () -> {
            var power = (CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(pos);
            if (power.getActionableNode().getGrid() != ap.getActionableNode().getGrid())
                GridHelper.createConnection(power.getActionableNode(), ap.getActionableNode());
        });
        h.runAtTickTime(80, () -> {
            var p = GameTestPlayers.create(h);
            // Keep this lifecycle regression on the survival path. Creative mode has
            // a separate vanilla-tab transition covered by the client smoke test.
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            BrainInterfaceNetwork.openInventory(p);
            h.assertTrue(p.containerMenu == p.inventoryMenu, "No terminal without implant");
            var ap = (WirelessAccessPointBlockEntity) h.getBlockEntity(pos);
            var grid = ap.getActionableNode().getGrid();
            var stock = new KeyCounter();
            var log = AEItemKey.of(Items.OAK_LOG);
            stock.add(log, 2);
            grid.getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage() {
                public Component getDescription() { return Component.literal("test"); }
                public long insert(AEKey key, long n, Actionable action, IActionSource source) {
                    if (action == Actionable.MODULATE) stock.add(key, n);
                    return n;
                }
                public long extract(AEKey key, long n, Actionable action, IActionSource source) {
                    long taken = Math.min(n, stock.get(key));
                    if (action == Actionable.MODULATE) stock.remove(key, taken);
                    return taken;
                }
                public void getAvailableStacks(KeyCounter keys) { keys.addAll(stock); }
            }));
            grid.getStorageService().invalidateCache();
            var implant = Ae2ts.BRAIN_INTERFACE.toStack();
            new BrainInterfaceItem.LinkHandler().link(implant, GlobalPos.of(h.getLevel().dimension(), ap.getBlockPos()));
            BrainInterfaceManager.install(p, implant);
            p.getInventory().setItem(8, appeng.core.definitions.AEItems.NETWORK_TOOL.stack());
            BrainInterfaceNetwork.openInventory(p);
            var menu = (BrainInventoryMenu) p.containerMenu;
            menu.broadcastChanges();
            h.assertTrue(!menu.isPlayerInventorySlotLocked(8) && !menu.getToolbox().isPresent(),
                    "Backpack leaves the network tool movable");
            h.assertTrue(menu.getGridNode().getGrid() == grid && menu.getLinkStatus().connected(), "Bound grid");
            h.assertTrue(MemoryCrafting.supported(menu), "Real 3x3 crafting terminal");
            menu.handleInteraction(1, InventoryAction.PICKUP_OR_SET_DOWN);
            h.assertTrue(menu.getCarried().is(Items.OAK_LOG) && menu.getCarried().getCount() == 2
                    && stock.get(log) == 0, "Take from network");
            menu.toggle();
            h.assertTrue(p.containerMenu == menu, "Cannot toggle with a carried stack");
            menu.handleInteraction(-1, InventoryAction.PICKUP_OR_SET_DOWN);
            h.assertTrue(menu.getCarried().isEmpty() && stock.get(log) == 2, "Return to network");
            menu.getConfigManager().putSetting(Settings.SORT_DIRECTION, SortDir.DESCENDING);
            var slots = menu.getSlots(SlotSemantics.CRAFTING_GRID);
            for (int i = 0; i < 9; i++) if (i != 4) slots.get(i).set(new ItemStack(Items.OAK_PLANKS));
            menu.slotsChanged(p.getInventory());
            h.assertTrue(menu.getSlots(SlotSemantics.CRAFTING_RESULT).getFirst().getItem().is(Items.CHEST), "Chest recipe");
            menu.toggle();
            var compact = (BrainInventoryMenu) p.containerMenu;
            h.assertTrue(compact.hidden() && compact.getGridNode() == null, "No network in compact inventory");
            p.closeContainer();
            BrainInterfaceNetwork.openInventory(p);
            compact = (BrainInventoryMenu) p.containerMenu;
            h.assertTrue(compact.hidden() && compact.getSlots(SlotSemantics.CRAFTING_RESULT).getFirst().getItem().is(Items.CHEST),
                    "Toggle and grid survive closing");
            var helmet = compact.getSlots(SlotSemantics.STORAGE).getFirst();
            h.assertTrue(helmet.mayPlace(new ItemStack(Items.IRON_HELMET)) && !helmet.mayPlace(new ItemStack(Items.DIRT)),
                    "Vanilla armor rules");
            var result = (appeng.menu.slot.CraftingTermSlot) compact.getSlots(SlotSemantics.CRAFTING_RESULT).getFirst();
            result.doClick(InventoryAction.CRAFT_ITEM, p);
            h.assertTrue(compact.getCarried().is(Items.CHEST) && compact.getCarried().getCount() == 1
                    && compact.getCraftingMatrix().isEmpty(), "Manual crafting works with terminal hidden");
            compact.setCarried(ItemStack.EMPTY);
            p.getInventory().setItem(0, new ItemStack(Items.IRON_HELMET));
            compact.quickMoveStack(p, 0);
            h.assertTrue(helmet.getItem().is(Items.IRON_HELMET) && p.getInventory().getItem(0).isEmpty(),
                    "Quick equip from hotbar");
            compact.quickMoveStack(p, helmet.index);
            h.assertTrue(!helmet.hasItem() && p.getInventory().countItem(Items.IRON_HELMET) == 1, "Unequip once");
            p.getInventory().clearContent();
            compact.getSlots(SlotSemantics.CRAFTING_GRID).getFirst().set(new ItemStack(Items.DIAMOND, 3));
            p.closeContainer();
            BrainInterfaceManager.uninstall(p);
            var returnedImplant = p.getInventory().items.stream().filter(s -> s.is(Ae2ts.BRAIN_INTERFACE.get())).findFirst().orElseThrow();
            BrainInterfaceManager.install(p, returnedImplant);
            BrainInterfaceNetwork.openInventory(p);
            compact = (BrainInventoryMenu) p.containerMenu;
            h.assertTrue(compact.hidden() && compact.getCraftingMatrix().getStackInSlot(0).getCount() == 3,
                    "Reinstalled interface restores grid and toggle");
            compact.clearToPlayerInventory();
            h.assertTrue(p.getInventory().countItem(Items.DIAMOND) == 3 && compact.getCraftingMatrix().isEmpty(),
                    "All contents return once");
            p.getInventory().clearContent();
            compact.toggle();
            var reopened = (BrainInventoryMenu) p.containerMenu;
            h.assertTrue(!reopened.hidden() && reopened.getConfigManager().getSetting(Settings.SORT_DIRECTION) == SortDir.DESCENDING,
                    "View preference retained");
            RecipeMemory.toggle(p, ResourceLocation.parse("minecraft:oak_planks"));
            RecipeMemory.toggle(p, ResourceLocation.parse("minecraft:stick"));
            CraftAmountMenu.open(p, reopened.getLocator(), AEItemKey.of(Items.STICK), 8);
            h.assertTrue(MemoryCrafting.start(p, (CraftAmountMenu) p.containerMenu, 8), "Start memory crafting");
            h.runAfterDelay(60, () -> {
                var returned = (BrainInventoryMenu) p.containerMenu;
                h.assertTrue(stock.get(AEItemKey.of(Items.STICK)) == 8 && stock.get(log) == 1, "One log to eight sticks");
                h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
                h.assertTrue(returned.getGridNode() == null && returned.getHost().getInventory().extract(log, 1,
                        Actionable.MODULATE, IActionSource.ofPlayer(p)) == 0, "Disconnected access point denies extraction");
                p.closeContainer();
                BrainInterfaceManager.uninstall(p);
                BrainInterfaceNetwork.openInventory(p);
                h.assertTrue(p.containerMenu == p.inventoryMenu && !returned.stillValid(p), "Removal revokes access");
                p.server.getPlayerList().remove(p);
                h.succeed();
            });
        });
    }
}
