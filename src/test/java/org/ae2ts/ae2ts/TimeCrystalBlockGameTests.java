package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeCrystalBlockGameTests {
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void ironPickaxeAndDrops(GameTestHelper h) {
        var block = Ae2ts.TIME_CRYSTAL_BLOCK.get();
        var state = block.defaultBlockState();
        var pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, state);
        h.assertTrue(Block.byItem(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get()) == block, "Block item must place the registered time crystal block");
        h.assertTrue(state.requiresCorrectToolForDrops(), "Time crystal block must require a correct tool");
        h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.is(BlockTags.NEEDS_IRON_TOOL), "Mining tags must require an iron pickaxe");
        for (var tool : new net.minecraft.world.item.Item[]{Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.GOLDEN_PICKAXE, Items.IRON_AXE}) {
            h.assertFalse(new ItemStack(tool).isCorrectToolForDrops(state), "Wrong tool must not harvest block: " + tool);
        }
        for (var tool : new net.minecraft.world.item.Item[]{Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE}) {
            h.assertTrue(new ItemStack(tool).isCorrectToolForDrops(state), "Iron and higher pickaxes must harvest block: " + tool);
        }
        var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), null, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.getFirst().is(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get()) && drops.getFirst().getCount() == 1,
                "Mining with iron pickaxe must drop exactly one time crystal block");
        h.assertFalse(state.canOcclude(), "Animated translucent block must not occlude adjacent faces");
        h.succeed();
    }
}