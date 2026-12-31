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
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlock;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class UnificationStructureGameTests {
    @GameTest(template = "empty", batch = "orrery_frame", timeoutTicks = 400)
    public static void bondBreakerFrameAndRepair(GameTestHelper h) {
        var cells = UnificationStructure.cells();
        var blocks = new HashMap<BlockPos, Block>();
        for (var c : cells) h.assertTrue(blocks.put(c.pos(), c.block()) == null, "Unique cell");
        var nucleon = FieldFoundationRegistration.BLACK_HOLE_NUCLEON.get();
        var entropy = AntiEntropyCoreRegistration.BLOCK.get();
        h.assertTrue(blocks.size() == 14936 && UnificationStructure.frame().size() == 13812
                && UnificationStructure.materials().size() == 10
                && UnificationStructure.materials().values().stream().mapToInt(Integer::intValue).sum() == 14936
                && UnificationStructure.materials().get(nucleon) == 1 && UnificationStructure.materials().get(entropy) == 26
                && blocks.get(BlockPos.ZERO) == UnificationSquareControllerRegistration.BLOCK.get(), "Frame and controller");
        var rings = UnificationStructure.rings();
        h.assertTrue(rings.stream().map(r -> r.cells().size()).toList().equals(List.of(524, 146, 368, 86)),
                "Four full-block orbits");
        for (var ring : rings) {
            var remaining = new HashSet<BlockPos>();
            for (var c : ring.cells()) {
                var p = c.pos();
                h.assertTrue(blocks.get(p) == c.block() && remaining.add(p)
                        && Math.abs(p.getX()) <= 34 && Math.abs(p.getZ()) <= 34 && p.getY() >= -10 && p.getY() <= 51,
                        "Unique orbit cell inside the frame " + p);
            }
            var queue = new ArrayDeque<BlockPos>();
            queue.add(ring.cells().getFirst().pos());
            while (!queue.isEmpty()) {
                var p = queue.removeFirst();
                if (remaining.remove(p)) for (var side : Direction.values()) queue.addLast(p.relative(side));
            }
            h.assertTrue(remaining.isEmpty(), "Connected orbit " + ring.index());
        }
        var center = new BlockPos(0, 20, 0);
        for (var p : BlockPos.betweenClosed(center.offset(-1,-1,-1), center.offset(1,1,1)))
            h.assertTrue(blocks.get(p) == (p.equals(center) ? nucleon : entropy), "Physical core material at " + p);
        h.assertTrue(UnificationStructure.movingParts().stream().map(g -> g.cells().size()).toList()
                .equals(List.of(1164, 304, 785, 2236)), "Independent rings and hollow star shell");
        for (var c : UnificationStructure.movingParts().getLast().cells()) {
            // The nearest point of every rotating half-block must clear the physical cube's
            // circumsphere. In quarter-block units the squared radius is 3 * 6^2.
            var p = c.pos();
            int x = Math.max(0, 2 * Math.abs(p.getX()) - 1);
            int y = Math.max(0, 2 * Math.abs(p.getY()) - 1);
            int z = Math.max(0, 2 * Math.abs(p.getZ()) - 1);
            h.assertTrue(x*x + y*y + z*z > 108, "No rotating cell overlaps the physical core");
        }
        int id = 8;
        var entry = SchedulerCatalog.entries().get(id);
        h.assertTrue(entry.cells().size() == cells.size() && entry.name().equals("化学键撕裂者"), "Physical structure in catalog");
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
        var star = origin.above(20);
        h.assertTrue(controller.formed() && level.getBlockState(star).is(nucleon) && level.isEmptyBlock(origin.below()),
                "Formed with physical core and clear cable bore");
        for (var c : cells)
            h.assertTrue(level.getBlockState(origin.offset(c.pos())).is(c.block()), "Placed expected material");
        player.setPos(origin.above().getCenter());
        player.setGameMode(GameType.SURVIVAL);
        var anchor = SchedulerSelection.preview(tool, player, origin, Direction.UP);
        h.assertTrue(anchor.controller() && anchor.target().origin().equals(origin), "Anchor existing controller");
        for (var ring : rings) {
            var part = ring.cells().getFirst();
            var pos = origin.offset(part.pos());
            level.removeBlock(pos, false);
            h.assertTrue(!controller.formed() && UnificationStructure.progress(level, origin).matched() == 14935,
                    "Ring removal immediately invalidates assembly " + ring.index());
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
            h.assertTrue(!UnificationScheduler.build(player, origin) && level.getBlockState(pos).is(Blocks.STONE),
                    "Ring obstruction protected " + ring.index());
            level.setBlock(pos, part.block().defaultBlockState(), 3);
            h.assertTrue(controller.formed(), "Repaired ring " + ring.index());
        }
        var upgrade = new LinkedHashMap<Block, Integer>();
        for (var ring : rings) for (var part : ring.cells()) {
            level.removeBlock(origin.offset(part.pos()), false);
            upgrade.merge(part.block(), 1, Integer::sum);
        }
        h.assertTrue(!controller.formed() && UnificationStructure.progress(level, origin).matched() == 13812,
                "Legacy frame retained");
        player.getInventory().clearContent();
        var last = rings.getLast().cells().getLast().block();
        for (var cost : upgrade.entrySet()) {
            int count = cost.getValue() - (cost.getKey() == last ? 1 : 0);
            while (count > 0) {
                var stack = new ItemStack(cost.getKey());
                int n = Math.min(stack.getMaxStackSize(), count);
                stack.setCount(n);
                player.getInventory().add(stack);
                h.assertTrue(stack.isEmpty(), "Upgrade stock fits");
                count -= n;
            }
        }
        h.assertTrue(!UnificationScheduler.build(player, origin) && UnificationStructure.progress(level, origin).matched() == 13812,
                "No partial upgrade when one block short");
        for (var cost : upgrade.entrySet())
            h.assertTrue(player.getInventory().countItem(cost.getKey().asItem()) == cost.getValue() - (cost.getKey() == last ? 1 : 0),
                    "No upgrade materials lost");
        player.getInventory().add(new ItemStack(last));
        SchedulerSelection.buildAt(player, tool, origin, Direction.UP);
        h.assertTrue(controller.formed() && player.getInventory().isEmpty() && UnificationScheduler.build(player, origin),
                "Upgrade consumes exactly 1,124 blocks once");
        level.removeBlock(top, false);
        h.assertTrue(!controller.refreshFormed() && !UnificationScheduler.build(player, origin), "No free repair");
        player.getInventory().setItem(1, new ItemStack(cell.block(), 2));
        SchedulerSelection.buildAt(player, tool, origin, Direction.UP);
        h.assertTrue(controller.formed() && player.getInventory().getItem(1).getCount() == 1, "Charged one missing block");
        h.assertTrue(UnificationScheduler.build(player, origin) && player.getInventory().getItem(1).getCount() == 1,
                "No duplicate charge");

        var options = List.of(
                Ae2ts.TIME_INPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING, Direction.DOWN),
                Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING, Direction.UP),
                ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState().setValue(ConjugatePatternProviderBlock.SHELL, 1),
                ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState().setValue(ConjugatePatternProviderBlock.SHELL, 2));
        var sides = List.of(origin.north(), origin.east(), origin.south(), origin.west());
        for (var side : sides) {
            for (var option : options) {
                level.setBlock(side, option, 3);
                h.assertTrue(controller.refreshFormed(), "Each option accepted at " + side + " " + option);
            }
            level.setBlock(side, ConstraintCubeRegistration.TIME.get().defaultBlockState(), 3);
        }
        for (int i = 0; i < 4; i++) level.setBlock(sides.get(i), options.get(i), 3);
        var normal = level.getBlockEntity(origin.south());
        var extended = level.getBlockEntity(origin.west());
        h.assertTrue(normal != null && extended != null && controller.refreshFormed(), "Four mixed sockets");
        var diagonal = origin.north().east();
        level.setBlock(diagonal, options.getFirst(), 3);
        h.assertTrue(!controller.refreshFormed() && !UnificationScheduler.build(player, origin)
                && level.getBlockState(diagonal).equals(options.getFirst()), "No diagonal replacement or overwrite");
        level.setBlock(diagonal, ConstraintCubeRegistration.TIME.get().defaultBlockState(), 3);
        level.setBlock(origin.north(), Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(!controller.refreshFormed() && !UnificationScheduler.build(player, origin)
                && level.getBlockState(origin.north()).is(Blocks.STONE), "Reject unrelated socket blocks");
        level.setBlock(origin.north(), options.getFirst(), 3);
        level.setBlock(star, entropy.defaultBlockState(), 3);
        h.assertTrue(!controller.refreshFormed(), "A 27th entropy core cannot replace the center");
        level.setBlock(star, nucleon.defaultBlockState(), 3);
        level.removeBlock(star.above().east().south(), false);
        h.assertTrue(!controller.refreshFormed(), "All 26 surrounding blocks are required");
        for (var p : BlockPos.betweenClosed(star.offset(-1,-1,-1), star.offset(1,1,1))) level.removeBlock(p, false);
        player.getInventory().clearContent();
        player.getInventory().setItem(1, new ItemStack(nucleon, 1));
        player.getInventory().setItem(2, new ItemStack(entropy, 25));
        h.assertTrue(!UnificationScheduler.build(player, origin) && level.isEmptyBlock(star)
                && player.getInventory().countItem(nucleon.asItem()) == 1 && player.getInventory().countItem(entropy.asItem()) == 25,
                "Insufficient materials leave an old frame and inventory intact");
        player.getInventory().setItem(2, new ItemStack(entropy, 26));
        h.assertTrue(UnificationScheduler.build(player, origin) && controller.formed()
                && player.getInventory().isEmpty(), "Upgrade consumes only one nucleon and 26 entropy cores");
        for (int i = 0; i < 4; i++) h.assertTrue(level.getBlockState(sides.get(i)).equals(options.get(i)),
                "Preserve facing and provider shell " + i);
        h.assertTrue(level.getBlockEntity(origin.south()) == normal && level.getBlockEntity(origin.west()) == extended
                && UnificationScheduler.build(player, origin), "Preserve live providers and charge nothing on repeat");
        level.removeBlock(origin.east(), false);
        player.getInventory().setItem(2, ConstraintCubeRegistration.TIME_ITEM.toStack());
        h.assertTrue(!controller.refreshFormed() && UnificationScheduler.build(player, origin)
                && level.getBlockState(origin.east()).is(ConstraintCubeRegistration.TIME.get())
                && player.getInventory().isEmpty(), "Empty socket defaults to a time constraint cube");
        player.discard();
        h.succeed();
    }
}
