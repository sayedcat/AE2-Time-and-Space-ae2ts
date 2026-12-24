package org.ae2ts.ae2ts;

import appeng.api.ids.AETags;
import appeng.api.networking.ticking.IGridTickable;
import appeng.core.definitions.AEBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.crystal.TimeCrystalGrowthRegistration;
import org.ae2ts.ae2ts.motherrock.TimeCrystalMotherRockRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeMotherRockGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 2), REFERENCE = new BlockPos(4, 2, 2);

    private static List<Block> mothers() {
        return List.of(TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get(),
                TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get());
    }

    private static List<Block> stages() {
        return List.of(TimeCrystalGrowthRegistration.SPORE.get(), TimeCrystalGrowthRegistration.SPROUT.get(),
                TimeCrystalGrowthRegistration.PLANT.get(), TimeCrystalGrowthRegistration.CLUSTER.get());
    }

    private static void clearNeighbors(GameTestHelper h, BlockPos pos) {
        for (var direction : Direction.values()) h.setBlock(pos.relative(direction), Blocks.AIR);
    }

    private static void tick(GameTestHelper h, BlockPos pos, RandomSource random) {
        h.getBlockState(pos).randomTick(h.getLevel(), h.absolutePos(pos), random);
    }

    private static final class Rolls extends LegacyRandomSource {
        private final int[] bounds, values;
        private int index;

        Rolls(int[] bounds, int... values) {
            super(1L);
            this.bounds = bounds;
            this.values = values;
        }

        @Override public int nextInt(int bound) {
            if (index >= values.length || bound != bounds[index])
                throw new AssertionError("Unexpected growth/decay roll at " + index + ": " + bound);
            return values[index++];
        }

        void exhausted(GameTestHelper h) {
            h.assertTrue(index == values.length, "Every expected growth/decay roll must be consumed");
        }
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fourGrowthStagesOnEveryFacePreserveWaterAndFlawlessMother(GameTestHelper h) {
        var flawless = mothers().get(3);
        for (var direction : Direction.values()) {
            for (boolean water : new boolean[]{false, true}) {
                clearNeighbors(h, POS);
                h.setBlock(POS, flawless);
                if (water) h.setBlock(POS.relative(direction), Blocks.WATER);
                for (var stage : stages()) {
                    var rolls = new Rolls(new int[]{5, 6}, 0, direction.ordinal());
                    tick(h, POS, rolls);
                    rolls.exhausted(h);
                    var grown = h.getBlockState(POS.relative(direction));
                    h.assertTrue(grown.is(stage) && grown.getValue(AmethystClusterBlock.FACING) == direction,
                            "Each successful growth advances exactly one stage on " + direction);
                    h.assertTrue(grown.getValue(AmethystClusterBlock.WATERLOGGED) == water,
                            "Growth preserves water through all four stages");
                    h.assertTrue(h.getBlockState(POS).is(flawless), "Flawless mother never decays during growth");
                }
                var finished = new Rolls(new int[]{5, 6}, 0, direction.ordinal());
                tick(h, POS, finished);
                finished.exhausted(h);
                h.assertTrue(h.getBlockState(POS.relative(direction)).is(stages().get(3)),
                        "A mature cluster must not grow again");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void exactAeGrowthAndDecayRollsAndNoDecayAfterFailedGrowth(GameTestHelper h) {
        var mothers = mothers();
        var degraded = List.of(mothers.get(1), mothers.get(2), AEBlocks.QUARTZ_BLOCK.block());
        for (int i = 0; i < 3; i++) {
            for (int decay = 0; decay < 12; decay++) {
                clearNeighbors(h, POS);
                h.setBlock(POS, mothers.get(i));
                var rolls = new Rolls(new int[]{5, 6, 12}, 0, Direction.UP.ordinal(), decay);
                tick(h, POS, rolls);
                rolls.exhausted(h);
                h.assertTrue(h.getBlockState(POS).is(decay == 0 ? degraded.get(i) : mothers.get(i)),
                        "Exactly one of twelve successful growth rolls decays exactly one stage");
                h.assertTrue(h.getBlockState(POS.above()).is(stages().getFirst()),
                        "The successful growth remains attached after mother degradation");
            }
            for (int growth = 1; growth < 5; growth++) {
                clearNeighbors(h, POS);
                h.setBlock(POS, mothers.get(i));
                var rolls = new Rolls(new int[]{5}, growth);
                tick(h, POS, rolls);
                rolls.exhausted(h);
                h.assertTrue(h.getBlockState(POS).is(mothers.get(i)) && h.getBlockState(POS.above()).isAir(),
                        "Four of five random ticks neither grow nor decay");
            }
            var blocked = List.of(Blocks.STONE.defaultBlockState(),
                    Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1),
                    stages().get(0).defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.EAST),
                    AEBlocks.SMALL_QUARTZ_BUD.block().defaultBlockState());
            for (var target : blocked) {
                clearNeighbors(h, POS);
                h.setBlock(POS, mothers.get(i));
                h.setBlock(POS.above(), target);
                var rolls = new Rolls(new int[]{5, 6}, 0, Direction.UP.ordinal());
                tick(h, POS, rolls);
                rolls.exhausted(h);
                h.assertTrue(h.getBlockState(POS).is(mothers.get(i)) && h.getBlockState(POS.above()).equals(target),
                        "Blocked, flowing-water, differently facing, or foreign crystal targets cannot grow or cause decay");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void seededRandomTicksMatchOriginalAeMotherRocks(GameTestHelper h) {
        var originals = List.of(AEBlocks.FLAWED_BUDDING_QUARTZ.block(), AEBlocks.CHIPPED_BUDDING_QUARTZ.block(),
                AEBlocks.DAMAGED_BUDDING_QUARTZ.block(), AEBlocks.FLAWLESS_BUDDING_QUARTZ.block());
        var originalStages = List.of(AEBlocks.SMALL_QUARTZ_BUD.block(), AEBlocks.MEDIUM_QUARTZ_BUD.block(),
                AEBlocks.LARGE_QUARTZ_BUD.block(), AEBlocks.QUARTZ_CLUSTER.block());
        for (int mother = 0; mother < 4; mother++) {
            for (long seed = 0; seed < 100; seed++) {
                clearNeighbors(h, POS);
                clearNeighbors(h, REFERENCE);
                h.setBlock(POS, mothers().get(mother));
                h.setBlock(REFERENCE, originals.get(mother));
                int stage = (int) (seed % 5) - 1;
                for (var direction : Direction.values()) {
                    if (stage >= 0) {
                        h.setBlock(POS.relative(direction), stages().get(stage).defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, direction));
                        h.setBlock(REFERENCE.relative(direction), originalStages.get(stage).defaultBlockState()
                                .setValue(AmethystClusterBlock.FACING, direction));
                    }
                }
                tick(h, POS, RandomSource.create(seed));
                tick(h, REFERENCE, RandomSource.create(seed));
                boolean changed = !h.getBlockState(POS).is(mothers().get(mother));
                h.assertTrue(changed == !h.getBlockState(REFERENCE).is(originals.get(mother)),
                        "Seeded time mother and AE mother must decay on the same ticks");
                for (var direction : Direction.values()) {
                    var actual = h.getBlockState(POS.relative(direction));
                    var reference = h.getBlockState(REFERENCE.relative(direction));
                    h.assertTrue(actual.isAir() == reference.isAir(), "Seeded growth chooses the same face as AE");
                    if (!actual.isAir()) {
                        h.assertTrue(stages().indexOf(actual.getBlock()) == originalStages.indexOf(reference.getBlock())
                                        && actual.getValue(AmethystClusterBlock.FACING) == reference.getValue(AmethystClusterBlock.FACING),
                                "Seeded growth advances to the same stage and direction as AE");
                    }
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aeGrowthAcceleratorActuallyGrowsTimeCrystals(GameTestHelper h) {
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        var acceleratorPos = new BlockPos(2, 1, 1);
        var motherPos = acceleratorPos.above();
        h.setBlock(acceleratorPos, AEBlocks.GROWTH_ACCELERATOR.block());
        h.setBlock(motherPos, mothers().get(3));
        h.runAtTickTime(40, () -> {
            for (var mother : mothers()) {
                h.assertTrue(mother.defaultBlockState().isRandomlyTicking()
                                && mother.defaultBlockState().is(AETags.GROWTH_ACCELERATABLE),
                        "All time mothers must be natural growth and AE accelerator targets");
                h.assertTrue(mother.defaultBlockState().getPistonPushReaction() == PushReaction.DESTROY,
                        "Mother rocks use AE's piston reaction");
            }
            var accelerator = (appeng.blockentity.misc.GrowthAcceleratorBlockEntity) h.getBlockEntity(acceleratorPos);
            var energy = (appeng.blockentity.networking.CreativeEnergyCellBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            var node = accelerator.getMainNode().getNode();
            if (node.getGrid() != energy.getActionableNode().getGrid())
                appeng.api.networking.GridHelper.createConnection(node, energy.getActionableNode());
            h.assertTrue(accelerator.isPowered(), "AE accelerator must receive real network power");
            var service = node.getService(IGridTickable.class);
            h.assertTrue(service != null, "AE accelerator exposes its actual ticker");
            for (int i = 0; i < 500; i++) service.tickingRequest(node, 1);
            boolean complete = false;
            for (var direction : Direction.values()) complete |= h.getBlockState(motherPos.relative(direction)).is(stages().get(3));
            h.assertTrue(complete, "The original powered AE accelerator must advance a time crystal through all stages");
            h.assertTrue(h.getBlockState(motherPos).is(mothers().get(3)), "Accelerated flawless mother remains flawless");
            h.succeed();
        });
    }

    private TimeMotherRockGameTests() {}
}
