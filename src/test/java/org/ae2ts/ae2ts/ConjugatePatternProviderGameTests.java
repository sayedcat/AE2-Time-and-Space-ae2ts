package org.ae2ts.ae2ts;

import java.util.ArrayList;
import java.util.List;
import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.block.crafting.PatternProviderBlock;
import appeng.block.crafting.PushDirection;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlockEntity;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConjugatePatternProviderGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);

    private static ItemStack encodedPattern(GameTestHelper h) {
        return PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(AEItemKey.of(Items.DIAMOND), 1)),
                List.of(new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT), 1)));
    }

    @GameTest(template = "empty", timeoutTicks = 180)
    public static void patternsDispatchBlockingAndReturnAutomation(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(POS, ConjugatePatternProviderRegistration.BLOCK.get());
        h.setBlock(3, 1, 1, Blocks.CHEST);
        h.runAtTickTime(100, () -> {
            var be = (ConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
            var node = be.getGridNode(Direction.WEST);
            h.assertTrue(node != null && node.isActive(), "Provider receives real ME power and a channel");
            h.assertTrue(GridHelper.getNodeHost(h.getLevel(), be.getBlockPos()) == be,
                    "The registered capability exposes the custom block to ME cables");
            var patterns = be.getLogic().getPatternInv();
            h.assertTrue(patterns.size() == 36, "The base provider has thirty-six real pattern slots");
            var encoded = encodedPattern(h);
            patterns.setItemDirect(35, encoded);
            be.getLogic().updatePatterns();
            var pattern = PatternDetailsHelper.decodePattern(encoded, h.getLevel());
            var chest = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK,
                    h.absolutePos(new BlockPos(3, 1, 1)), Direction.WEST);
            h.assertTrue(chest != null, "Target chest exposes its actual inventory");
            var inputs = new KeyCounter();
            inputs.add(AEItemKey.of(Items.DIAMOND), 1);
            h.assertTrue(be.getLogic().pushPattern(pattern, new KeyCounter[]{inputs}),
                    "The custom provider dispatches encoded ingredients through AE2");
            h.assertTrue(chest.getStackInSlot(0).is(Items.DIAMOND) && chest.getStackInSlot(0).getCount() == 1,
                    "Exactly one real ingredient reaches the adjacent chest");
            be.getConfigManager().putSetting(Settings.BLOCKING_MODE, YesNo.YES);
            var blocked = new KeyCounter();
            blocked.add(AEItemKey.of(Items.DIAMOND), 1);
            h.assertFalse(be.getLogic().pushPattern(pattern, new KeyCounter[]{blocked}),
                    "Blocking mode refuses a second batch while its ingredient is present");
            h.assertTrue(blocked.get(AEItemKey.of(Items.DIAMOND)) == 1, "Rejected input is not consumed");

            var returned = new KeyCounter();
            node.getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(new MEStorage() {
                @Override public Component getDescription() { return Component.literal("Conjugate test storage"); }
                @Override public long insert(AEKey key, long amount, Actionable action, IActionSource source) {
                    if (action == Actionable.MODULATE) returned.add(key, amount);
                    return amount;
                }
                @Override public void getAvailableStacks(KeyCounter stacks) { stacks.addAll(returned); }
            }));
            var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), Direction.SOUTH);
            h.assertTrue(handler != null && h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                            be.getBlockPos(), Direction.SOUTH) != null,
                    "AE2's generic return inventory exposes both item and fluid automation");
            h.assertTrue(handler.insertItem(0, new ItemStack(Items.IRON_INGOT, 7), false).isEmpty(),
                    "Finished products can enter through the external return inventory");
            h.runAfterDelay(25, () -> {
                h.assertTrue(returned.get(AEItemKey.of(Items.IRON_INGOT)) == 7 && be.getLogic().getReturnInv().isEmpty(),
                        "Every returned item enters network storage once");
                boolean published = false;
                for (var provider : ((appeng.me.service.CraftingService) node.getGrid().getCraftingService()).getProviders(pattern))
                    if (provider == be.getLogic()) published = true;
                h.assertTrue(published, "The network crafting service sees and dispatches the thirty-sixth pattern slot");
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void menuIdentityDirectionsPersistenceAndDrops(GameTestHelper h) {
        var block = ConjugatePatternProviderRegistration.BLOCK.get();
        var item = ConjugatePatternProviderRegistration.ITEM.get();
        h.setBlock(POS, block);
        var be = (ConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
        h.assertTrue(Block.byItem(item) == block && be.getTerminalIcon().equals(AEItemKey.of(item))
                        && be.getMainMenuIcon().is(item),
                "Placed block, terminal and menu all use the new provider item");
        h.assertTrue(be.getName().equals(item.getDescription()), "Default menu title uses the new provider name");
        h.assertTrue(be.getTargets().size() == 6, "New providers use AE2's six-sided targeting");
        var encoded = encodedPattern(h);
        for (int i = 0; i < 36; i++) be.getLogic().getPatternInv().setItemDirect(i, encoded.copy());
        be.getLogic().getReturnInv().setStack(0, new GenericStack(AEItemKey.of(Items.IRON_INGOT), 7));
        be.getConfigManager().putSetting(Settings.BLOCKING_MODE, YesNo.YES);
        be.getLogic().setPriority(42);
        be.setName("共轭测试");
        block.setSide(h.getLevel(), be.getBlockPos(), Direction.WEST);
        h.assertTrue(be.getBlockState().getValue(PatternProviderBlock.PUSH_DIRECTION) == PushDirection.EAST
                        && be.getTargets().equals(java.util.EnumSet.of(Direction.EAST)),
                "Wrench direction selection points to the opposite side of the clicked face");
        var sides = be.getGridConnectableSides(be.getOrientation());
        h.assertTrue(!sides.contains(Direction.EAST) && sides.size() == 5,
                "Directed output follows AE2's cable connection rules");

        var saved = be.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored = new ConjugatePatternProviderBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel());
        restored.loadWithComponents(saved, h.getLevel().registryAccess());
        h.assertTrue(ItemStack.isSameItemSameComponents(restored.getLogic().getPatternInv().getStackInSlot(0), encoded)
                        && ItemStack.isSameItemSameComponents(restored.getLogic().getPatternInv().getStackInSlot(35), encoded)
                        && restored.getLogic().getPatternInv().size() == 36
                        && restored.getLogic().getReturnInv().getAmount(0) == 7
                        && restored.getConfigManager().getSetting(Settings.BLOCKING_MODE) == YesNo.YES
                        && restored.getLogic().getPriority() == 42 && restored.getName().getString().equals("共轭测试"),
                "Patterns, return buffer, settings, priority and custom name survive reload");
        var player = GameTestPlayers.create(h);
        try {
            player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY() + .5, be.getBlockPos().getZ() + .5);
            be.openMenu(player, appeng.menu.locator.MenuLocators.forBlockEntity(be));
            h.assertTrue(player.containerMenu instanceof PatternProviderMenu
                            && player.containerMenu.getType() == ConjugatePatternProviderRegistration.MENU.get(),
                    "Right-click opens the custom titled menu through AE2's server and client locator");
            var menu = (PatternProviderMenu) player.containerMenu;
            var patternSlots = menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);
            h.assertTrue(menu.slots.size() >= 82 && patternSlots.size() == 36
                            && menu.slots.stream().filter(menu::isPlayerSideSlot).count() == 36,
                    "The synchronized menu contains 36 patterns, 9 return slots and player inventory");
            menu.quickMoveStack(player, menu.slots.indexOf(patternSlots.getLast()));
            h.assertTrue(be.getLogic().getPatternInv().getStackInSlot(35).isEmpty(),
                    "Shift-click can remove the thirty-sixth pattern");
            for (var slot : menu.getSlots(appeng.menu.SlotSemantics.PLAYER_INVENTORY)) {
                if (slot.getItem().is(AEItems.PROCESSING_PATTERN.asItem())) {
                    menu.quickMoveStack(player, menu.slots.indexOf(slot));
                    break;
                }
            }
            for (var slot : menu.getSlots(appeng.menu.SlotSemantics.PLAYER_HOTBAR)) {
                if (slot.getItem().is(AEItems.PROCESSING_PATTERN.asItem())) {
                    menu.quickMoveStack(player, menu.slots.indexOf(slot));
                    break;
                }
            }
            h.assertTrue(ItemStack.isSameItemSameComponents(be.getLogic().getPatternInv().getStackInSlot(35), encoded),
                    "Shift-click restores the pattern into the free thirty-sixth slot");
            h.assertTrue(be.isVisibleInTerminal() && be.getTerminalPatternInventory() == be.getLogic().getPatternInv(),
                    "The pattern access terminal can edit this provider");
            var drops = Block.getDrops(be.getBlockState(), h.getLevel(), be.getBlockPos(), be, null,
                    new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(item), "Mining drops the custom provider block item");
            var contents = new ArrayList<ItemStack>();
            be.addAdditionalDrops(h.getLevel(), be.getBlockPos(), contents);
            h.assertTrue(contents.stream().filter(stack -> stack.is(AEItems.PROCESSING_PATTERN.asItem()))
                            .mapToInt(ItemStack::getCount).sum() == 36
                            && contents.stream().filter(stack -> stack.is(Items.IRON_INGOT)).mapToInt(ItemStack::getCount).sum() == 7,
                    "Dismantling preserves all thirty-six encoded patterns and exact return-buffer contents");
        } finally {
            player.closeContainer();
            restored.setRemoved();
            h.getLevel().getServer().getPlayerList().remove(player);
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void oldNineSlotSaveExpandsWithoutLosingPatterns(GameTestHelper h) {
        h.setBlock(POS, ConjugatePatternProviderRegistration.BLOCK.get());
        var be = (ConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
        var legacy = new appeng.blockentity.crafting.PatternProviderBlockEntity(
                ConjugatePatternProviderRegistration.ENTITY.get(), be.getBlockPos(), be.getBlockState());
        legacy.setLevel(h.getLevel());
        var encoded = encodedPattern(h);
        legacy.getLogic().getPatternInv().setItemDirect(0, encoded.copy());
        legacy.getLogic().getPatternInv().setItemDirect(8, encoded.copy());
        legacy.getLogic().setPriority(7);
        be.loadWithComponents(legacy.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        var inventory = be.getLogic().getPatternInv();
        h.assertTrue(inventory.size() == 36 && ItemStack.isSameItemSameComponents(inventory.getStackInSlot(0), encoded)
                        && ItemStack.isSameItemSameComponents(inventory.getStackInSlot(8), encoded)
                        && inventory.getStackInSlot(35).isEmpty() && be.getLogic().getPriority() == 7,
                "Existing nine-slot saves expand to thirty-six slots while retaining patterns and configuration");
        legacy.setRemoved();
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void oldFortyFourSlotSaveReturnsOverflowExactlyOnce(GameTestHelper h) {
        h.setBlock(POS, ConjugatePatternProviderRegistration.BLOCK.get());
        var be = (ConjugatePatternProviderBlockEntity) h.getBlockEntity(POS);
        var registries = h.getLevel().registryAccess();
        var legacy = be.saveWithoutMetadata(registries);
        var items = new net.minecraft.nbt.ListTag();
        var encoded = encodedPattern(h);
        for (int i = 0; i < 44; i++) {
            var entry = new net.minecraft.nbt.CompoundTag();
            entry.putInt("Slot", i);
            items.add(encoded.save(registries, entry));
        }
        legacy.put("patterns", items);
        be.loadWithComponents(legacy, registries);
        h.assertTrue(be.getLogic().getPatternInv().size() == 36
                        && ItemStack.isSameItemSameComponents(be.getLogic().getPatternInv().getStackInSlot(35), encoded),
                "The first thirty-six slots remain installed when loading the old forty-four-slot save");
        var beforeReady = be.saveWithoutMetadata(registries);
        h.assertTrue(beforeReady.getList("Ae2tsOverflowPatterns", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 8,
                "All eight excess patterns survive a save before the block becomes ready");
        be.loadWithComponents(beforeReady, registries);
        var drops = new ArrayList<ItemStack>();
        be.addAdditionalDrops(h.getLevel(), be.getBlockPos(), drops);
        h.assertTrue(drops.stream().filter(stack -> stack.is(AEItems.PROCESSING_PATTERN.asItem()))
                        .mapToInt(ItemStack::getCount).sum() == 44,
                "Breaking the block before initialization also retains the eight excess patterns");
        h.runAfterDelay(5, () -> {
            h.assertItemEntityCountIs(AEItems.PROCESSING_PATTERN.asItem(), POS, 3, 8);
            h.assertTrue(!be.saveWithoutMetadata(registries).contains("Ae2tsOverflowPatterns"),
                    "Overflow is cleared after it is returned into the world");
            h.runAfterDelay(5, () -> {
                h.assertItemEntityCountIs(AEItems.PROCESSING_PATTERN.asItem(), POS, 3, 8);
                h.succeed();
            });
        });
    }
}
