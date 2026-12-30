package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class UnificationStructureGameTests {
    @GameTest(template = "empty", batch = "orrery_frame", timeoutTicks = 400)
    public static void bondBreakerFrameAndRepair(GameTestHelper h) {
        var cells = UnificationStructure.cells();
        var blocks = new HashMap<BlockPos, Block>();
        for (var c : cells) h.assertTrue(blocks.put(c.pos(), c.block()) == null, "Unique cell");
        h.assertTrue(blocks.size() == 13785 && UnificationStructure.materials().size() == 7
                && UnificationStructure.materials().values().stream().mapToInt(Integer::intValue).sum() == 13785
                && blocks.get(BlockPos.ZERO) == UnificationSquareControllerRegistration.BLOCK.get(), "Frame and controller");
        h.assertTrue(UnificationStructure.movingParts().stream().map(g -> g.cells().size()).toList()
                .equals(List.of(1164, 304, 785, 3155)), "Independent display meshes");
        int id = 8;
        var entry = SchedulerCatalog.entries().get(id);
        h.assertTrue(entry.cells().size() == cells.size() && entry.name().equals("化学键撕裂者"), "Only frame in catalog");
        for (var face : Direction.values()) {
            h.assertTrue(SchedulerCatalog.supports(id, face) == face.getAxis().isHorizontal(), "Upright faces");
            if (!face.getAxis().isHorizontal()) continue;
            var bounds = SchedulerPlacement.bounds(id, face);
            h.assertTrue(bounds.minY == -10 && bounds.maxY == 52 && bounds.getXsize() == 69 && bounds.getZsize() == 69,
                    "Correct placement bounds");
            for (var c : entry.cells()) h.assertTrue(blocks.get(SchedulerCatalog.orientCell(id, c.pos(), face))
                    == c.state().getBlock(), "Symmetric layout " + face);
        }

        var level = h.getLevel();
        var player = GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        player.setPos(h.absolutePos(new BlockPos(0, 160, 0)).getCenter());
        player.setYRot(180);
        var tool = new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());
        SchedulerSelection.save(tool, id, Direction.EAST);
        var preview = SchedulerSelection.preview(tool, player, null, null);
        var origin = preview.target().origin();
        h.assertTrue(!UnificationStructure.matches(level, origin.atY(level.getMaxBuildHeight()-1)), "World ceiling");
        for (int x = (origin.getX()-34)>>4; x <= (origin.getX()+34)>>4; x++)
            for (int z = (origin.getZ()-34)>>4; z <= (origin.getZ()+34)>>4; z++) level.getChunk(x,z);
        var cell = cells.stream().filter(c -> c.pos().getY() == 51).findFirst().orElseThrow();
        var top = origin.offset(cell.pos());
        level.setBlock(top, Blocks.STONE.defaultBlockState(), 3);
        SchedulerSelection.buildAt(player, tool, null, null);
        h.assertTrue(level.isEmptyBlock(origin) && level.getBlockState(top).is(Blocks.STONE), "Obstruction protected");
        level.removeBlock(top, false);
        SchedulerSelection.buildAt(player, tool, null, null);
        h.assertTrue(level.getBlockEntity(origin) instanceof UnificationControllerEntity, "Controller placed from corner");
        var controller = (UnificationControllerEntity) level.getBlockEntity(origin);
        h.assertTrue(controller.formed() && level.isEmptyBlock(origin.above(20)) && level.isEmptyBlock(origin.below()),
                "Formed with clear core and cable bore");
        for (var c : cells)
            h.assertTrue(level.getBlockState(origin.offset(c.pos())).is(c.block()), "Placed expected material");
        player.setPos(origin.above().getCenter());
        player.setGameMode(GameType.SURVIVAL);
        var anchor = SchedulerSelection.preview(tool, player, origin, Direction.UP);
        h.assertTrue(anchor.controller() && anchor.target().origin().equals(origin), "Anchor existing controller");
        level.removeBlock(top, false);
        h.assertTrue(!controller.refreshFormed() && !UnificationScheduler.build(player, origin), "No free repair");
        player.getInventory().setItem(1, new ItemStack(cell.block(), 2));
        SchedulerSelection.buildAt(player, tool, origin, Direction.UP);
        h.assertTrue(controller.formed() && player.getInventory().getItem(1).getCount() == 1, "Charged one missing block");
        h.assertTrue(UnificationScheduler.build(player, origin) && player.getInventory().getItem(1).getCount() == 1,
                "No duplicate charge");
        player.discard();
        h.succeed();
    }
}
