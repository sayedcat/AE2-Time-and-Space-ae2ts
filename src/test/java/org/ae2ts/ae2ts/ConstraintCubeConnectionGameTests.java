package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.ConstraintCubeConnections;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;

@GameTestHolder("ae2ts_time_collapse_tests")
@PrefixGameTestTemplate(false)
public final class ConstraintCubeConnectionGameTests {
    @GameTest(template = "empty")
    public static void bordersJoinOnAllSixFacesAndRestoreAfterRemoval(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(0, 8, 0));
        for (var block : new Block[]{ConstraintCubeRegistration.TIME.get(), ConstraintCubeRegistration.SPACE.get()}) {
            BlockState state = block.defaultBlockState();
            for (Direction face : Direction.values()) {
                var right = ConstraintCubeConnections.right(face);
                var down = ConstraintCubeConnections.down(face);
                level.setBlockAndUpdate(pos, state);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 0, "Isolated border on " + face);
                level.setBlockAndUpdate(pos.relative(right), state);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 2, "Right edge joins on " + face);
                level.setBlockAndUpdate(pos.relative(down), state);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 10, "L-shaped inner corner remains on " + face);
                level.setBlockAndUpdate(pos.relative(right).relative(down), state);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 138, "Filled corner joins on " + face);
                level.setBlockAndUpdate(pos.relative(right).relative(face), state);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 8, "Higher step preserves exposed rim on " + face);
                level.removeBlock(pos.relative(right).relative(face), false);
                level.removeBlock(pos.relative(right).relative(down), false);
                level.removeBlock(pos.relative(right), false);
                level.removeBlock(pos.relative(down), false);
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 0, "Borders restore after removal on " + face);
                var other = block == ConstraintCubeRegistration.TIME.get() ? ConstraintCubeRegistration.SPACE.get() : ConstraintCubeRegistration.TIME.get();
                level.setBlockAndUpdate(pos.relative(right), other.defaultBlockState());
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 0, "Different types retain their boundary");
                level.removeBlock(pos.relative(right), false);
                for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
                    level.setBlockAndUpdate(pos.relative(right, u).relative(down, v), state);
                }
                h.assertTrue(ConstraintCubeConnections.mask(level, pos, state, face) == 255, "Interior of solid plane has no border on " + face);
                for (int u = -1; u <= 1; u++) for (int v = -1; v <= 1; v++) {
                    level.removeBlock(pos.relative(right, u).relative(down, v), false);
                }
            }
        }
        // Block state format, item placement and loot are unchanged by client connectivity.
        for (var block : new Block[]{ConstraintCubeRegistration.TIME.get(), ConstraintCubeRegistration.SPACE.get(), ConstraintCubeRegistration.SPACETIME.get()}) {
            var state = block.defaultBlockState();
            h.assertTrue(Block.byItem(block.asItem()) == block, "Registered block item remains placeable");
            h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state)
                    && new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state), "Iron harvest rule preserved");
            var drops = Block.getDrops(state, level, pos, null, null, new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), "Self drop preserved");
        }
        h.succeed();
    }

    private ConstraintCubeConnectionGameTests() {}
}
