package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.block.FieldFoundationRegistration;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;
import org.ae2ts.ae2ts.dimension.TimeCollapseFoundation;
import org.ae2ts.ae2ts.dimension.TimeCollapseState;

@GameTestHolder("ae2ts_time_collapse_tests")
@PrefixGameTestTemplate(false)
public final class TimeCollapseFoundationGameTests {
    @GameTest(template = "empty")
    public static void migrationPreservesVisitorsPlayerEditsAndCompletedStructures(GameTestHelper h) {
        // Exercise independent saved states outside the live realm used by the portal tests.
        var level = h.getLevel();
        var core = TimeCollapseFoundation.CORE;
        var positions = BlockPos.betweenClosedStream(core.offset(-1,-1,-1), core.offset(1,1,1))
                .map(BlockPos::immutable).toList();
        var outside = core.offset(2,0,0);
        var snapshot = new LinkedHashMap<BlockPos, BlockState>();
        for (var pos : positions) snapshot.put(pos, level.getBlockState(pos));
        snapshot.put(outside, level.getBlockState(outside));
        var uuid = UUID.randomUUID();
        var legacyTag = new CompoundTag();
        legacyTag.putBoolean("FoundationCreated", true);
        var visitors = new ListTag();
        visitors.add(StringTag.valueOf(uuid.toString()));
        legacyTag.put("Visitors", visitors);
        try {
            for (var pos : positions) level.removeBlock(pos, false);
            level.setBlockAndUpdate(outside, Blocks.DIAMOND_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(TimeCollapseDimension.FOUNDATION, AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState());
            var legacy = TimeCollapseState.load(legacyTag, level.registryAccess());
            h.assertTrue(legacy.hasVisited(uuid) && legacy.foundationVersion() == 1, "Old NBT without version remains readable");
            TimeCollapseFoundation.prepare(level, legacy);
            h.assertTrue(legacy.hasVisited(uuid) && legacy.foundationVersion() == TimeCollapseFoundation.VERSION,
                    "Migration also applies to an existing visitor and retains history");
            for (var pos : positions) {
                h.assertTrue(level.getBlockState(pos).is((pos.equals(core)
                        ? FieldFoundationRegistration.BLACK_HOLE_NUCLEON : FieldFoundationRegistration.FIELD_SHELL).get()),
                        "Exact migrated block at " + pos);
            }
            h.assertTrue(level.getBlockState(outside).is(Blocks.DIAMOND_BLOCK), "Adjacent construction remains intact");

            level.removeBlock(core, false);
            level.removeBlock(TimeCollapseDimension.FOUNDATION, false);
            var restored = TimeCollapseState.load(legacy.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            TimeCollapseFoundation.prepare(level, restored);
            h.assertTrue(level.isEmptyBlock(core) && level.isEmptyBlock(TimeCollapseDimension.FOUNDATION),
                    "Mined core and shell stay removed after reload");

            // A foreign block anywhere in the shell prevents the entire migration.
            for (var pos : positions) level.removeBlock(pos, false);
            var obstruction = core.offset(1,-1,-1);
            level.setBlockAndUpdate(TimeCollapseDimension.FOUNDATION, AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState());
            level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
            var blockedLegacy = TimeCollapseState.load(legacyTag, level.registryAccess());
            TimeCollapseFoundation.prepare(level, blockedLegacy);
            h.assertTrue(level.getBlockState(TimeCollapseDimension.FOUNDATION).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block())
                    && level.getBlockState(obstruction).is(Blocks.STONE) && level.isEmptyBlock(core),
                    "Obstructed migration neither replaces the mother nor partially builds a shell");
            level.removeBlock(obstruction, false);
            var skipped = TimeCollapseState.load(blockedLegacy.save(new CompoundTag(), level.registryAccess()), level.registryAccess());
            TimeCollapseFoundation.prepare(level, skipped);
            h.assertTrue(level.isEmptyBlock(core), "Skipped migration does not run later after mining or reload");

            // Missing or substituted old mothers are treated as intentional edits.
            for (var edited : new BlockState[]{Blocks.AIR.defaultBlockState(), Blocks.STONE.defaultBlockState()}) {
                level.setBlockAndUpdate(TimeCollapseDimension.FOUNDATION, edited);
                TimeCollapseFoundation.prepare(level, TimeCollapseState.load(legacyTag, level.registryAccess()));
                h.assertTrue(level.getBlockState(TimeCollapseDimension.FOUNDATION).equals(edited) && level.isEmptyBlock(core),
                        "Edited legacy foundation is preserved");
            }
            // The same preflight protects construction before the first recorded visit.
            var fresh = new TimeCollapseState();
            TimeCollapseFoundation.prepare(level, fresh);
            h.assertTrue(level.getBlockState(TimeCollapseDimension.FOUNDATION).is(Blocks.STONE)
                    && level.isEmptyBlock(core) && fresh.foundationVersion() == TimeCollapseFoundation.VERSION,
                    "New-world foundation also preserves preexisting blocks");
        } finally {
            snapshot.forEach((pos, block) -> level.setBlockAndUpdate(pos, block));
        }
        h.succeed();
    }

    private TimeCollapseFoundationGameTests() {}
}
