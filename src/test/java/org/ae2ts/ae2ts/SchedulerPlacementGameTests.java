package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.SpatialStructure;

@GameTestHolder("ae2ts_molecular")
@PrefixGameTestTemplate(false)
public final class SchedulerPlacementGameTests {
    @GameTest(template="empty", timeoutTicks=150)
    public static void allCornersMatchOrientedBlueprint(GameTestHelper h) {
        var corner = new BlockPos(-246, 73, 47);
        int count = 0;
        for (int id = 0; id < SchedulerCatalog.entries().size(); id++) {
            for (var facing : Direction.values()) {
                if (!SchedulerCatalog.supports(id, facing)) continue;
                var bounds = SchedulerPlacement.bounds(id, facing);
                for (var c : SchedulerCatalog.entries().get(id).cells()) {
                    var center = SchedulerCatalog.orientCell(id, c.pos(), facing).getCenter();
                    h.assertTrue(bounds.contains(center), "All cells inside preview");
                }
                for (var forward : Direction.Plane.HORIZONTAL) {
                    var preview = SchedulerPlacement.fromCorner(id, facing, corner, forward);
                    var box = preview.box();
                    h.assertTrue(box.equals(bounds.move(preview.target().origin())), "Build and preview agree");
                    boolean fixed = id == 1 || id == 7 || id == 8 || id == 9;
                    h.assertTrue(SchedulerCatalog.hasFacing(id) != fixed
                            && preview.target().facing() == (fixed ? Direction.NORTH : facing), "Fixed vs rotating layout " + id);
                    h.assertTrue(box.minY == corner.getY() && box.contains(corner.getCenter()), "Marker in bottom layer");
                    h.assertTrue(!box.contains(corner.relative(forward.getOpposite()).getCenter())
                            && !box.contains(corner.relative(forward.getClockWise()).getCenter()), "Near corner");
                    count++;
                }
            }
        }
        System.out.println("SCHEDULER_FOLLOW cases=" + count + " entries=" + SchedulerCatalog.entries().size());
        h.succeed();
    }

    @GameTest(template="empty", batch="scheduler_spatial_fixed", timeoutTicks=300)
    public static void spatialArrayFixedLayoutAndPortRepair(GameTestHelper h) {
        final int id = 1;
        var level = h.getLevel();
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        var hand = InteractionHand.MAIN_HAND;
        var tool = new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        player.setItemInHand(hand, tool);
        var feet = h.absolutePos(BlockPos.ZERO).atY(level.getMaxBuildHeight() - 100);
        player.setPos(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
        player.setYRot(0);
        player.setShiftKeyDown(true);
        h.assertFalse(SchedulerCatalog.hasFacing(id), "Spatial scheduler has no facing controls");
        SchedulerSelection.select(player, new SchedulerSelection.Select(id, Direction.WEST.ordinal(), false));
        var fixed = SchedulerSelection.preview(tool, player, null, null);
        var origin = fixed.target().origin();
        h.assertTrue(fixed.box().getXsize() == 95 && fixed.box().getYsize() == 95 && fixed.box().getZsize() == 69,
                "Fixed spatial bounds");
        for (var face : Direction.values()) {
            CustomData.update(DataComponents.CUSTOM_DATA, tool, tag -> tag.putInt("SchedulerFacing", face.ordinal()));
            h.assertTrue(fixed.equals(SchedulerSelection.preview(tool, player, null, null))
                    && SchedulerSelection.facing(tool) == Direction.NORTH, "Legacy selection " + face);
            for (var cell : SpatialStructure.cells())
                h.assertTrue(SchedulerCatalog.orientCell(id, cell.offset(), face).equals(cell.offset()), "Fixed shell offsets");
        }
        for (int x = (origin.getX()-47)>>4; x <= (origin.getX()+47)>>4; x++)
            for (int z = (origin.getZ()-34)>>4; z <= (origin.getZ()+34)>>4; z++) level.getChunk(x, z);
        tool.getItem().use(level, player, hand);
        h.assertTrue(level.getBlockState(origin).is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get())
                && level.getBlockState(origin).getValue(AccessPortBlock.FACING) == Direction.NORTH, "Fixed port at preview center");
        var port = (AccessPortBlockEntity)level.getBlockEntity(origin);
        AccessPortBlockEntity.serverTick(level, origin, level.getBlockState(origin), port);
        h.assertTrue(port.spatial().formed() && port.spatial().capacity().patterns() == 68, "Full shell and required frame");
        player.setPos(origin.getCenter());
        var otherFront = level.getBlockState(origin).setValue(AccessPortBlock.FACING, Direction.WEST);
        level.setBlock(origin, otherFront, 3);
        var cell = SpatialStructure.cells().getFirst();
        var hole = origin.offset(cell.offset());
        for (var face : Direction.values()) {
            level.removeBlock(hole, false);
            h.assertTrue(SchedulerCatalog.build(player, id, face, origin)
                    && SpatialStructure.shell(level, origin), "Fixed repair for " + face);
        }
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().add(new ItemStack(cell.block(), 2));
        var direct = SchedulerSelection.preview(tool, player, origin, Direction.SOUTH);
        h.assertTrue(direct.controller() && direct.box().equals(fixed.box()) && direct.target().equals(fixed.target()),
                "Preplaced port anchors the same array");
        level.setBlock(hole, Blocks.STONE.defaultBlockState(), 3);
        SchedulerSelection.buildAt(player, tool, origin, Direction.SOUTH);
        h.assertTrue(level.getBlockState(hole).is(Blocks.STONE) && player.getInventory().countItem(cell.block().asItem()) == 2,
                "Obstruction preserved without payment");
        level.removeBlock(hole, false);
        SchedulerSelection.buildAt(player, tool, origin, Direction.SOUTH);
        SchedulerSelection.buildAt(player, tool, origin, Direction.SOUTH);
        port.spatial().refresh();
        h.assertTrue(port.spatial().formed() && level.getBlockEntity(origin) == port && level.getBlockState(origin).equals(otherFront)
                && player.getInventory().countItem(cell.block().asItem()) == 1, "Repair once, keep port and its front");
        player.discard();
        h.succeed();
    }

    private static void clear(GameTestHelper h, SchedulerPlacement.Preview preview) {
        var box = preview.box();
        for (var pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX - 1, box.maxY - 1, box.maxZ - 1))) {
            h.getLevel().getChunkAt(pos);
            h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    @GameTest(template="empty", batch="scheduler_placement", timeoutTicks=120)
    public static void movingAirPreviewAndBuild(GameTestHelper h) {
        var level = h.getLevel();
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        var feet = h.absolutePos(new BlockPos(10, 90, 10));
        player.setPos(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
        player.setYRot(180);
        var hand = InteractionHand.OFF_HAND;
        var tool = new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        player.setItemInHand(hand, tool);
        var facing = Direction.SOUTH;
        var link = GlobalPos.of(level.dimension(), feet);
        new StructureSchedulerItem.LinkHandler().link(tool, link);
        SchedulerSelection.save(tool, 2, facing);
        CustomData.update(DataComponents.CUSTOM_DATA, tool, tag -> {
            tag.putLong("SchedulerPreviewOrigin", BlockPos.ZERO.asLong());
            tag.putString("SchedulerPreviewDimension", "other:world");
        });
        var first = SchedulerSelection.preview(tool, player, null, null);
        h.assertTrue(first.marker().equals(feet.north(6)), "Legacy pins ignored");
        SchedulerSelection.select(player, new SchedulerSelection.Select(2, Direction.UP.ordinal(), true));
        h.assertTrue(SchedulerSelection.facing(tool) == facing, "Invalid facing rejected");
        SchedulerSelection.select(player, new SchedulerSelection.Select(2, facing.ordinal(), true));
        h.assertTrue(link.equals(StructureSchedulerItem.connection(tool)), "Wireless binding retained");
        h.assertTrue(!tool.get(DataComponents.CUSTOM_DATA).copyTag().contains("SchedulerPreviewOrigin"), "Old pin cleared");
        player.setPos(player.position().add(9, 2, -2));
        var moved = SchedulerSelection.preview(tool.copy(), player, null, null);
        h.assertTrue(moved.target().origin().equals(first.target().origin().offset(9, 2, -2)), "Follows movement");
        player.setYRot(270);
        player.setXRot(-35);
        var turned = SchedulerSelection.preview(tool, player, null, null);
        h.assertTrue(turned.marker().equals(player.blockPosition().east(6)), "Turns in air at feet height");
        var target = turned.target();
        clear(h, turned);
        tool.getItem().use(level, player, hand);
        h.assertTrue(level.isEmptyBlock(target.origin()), "No build without Shift");
        player.setShiftKeyDown(true);
        h.assertTrue(turned.equals(SchedulerSelection.preview(tool, player, null, null)), "Sneaking keeps corner");
        var obstacle = target.origin().relative(facing.getOpposite());
        level.setBlock(obstacle, Blocks.STONE.defaultBlockState(), 3);
        tool.getItem().use(level, player, hand);
        h.assertTrue(level.getBlockState(obstacle).is(Blocks.STONE) && level.isEmptyBlock(target.origin()), "Obstruction retained");
        level.removeBlock(obstacle, false);
        tool.getItem().use(level, player, hand);
        h.assertTrue(PhotoelectricStructure.matches(level, target.origin(), facing), "Air click builds at moved preview");
        player.discard();
        h.succeed();
    }

    @GameTest(template="empty", batch="scheduler_face", timeoutTicks=120)
    public static void blockFaceAndController(GameTestHelper h) {
        var level = h.getLevel();
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        var ground = h.absolutePos(new BlockPos(2, 100, 2));
        player.setPos(ground.getX() + .5, ground.getY() + 1, ground.getZ() - 2.5);
        player.setYRot(0);
        var hand = InteractionHand.MAIN_HAND;
        var tool = new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        player.setItemInHand(hand, tool);
        SchedulerSelection.select(player, new SchedulerSelection.Select(2, Direction.NORTH.ordinal(), false));
        level.getChunkAt(ground);
        level.setBlock(ground, Blocks.STONE.defaultBlockState(), 2);
        for (var face : Direction.values()) {
            var preview = SchedulerSelection.preview(tool, player, ground, face);
            h.assertTrue(preview.marker().equals(ground.relative(face)), "Marker on clicked face " + face);
        }
        player.setShiftKeyDown(true);
        var selected = SchedulerSelection.preview(tool, player, ground, Direction.UP);
        clear(h, selected);
        var hit = new BlockHitResult(ground.getCenter().add(0, .5, 0), Direction.UP, ground, false);
        tool.useOn(new UseOnContext(player, hand, hit));
        var origin = selected.target().origin();
        h.assertTrue(PhotoelectricStructure.matches(level, origin, Direction.NORTH), "Shift use on builds shown box");
        h.assertTrue(level.getBlockState(ground).is(Blocks.STONE), "Support preserved");
        var clicked = SchedulerSelection.preview(tool, player, origin, Direction.UP);
        h.assertTrue(clicked.controller() && clicked.marker().equals(origin) && clicked.target().equals(selected.target()),
                "Controller anchors original location");
        SchedulerSelection.save(tool, 2, Direction.WEST);
        var hole = origin.east();
        level.removeBlock(hole, false);
        var repair = new BlockHitResult(origin.getCenter(), Direction.NORTH, origin, false);
        tool.useOn(new UseOnContext(player, hand, repair));
        h.assertTrue(PhotoelectricStructure.matches(level, origin, Direction.NORTH), "Repair preserves facing");
        player.discard();
        h.succeed();
    }
}
