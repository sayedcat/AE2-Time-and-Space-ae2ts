package org.ae2ts.ae2ts;

import java.util.ArrayList;
import java.util.List;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.SlotSemantics;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import org.ae2ts.ae2ts.provider.ExtendedConjugatePatternProviderBlockEntity;
import org.ae2ts.ae2ts.provider.ExtendedConjugatePatternProviderMenu;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExtendedConjugatePatternProviderGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);

    private static ItemStack pattern() {
        return PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(Items.DIAMOND), 1)),
                List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT), 1)));
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void pagesUseSeparateSlotsAndRejectHiddenInteractions(GameTestHelper h) {
        h.setBlock(POS, ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
        var be = (ExtendedConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
        var encoded = pattern();
        var inventory = be.getLogic().getPatternInv();
        for (int i = 0; i < 72; i++) inventory.setItemDirect(i, encoded.copy());
        var player = GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY() + .5, be.getBlockPos().getZ() + .5);
            be.openMenu(player, MenuLocators.forBlockEntity(be));
            h.assertTrue(player.containerMenu instanceof ExtendedConjugatePatternProviderMenu
                            && player.containerMenu.getType() == ConjugatePatternProviderRegistration.EXTENDED_MENU.get(),
                    "The extended provider opens its own paged menu");
            var menu = (ExtendedConjugatePatternProviderMenu) player.containerMenu;
            var slots = menu.getSlots(SlotSemantics.ENCODED_PATTERN);
            h.assertTrue(menu.slots.size() >= 118 && slots.size() == 72 && menu.getCurrentPage() == 0
                            && menu.slots.stream().filter(menu::isPlayerSideSlot).count() == 36,
                    "All seventy-two pattern slots synchronize beside nine return and thirty-six player slots");
            for (int i = 0; i < 72; i++) h.assertTrue(slots.get(i).isActive() == (i < 36),
                    "Only the first thirty-six slots are displayed on page one");
            menu.quickMoveStack(player, slots.get(71).index);
            menu.clicked(slots.get(71).index, 0, ClickType.PICKUP, player);
            h.assertTrue(inventory.getStackInSlot(71).is(AEItems.PROCESSING_PATTERN.asItem()) && menu.getCarried().isEmpty(),
                    "Hidden page slots cannot be taken by forged clicks or quick moves");
            menu.receiveClientAction("ae2tsSelectPatternPage", "1");
            h.assertTrue(menu.getCurrentPage() == 1, "The actual registered page action selects page two");
            for (int i = 0; i < 72; i++) h.assertTrue(slots.get(i).isActive() == (i >= 36),
                    "Page two shows slots thirty-seven through seventy-two");
            menu.quickMoveStack(player, slots.get(71).index);
            h.assertTrue(inventory.getStackInSlot(71).isEmpty(), "The last pattern can be shift-clicked out");
            // A free slot on the hidden page must not receive the pattern during quick insertion.
            inventory.setItemDirect(0, ItemStack.EMPTY);
            var playerSlot = menu.slots.stream().filter(slot -> menu.isPlayerSideSlot(slot)
                    && slot.getItem().is(AEItems.PROCESSING_PATTERN.asItem())).findFirst().orElseThrow();
            menu.quickMoveStack(player, playerSlot.index);
            h.assertTrue(inventory.getStackInSlot(0).isEmpty()
                            && ItemStack.isSameItemSameComponents(inventory.getStackInSlot(71), encoded),
                    "Shift-click inserts into the displayed page even if the hidden page has an empty slot");
            menu.receiveClientAction("ae2tsSelectPatternPage", "-1");
            menu.receiveClientAction("ae2tsSelectPatternPage", "2");
            menu.receiveClientAction("ae2tsSelectPatternPage", "null");
            h.assertTrue(menu.getCurrentPage() == 1, "Invalid page requests cannot change or break the menu");
            menu.receiveClientAction("ae2tsSelectPatternPage", "0");
            h.assertTrue(menu.getCurrentPage() == 0 && slots.getFirst().isActive() && !slots.getLast().isActive(),
                    "Previous page restores the original visible slots");
            player.closeContainer();
            be.openMenu(player, MenuLocators.forBlockEntity(be));
            h.assertTrue(((ExtendedConjugatePatternProviderMenu) player.containerMenu).getCurrentPage() == 0,
                    "Reopening starts on page one without altering stored patterns");
        } finally {
            player.closeContainer();
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void seventyTwoPatternsPersistAndDropWithOwnIdentity(GameTestHelper h) {
        var block = ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get();
        var item = ConjugatePatternProviderRegistration.EXTENDED_ITEM.get();
        h.setBlock(POS, block);
        var be = (ExtendedConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
        h.assertTrue(Block.byItem(item) == block && be.getMainMenuIcon().is(item)
                        && be.getTerminalIcon().equals(AEItemKey.of(item)) && be.getName().equals(item.getDescription()),
                "The expanded variant has its own block, item, terminal icon and translated menu title");
        h.assertTrue(be.isVisibleInTerminal() && be.getTerminalPatternInventory().size() == 72,
                "Pattern access terminals can edit all seventy-two patterns");
        for (int i = 0; i < 72; i++) be.getLogic().getPatternInv().setItemDirect(i, pattern());
        be.getLogic().getReturnInv().setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 7));
        be.getLogic().setPriority(13);
        var restored = new ExtendedConjugatePatternProviderBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel());
        try {
            restored.loadWithComponents(be.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
            for (int i = 0; i < 72; i++) h.assertTrue(ItemStack.isSameItemSameComponents(
                    restored.getLogic().getPatternInv().getStackInSlot(i), pattern()), "Every pattern survives save and reload");
            h.assertTrue(restored.getLogic().getPriority() == 13 && restored.getLogic().getReturnInv().getAmount(0) == 7,
                    "Priority and return buffer also survive reload");
            var drops = new ArrayList<ItemStack>();
            restored.addAdditionalDrops(h.getLevel(), be.getBlockPos(), drops);
            h.assertTrue(drops.stream().filter(stack -> stack.is(AEItems.PROCESSING_PATTERN.asItem()))
                            .mapToInt(ItemStack::getCount).sum() == 72,
                    "Breaking the extended provider drops all patterns from both pages");
            var blockDrops = Block.getDrops(be.getBlockState(), h.getLevel(), be.getBlockPos(), be, null,
                    new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(blockDrops.size() == 1 && blockDrops.getFirst().is(item), "Mining returns the extended provider item");
            be.clearContent();
            h.assertTrue(be.getLogic().getPatternInv().isEmpty(), "Dismantling clears both pages after the drops are collected");
        } finally {
            restored.setRemoved();
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void lastPatternWorksWithoutOpeningItsPage(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS, ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());
        h.setBlock(3, 1, 1, Blocks.CHEST);
        h.runAtTickTime(100, () -> {
            var be = (ExtendedConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
            var node = be.getGridNode(Direction.WEST);
            h.assertTrue(node != null && node.isActive() && GridHelper.getNodeHost(h.getLevel(), be.getBlockPos()) == be,
                    "The expanded provider uses a real ME grid node and channel");
            be.getLogic().getPatternInv().setItemDirect(71, pattern());
            be.getLogic().updatePatterns();
            var details = PatternDetailsHelper.decodePattern(pattern(), h.getLevel());
            var input = new KeyCounter();
            input.add(AEItemKey.of(Items.DIAMOND), 1);
            h.assertTrue(be.getLogic().pushPattern(details, new KeyCounter[]{input}),
                    "The seventy-second pattern dispatches without the UI page being open");
            var chest = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    h.absolutePos(new BlockPos(3, 1, 1)), Direction.WEST);
            h.assertTrue(chest != null && chest.getStackInSlot(0).is(Items.DIAMOND),
                    "The actual ingredient reaches the neighboring machine inventory");
            h.runAfterDelay(10, () -> {
                boolean published = false;
                for (var provider : ((appeng.me.service.CraftingService) node.getGrid().getCraftingService()).getProviders(details))
                    if (provider == be.getLogic()) published = true;
                h.assertTrue(published, "Network crafting publishes the last pattern on page two");
                h.succeed();
            });
        });
    }
}
