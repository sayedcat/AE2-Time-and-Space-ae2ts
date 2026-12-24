package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimePressGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void mysteriousCubePressDrops(GameTestHelper h) {
        var press = ModItem.TIME_PRESS.get();
        var pressTag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ae2", "inscriber_presses"));
        h.assertTrue(!new ItemStack(press).is(pressTag), "Time press must not join AE mysterious cube loot tag");
        var state = AEBlocks.MYSTERIOUS_CUBE.block().defaultBlockState();
        var pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, state);
        for (int i = 0; i < 16; i++) {
            var tool = new ItemStack(Items.DIAMOND_PICKAXE);
            if (i > 0) tool.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
            var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), h.getBlockEntity(pos), null, tool);
            h.assertTrue(drops.stream().filter(s -> s.is(press)).mapToInt(ItemStack::getCount).sum() == 0,
                    "Mysterious cube must not drop time press, including with Fortune");
            for (var original : new net.minecraft.world.item.Item[]{AEItems.CALCULATION_PROCESSOR_PRESS.asItem(),
                    AEItems.ENGINEERING_PROCESSOR_PRESS.asItem(), AEItems.LOGIC_PROCESSOR_PRESS.asItem(), AEItems.SILICON_PRESS.asItem()}) {
                h.assertTrue(drops.stream().filter(s -> s.is(original)).mapToInt(ItemStack::getCount).sum() == 1,
                        "All four original presses must still drop together");
            }
        }
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var silkDrops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), h.getBlockEntity(pos), null, silk);
        h.assertTrue(silkDrops.stream().noneMatch(s -> s.is(press)), "Silk Touch must not duplicate presses");
        h.assertTrue(silkDrops.stream().anyMatch(s -> s.is(state.getBlock().asItem())), "Silk Touch must retain original cube drop");
        h.succeed();
    }
}