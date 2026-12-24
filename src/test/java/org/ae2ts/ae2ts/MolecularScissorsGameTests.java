package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.core.definitions.AEItems;
import appeng.me.storage.NetworkStorage;
import appeng.menu.AEBaseMenu;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MolecularScissorsGameTests {
    private static final class Menu extends AEBaseMenu {
        Menu(Inventory inventory) {
            super(null, 1, inventory, null);
            createPlayerInventorySlots(inventory);
        }
    }

    @GameTest(template = "empty")
    public static void networkToolStyleSlotsRejectClicksAndShift(GameTestHelper h) {
        var player = GameTestPlayers.create(h);
        try {
            player.getInventory().clearContent();
            for (int index : new int[]{0, 17, 35}) player.getInventory().setItem(index, ModItem.MOLECULAR_SCISSORS.toStack());
            player.getInventory().setItem(8, Items.IRON_INGOT.getDefaultInstance());
            var menu = new Menu(player.getInventory());
            for (int index : new int[]{0, 17, 35}) {
                var slot = menu.slots.stream().filter(s -> s.getContainerSlot() == index).findFirst().orElseThrow();
                h.assertTrue(menu.isPlayerInventorySlotLocked(index) && !slot.mayPickup(player), "All scissors use AE disabled slots");
                menu.clicked(slot.index, 0, ClickType.PICKUP, player);
                menu.quickMoveStack(player, slot.index);
                h.assertTrue(slot.getItem().is(ModItem.MOLECULAR_SCISSORS.get()) && menu.getCarried().isEmpty(), "Click and shift preserve scissors");
            }
            h.assertTrue(!menu.isPlayerInventorySlotLocked(8), "Ordinary items remain movable");
            var ordinary = menu.slots.stream().filter(s -> s.getContainerSlot() == 8).findFirst().orElseThrow();
            menu.clicked(ordinary.index, 0, ClickType.PICKUP, player);
            h.assertTrue(menu.getCarried().is(Items.IRON_INGOT), "Ordinary pickup still works");
            h.succeed();
        } finally { player.connection.disconnect(net.minecraft.network.chat.Component.literal("done")); }
    }

    @GameTest(template = "empty")
    public static void playerInsertionRejectedButExistingToolsRetrievable(GameTestHelper h) {
        var player = GameTestPlayers.create(h);
        try {
            var storage = new NetworkStorage();
            storage.mount(0, StorageCells.getCellInventory(AEItems.ITEM_CELL_4K.stack(), null));
            var tool = AEItemKey.of(ModItem.MOLECULAR_SCISSORS.get());
            var source = IActionSource.ofPlayer(player);
            for (var mode : Actionable.values()) {
                h.assertTrue(storage.insert(tool, 1, mode, source) == 0, "Player simulation and actual insertion refuse scissors");
            }
            h.assertTrue(storage.insert(AEItemKey.of(Items.IRON_INGOT), 3, Actionable.MODULATE, source) == 3, "Ordinary player insertion works");
            h.assertTrue(storage.insert(tool, 1, Actionable.MODULATE, IActionSource.empty()) == 1, "Automation is unchanged");
            h.assertTrue(storage.extract(tool, 1, Actionable.MODULATE, source) == 1, "Existing tool can be taken out");
            h.assertTrue(storage.getAvailableStacks().get(tool) == 0, "No duplicate or stuck tool remains");
            h.succeed();
        } finally { player.connection.disconnect(net.minecraft.network.chat.Component.literal("done")); }
    }
}
