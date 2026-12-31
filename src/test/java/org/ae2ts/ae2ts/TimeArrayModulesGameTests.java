package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.block.TimeAccessPortMenu;
import org.ae2ts.ae2ts.block.TimeArrayModules;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeArrayModulesGameTests {
    private static final int[] COUNTS = {12, 10, 4, 50};

    private static AccessPortBlockEntity placePort(GameTestHelper h) {
        var pos = new BlockPos(2, 2, 2);
        h.setBlock(pos, AccessPortRegistration.TIME_CUBE.block().get());
        return (AccessPortBlockEntity) h.getBlockEntity(pos);
    }

    private static ItemStack unit(int slot) {
        return new ItemStack(TimeArrayModules.item(slot), COUNTS[slot]);
    }

    @GameTest(template = "empty")
    public static void missingInstantSlotSurvivesLegacyReload(GameTestHelper h) {
        var port = placePort(h);
        var registries = h.getLevel().registryAccess();
        var old = new SimpleContainer(unit(0), unit(1), ItemStack.EMPTY, unit(3));
        var tag = port.saveWithFullMetadata(registries);
        tag.put("EmbeddedModules", old.createTag(registries));
        port.loadWithComponents(tag, registries);
        h.assertTrue(port.installed(2) == 0 && ItemStack.matches(port.modules.getItem(3), unit(3)),
                "Legacy 12/10/0/50 must leave instant empty, got " + port.modules.getItems());
        var player = GameTestPlayers.create(h);
        try {
            var menu = new TimeAccessPortMenu(1, player.getInventory(), port);
            h.assertTrue(!menu.getSlot(38).hasItem() && ItemStack.matches(menu.getSlot(39).getItem(), unit(3)),
                    "Menu shows all 50 entropy units in the fourth slot");
            player.getInventory().setItem(9, unit(2));
            menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
            h.assertTrue(ItemStack.matches(menu.getSlot(38).getItem(), unit(2)) && port.installed(3) == 50
                    && player.getInventory().getItem(9).isEmpty(), "Instant slot still accepts four units");
        } finally {
            player.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void misplacedAndExcessStacksRemainRecoverable(GameTestHelper h) {
        var port = placePort(h);
        var registries = h.getLevel().registryAccess();
        var extra = unit(3).copyWithCount(7);
        extra.set(DataComponents.CUSTOM_NAME, Component.literal("extra"));
        var oversized = unit(2).copyWithCount(6);
        // The first entry is a duplicate. The instant and parallel stacks have swapped slot IDs.
        var list = new SimpleContainer(extra, oversized, unit(1), unit(3)).createTag(registries);
        for (int i = 0; i < list.size(); i++) list.getCompound(i).putByte("Slot", (byte)i);
        var tag = port.saveWithFullMetadata(registries);
        tag.put("EmbeddedModules", list);
        for (int pass = 0; pass < 3; pass++) {
            port.loadWithComponents(tag, registries);
            h.assertTrue(port.modules.getItem(0).isEmpty()
                    && ItemStack.matches(port.modules.getItem(1), unit(1))
                    && ItemStack.matches(port.modules.getItem(2), oversized)
                    && ItemStack.matches(port.modules.getItem(3), unit(3)),
                    "Preserve the valid entropy stack, correct swapped IDs and retain all excess units for removal");
            tag = port.saveWithFullMetadata(registries);
        }
        var taken = port.modules.removeItem(3, 50);
        AccessPortBlockEntity.serverTick(h.getLevel(), port.getBlockPos(), port.getBlockState(), port);
        h.assertTrue(ItemStack.matches(taken, unit(3)) && ItemStack.matches(port.modules.getItem(3), extra),
                "Extra stack is recoverable in its own slot after removal");
        tag.remove("EmbeddedModules");
        port.loadWithComponents(tag, registries);
        h.assertTrue(port.modules.isEmpty(), "Loading an empty inventory clears stale stacks");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void duplicateEntropyNeverEntersInstantSlot(GameTestHelper h) {
        var port = placePort(h);
        var level = h.getLevel();
        var registries = level.registryAccess();
        var old = new SimpleContainer(unit(0), unit(1), unit(3), unit(3));
        var tag = port.saveWithFullMetadata(registries);
        tag.put("EmbeddedModules", old.createTag(registries));
        for (int i = 0; i < 3; i++) {
            port.loadWithComponents(tag, registries);
            h.assertTrue(port.installed(2) == 0 && port.installed(3) == 50, "Duplicate never occupies the instant slot");
            tag = port.saveWithFullMetadata(registries);
        }
        var pos = port.getBlockPos();
        level.destroyBlock(pos, true);
        int dropped = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(1)).stream()
                .filter(e -> e.getItem().is(TimeArrayModules.item(3))).mapToInt(e -> e.getItem().getCount()).sum();
        h.assertTrue(dropped == 100, "Both entropy stacks drop exactly once, got " + dropped);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void allSparseLayoutsSurviveRepeatedSaves(GameTestHelper h) {
        var port = placePort(h);
        var registries = h.getLevel().registryAccess();
        for (int mask = 0; mask < 16; mask++) {
            var expected = new SimpleContainer(4);
            for (int i = 0; i < 4; i++) {
                if ((mask & (1 << i)) == 0) continue;
                var stack = unit(i);
                stack.set(DataComponents.CUSTOM_NAME, Component.literal("module-" + i));
                expected.setItem(i, stack);
            }
            var tag = port.saveWithFullMetadata(registries);
            tag.put("EmbeddedModules", expected.createTag(registries));
            for (int pass = 0; pass < 20; pass++) {
                var copy = (AccessPortBlockEntity) BlockEntity.loadStatic(
                        port.getBlockPos(), port.getBlockState(), tag, registries);
                h.assertTrue(copy != null, "Controller loads");
                for (int i = 0; i < 4; i++) {
                    h.assertTrue(ItemStack.matches(copy.modules.getItem(i), expected.getItem(i)),
                            "Wrong stack for layout " + mask + ", pass " + pass + ", slot " + i);
                }
                tag = copy.saveWithFullMetadata(registries);
                ListTag saved = tag.getList("EmbeddedModules", Tag.TAG_COMPOUND);
                h.assertTrue(saved.size() == Integer.bitCount(mask), "Only occupied slots saved");
                for (int i = 0; i < saved.size(); i++) {
                    var entry = saved.getCompound(i);
                    h.assertTrue(entry.contains("Slot", Tag.TAG_BYTE)
                            && ItemStack.matches(ItemStack.parseOptional(registries, entry), expected.getItem(entry.getByte("Slot"))),
                            "Each stack retains its slot number");
                }
            }
        }
        h.succeed();
    }
}
