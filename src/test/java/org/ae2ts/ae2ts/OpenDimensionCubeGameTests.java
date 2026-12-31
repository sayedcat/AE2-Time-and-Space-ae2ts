package org.ae2ts.ae2ts;

import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.hollow.DimensionCubeMotion;
import org.ae2ts.ae2ts.hollow.HollowBlock;
import org.ae2ts.ae2ts.hollow.HollowBlockEntity;
import org.ae2ts.ae2ts.hollow.HollowBlueprint;
import org.ae2ts.ae2ts.hollow.HollowScheduler;
import org.ae2ts.ae2ts.hollow.HollowStructure;
import org.ae2ts.ae2ts.machine.MegastructureStatusNetwork;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import org.joml.Matrix4f;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OpenDimensionCubeGameTests {
    @GameTest(template = "empty", batch = "dimensionGeometry")
    public static void openCubeHasSixRotorsPerFaceAndSeamlessMotion(GameTestHelper h) {
        var plan = HollowBlueprint.open();
        h.assertTrue(plan.cells().size() == 36784 && plan.materials().size() == 9, "Exact B parts list");
        h.assertTrue(plan.materials().get(ConstraintCubeRegistration.SPACETIME.get()) == 14593
                && plan.materials().get(ConstraintCubeRegistration.SPACE.get()) == 6955
                && plan.materials().get(ConstraintCubeRegistration.TIME.get()) == 5616, "Constraint counts");
        h.assertTrue(plan.pieces().size() == 39 && plan.pieces().getFirst().size() == 357, "Core and both lower frames");
        int[] counts = {768, 648, 528, 184, 208, 56};
        var moving = new HashSet<HollowStructure.Cell>();
        for (int i = 0; i < plan.pieces().size(); i++) {
            var piece = plan.pieces().get(i);
            if (i > 0 && i <= 36) h.assertTrue(piece.size() == counts[(i - 1) / 6], "Full frame " + i);
            for (var cell : piece) h.assertTrue(moving.add(cell), "Each moving block belongs to one piece");
        }
        h.assertTrue(moving.size() == 15425, "No stationary outer frame");
        var motion = new DimensionCubeMotion();
        motion.update(0);
        var start = new Matrix4f[39];
        for (int i = 0; i < start.length; i++) start[i] = new Matrix4f(motion.pose(i));
        motion.update(4.5);
        h.assertTrue(motion.pose(0).m31() > 13 && motion.pose(38).m31() < -3.79, "Original lift and drop");
        h.assertTrue(Math.abs(motion.pose(0).m01()) > 0.5, "Body tilts out of the horizontal plane");
        h.assertFalse(motion.pose(1).equals(motion.pose(7), 1e-4f), "Adjacent layers move independently");
        motion.update(DimensionCubeMotion.PERIOD_TICKS / 20.0);
        for (int i = 0; i < start.length; i++) {
            h.assertTrue(start[i].equals(motion.pose(i), 1e-6f), "Loop seam for piece " + i);
        }
        h.succeed();
    }

    @GameTest(template = "hollow_empty", batch = "dimensionOpen", timeoutTicks = 500)
    public static void openCubeFormsRepairsAndRestoresInEveryDirection(GameTestHelper h) {
        var level = h.getLevel();
        var plan = HollowBlueprint.open();
        var centre = h.absolutePos(new BlockPos(56, 3, 56));
        var player = GameTestPlayers.create(h);
        try {
            player.getAbilities().instabuild = true;
            for (var facing : Direction.Plane.HORIZONTAL) {
                var origin = centre.relative(facing, plan.centerDepth());
                var socket = origin.relative(facing.getCounterClockWise());
                var cable = socket.relative(facing, 2);
                player.setPos(origin.getCenter());
                level.setBlock(origin, GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState()
                        .setValue(HollowBlock.FACING, facing), 3);
                boolean prefilled = facing == Direction.EAST;
                level.setBlock(socket, prefilled ? ConstraintCubeRegistration.SPACE.get().defaultBlockState()
                        : ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(), 3);
                level.setBlock(cable, Blocks.GLASS.defaultBlockState(), 3);
                // The controller sits twelve blocks inside the outer limit of the supports.
                var front = origin.relative(facing);
                level.setBlock(front, Blocks.STONE.defaultBlockState(), 3);
                var be = (HollowBlockEntity) level.getBlockEntity(origin);
                h.assertTrue(plan.loaded(level, origin, facing), "Loaded extent " + facing);
                h.assertTrue(HollowScheduler.build(player, be) && be.formed() && !be.legacy(), "New build " + facing);
                var provider = be.provider(prefilled ? -1 : 1);
                h.assertTrue(level.getBlockState(cable).is(Blocks.GLASS) && provider != null
                        && HollowStructure.owner(provider) == be, "Socket service lane and provider " + facing);
                h.assertTrue(level.getBlockState(socket).is(prefilled ? ConstraintCubeRegistration.SPACE.get()
                        : ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()), "Preserve prefilled socket " + facing);
                h.assertTrue(level.getBlockState(front).is(Blocks.STONE), "Keep pre-existing block in front " + facing);
                long start = be.visualStart();
                var exterior = List.of(front.above(), cable.above(), socket.relative(facing).above(),
                        new HollowStructure.Cell(8, 2, 2, Blocks.AIR).at(origin, facing),
                        new HollowStructure.Cell(-8, 0, 8, Blocks.AIR).at(origin, facing),
                        centre.above(67).relative(facing, 39).relative(facing.getClockWise(), 39));
                for (var pos : exterior) {
                    h.assertTrue(level.isEmptyBlock(pos), "Empty exterior position " + pos);
                    level.setBlock(pos, Blocks.GLASS.defaultBlockState(), 3);
                    h.assertTrue(be.formed() && be.visualStart()==start, "Exterior placement keeps animation " + facing);
                }
                for (var side : Direction.Plane.HORIZONTAL) {
                    var lower = centre.above(18).relative(side, 27);
                    var upper = centre.above(44).relative(side, 24);
                    level.setBlock(lower, Blocks.STONE.defaultBlockState(), 3);
                    level.setBlock(upper, Blocks.STONE.defaultBlockState(), 3);
                    be.invalidate();
                    h.assertTrue(be.formed() && be.visualStart()==start && HollowStructure.owner(provider)==be,
                            "Peripheral blocks survive full revalidation " + facing + " / " + side);
                }
                var status = MegastructureStatusNetwork.snapshot(be, 0);
                h.assertTrue(status.loaded() && status.formed() && status.matched() == 36784 && status.required() == 36784,
                        "Status uses the physical open layout");
                var copy = new HollowBlockEntity(origin, be.getBlockState());
                copy.setLevel(level);
                copy.loadWithComponents(be.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
                h.assertTrue(copy.formed() && !copy.legacy() && copy.visualStart() == be.visualStart(), "Reload keeps phase");
                var preview = new HollowBlockEntity(origin, be.getBlockState());
                preview.onDataPacket(null, be.getUpdatePacket(), level.registryAccess());
                h.assertTrue(!preview.legacy() && preview.visualStart() == be.visualStart(), "Client receives B");
                var corner = plan.cells().stream().filter(c -> c.depth() == -12).findFirst().orElseThrow().at(origin, facing);
                level.removeBlock(corner, false);
                h.assertFalse(be.formed(), "Front support invalidates immediately");
                var entries = SchedulerCatalog.entries();
                int id = entries.indexOf(entries.stream().filter(e -> e.cells().stream()
                        .anyMatch(c -> c.state().is(GeometricDeconstructionCubeRegistration.BLOCK.get()))).findFirst().orElseThrow());
                h.assertTrue(SchedulerCatalog.build(player, id, facing, origin) && be.formed(), "Repair support via scheduler");
                h.assertTrue(level.getBlockState(front).is(Blocks.STONE)
                        && exterior.stream().allMatch(p -> level.getBlockState(p).is(Blocks.GLASS)), "Repair preserves additions");
                var upperGap = centre.above(44).relative(facing, 9);
                h.assertTrue(level.isEmptyBlock(upperGap), "Empty rotor cavity");
                level.setBlock(upperGap, Blocks.STONE.defaultBlockState(), 3);
                h.assertFalse(be.formed() || SchedulerCatalog.build(player, id, facing, origin), "Upper cavity blocks scheduler");
                level.removeBlock(upperGap, false);
                h.assertTrue(be.formed(), "Clearing rotor cavity reforms");
                var air = centre.above(18);
                level.setBlock(air, Blocks.STONE.defaultBlockState(), 3);
                h.assertFalse(be.formed() || HollowScheduler.build(player, be), "Interior air is still mandatory");
                level.removeBlock(air, false);
                h.assertTrue(be.formed(), "Clearing obstruction restores structure");
                var top = plan.pieces().get(3).getFirst().at(origin, facing);
                level.removeBlock(top, false);
                h.assertFalse(be.formed() || be.getUpdateTag(level.registryAccess()).getBoolean("Formed"), "Broken rotor stops");
                h.assertTrue(HollowScheduler.build(player, be) && be.formed(), "Repair rotor");
                for (var pos : exterior) level.removeBlock(pos, false);
                for (var side : Direction.Plane.HORIZONTAL) {
                    level.removeBlock(centre.above(18).relative(side, 27), false);
                    level.removeBlock(centre.above(44).relative(side, 24), false);
                }
                level.removeBlock(front, false);
                h.assertTrue(be.formed(), "Removing exterior wiring preserves the cube");
                copy.setRemoved();
                for (var cell : plan.cells()) level.setBlock(cell.at(origin, facing), Blocks.AIR.defaultBlockState(), 2);
                level.removeBlock(cable, false);
            }
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(template = "empty", batch = "dimensionBounds")
    public static void openCubeRejectsOutOfWorldAndUnloadedVolumes(GameTestHelper h) {
        var level = h.getLevel();
        var plan = HollowBlueprint.open();
        var origin = h.absolutePos(new BlockPos(1, 1, 1));
        var above = origin.atY(level.getMaxBuildHeight() - plan.height() + 1);
        h.assertFalse(plan.loaded(level, above, Direction.NORTH), "Top layer must fit below the build limit");
        var far = origin.offset(4096, 0, 4096);
        h.assertFalse(level.hasChunkAt(far), "Remote fixture is unloaded");
        h.assertFalse(plan.loaded(level, far, Direction.EAST), "Incomplete chunk area rejected");
        h.assertFalse(level.hasChunkAt(plan.minCorner(far, Direction.EAST)), "Checking a volume does not load chunks");
        h.succeed();
    }

    @GameTest(template = "hollow_empty", batch = "dimensionLegacy", timeoutTicks = 200)
    public static void existingUntaggedCubeStaysOnItsOwnBlueprint(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(56, 3, 56));
        var old = HollowBlueprint.legacy();
        for (var cell : old.cells()) level.setBlock(cell.at(origin, Direction.NORTH), cell.block().defaultBlockState(), 2);
        var be = (HollowBlockEntity) level.getBlockEntity(origin);
        var tag = be.saveWithFullMetadata(level.registryAccess());
        tag.remove("LegacyCube");
        tag.putLong("VisualStart", 7);
        be.loadWithComponents(tag, level.registryAccess());
        h.assertTrue(be.formed() && be.legacy() && be.visualStart() == 7, "Recognize old save without restarting its motion");
        var view = MegastructureStatusNetwork.snapshot(be, 0);
        h.assertTrue(view.matched() == 4080 && view.required() == 4080, "Legacy progress uses its own denominator");
        h.assertTrue(be.getUpdateTag(level.registryAccess()).getBoolean("LegacyCube"), "Client retains legacy rendering");
        level.removeBlock(origin.offset(0, 24, 24), false);
        h.assertFalse(be.formed(), "Legacy crystal remains mandatory");
        h.succeed();
    }
}
