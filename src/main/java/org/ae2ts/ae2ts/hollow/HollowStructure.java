package org.ae2ts.ae2ts.hollow;

import appeng.blockentity.crafting.PatternProviderBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import org.ae2ts.ae2ts.provider.StructureProviders;
import org.joml.Vector3f;

public final class HollowStructure {
    public record Cell(int x, int y, int depth, Block block) {
        public BlockPos at(BlockPos origin, Direction facing) {
            var side = facing.getCounterClockWise();
            return origin.offset(x * side.getStepX() - depth * facing.getStepX(), y,
                    x * side.getStepZ() - depth * facing.getStepZ());
        }
    }

    public record Link(Vector3f start, Vector3f end, List<Cell> cells) {}

    // New builds and pattern transfers use the open cube. A live machine selects its own layout.
    public static List<Cell> cells() { return HollowBlueprint.open().cells(); }
    public static Map<Block, Integer> materials() { return HollowBlueprint.open().materials(); }

    /**
     * Pre-layout saves have no version tag. Probe the two shoulders and the row behind the
     * controller, never the outer chunks. An ambiguous or partially unloaded base keeps its hint.
     * These markers only choose a candidate; the full structure still has to pass all checks.
     */
    static boolean legacyBase(Level level, BlockPos origin, Direction facing, boolean hint) {
        var side = facing.getCounterClockWise();
        int old = 0, next = 0;
        for (int i = -2; i <= 2; i++) {
            boolean shoulder = Math.abs(i) == 2;
            var p = origin.relative(side, i);
            if (!shoulder) p = p.relative(facing.getOpposite());
            if (!level.hasChunkAt(p)) continue;
            var state = level.getBlockState(p);
            if (state.is(ConstraintCubeRegistration.SPACETIME.get())) next++;
            if (state.is(shoulder ? ConstraintCubeRegistration.SPACE.get() : ConstraintCubeRegistration.TIME.get())) old++;
        }
        if (next >= 2 && next > old) return false;
        if (old >= 2 && old > next) return true;
        return hint;
    }

    public static boolean inlet(Cell cell) {
        return Math.abs(cell.x) == 1 && cell.y == 0 && cell.depth == 0;
    }

    public static List<Cell> buildCells(HollowBlueprint plan, Level level, BlockPos origin, Direction facing) {
        var left = provider(level, origin, facing, -1);
        var right = provider(level, origin, facing, 1);
        // If the default socket has already been filled, use the empty socket opposite it.
        int defaultSide = level.getBlockState(origin.relative(facing.getCounterClockWise()))
                .is(ConstraintCubeRegistration.SPACE.get()) ? -1 : 1;
        var result = new ArrayList<Cell>(plan.cells().size());
        for (var cell : plan.cells()) {
            if (!inlet(cell)) {
                result.add(cell);
                continue;
            }
            var existing = cell.x < 0 ? left : right;
            Block material;
            if (existing != null) material = existing.getBlockState().getBlock();
            else if (cell.x == defaultSide && left == null && right == null) material = ConjugatePatternProviderRegistration.BLOCK.get();
            else material = ConstraintCubeRegistration.SPACE.get();
            result.add(new Cell(cell.x, cell.y, cell.depth, material));
        }
        return result;
    }

    static boolean matchesLoaded(HollowBlueprint plan, Level level, BlockPos origin, Direction facing) {
        if (provider(level, origin, facing, -1) == null && provider(level, origin, facing, 1) == null) return false;
        for (var cell : plan.cells()) {
            if (!matchesCell(level, origin, facing, cell)) return false;
        }
        return plan.obstruction(level, origin, facing) == null;
    }

    public static boolean matchesCell(Level level, BlockPos origin, Direction facing, Cell cell) {
        var state = level.getBlockState(cell.at(origin, facing));
        if (inlet(cell)) return state.is(ConstraintCubeRegistration.SPACE.get()) || StructureProviders.isProvider(state);
        return state.is(cell.block);
    }

    public static PatternProviderBlockEntity provider(Level level, BlockPos origin, Direction facing, int side) {
        var pos = origin.relative(facing.getCounterClockWise(), side);
        return StructureProviders.loadedEntity(level, pos) instanceof PatternProviderBlockEntity be
                && StructureProviders.isProvider(be.getBlockState()) && !be.isRemoved() ? be : null;
    }

    public static HollowBlockEntity owner(PatternProviderBlockEntity provider) {
        var level = provider.getLevel();
        if (level == null || level.isClientSide || provider.isRemoved()
                || !StructureProviders.isProvider(provider.getBlockState())) return null;
        for (var facing : Direction.Plane.HORIZONTAL) {
            for (int side : new int[]{-1, 1}) {
                var pos = provider.getBlockPos().relative(facing.getCounterClockWise(), -side);
                if (StructureProviders.loadedEntity(level, pos) instanceof HollowBlockEntity be
                        && be.facing() == facing && be.formed()) return be;
            }
        }
        return null;
    }

    private HollowStructure() {}
}
