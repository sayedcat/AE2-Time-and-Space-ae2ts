package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

public final class ConstraintCubeConnections {
    public static Direction right(Direction face) {
        return switch (face) {
            case DOWN, UP, SOUTH -> Direction.EAST;
            case NORTH -> Direction.WEST;
            case WEST -> Direction.SOUTH;
            case EAST -> Direction.NORTH;
        };
    }

    public static Direction down(Direction face) {
        return switch (face) {
            case UP -> Direction.SOUTH;
            case DOWN -> Direction.NORTH;
            default -> Direction.DOWN;
        };
    }

    public static int mask(BlockGetter level, BlockPos pos, BlockState state, Direction face) {
        Direction right = right(face);
        Direction down = down(face);
        Direction[] edges = {right.getOpposite(), right, down.getOpposite(), down};
        int mask = 0;
        for (int i = 0; i < edges.length; i++) {
            if (joins(level, pos.relative(edges[i]), state, face)) mask |= 1 << i;
        }
        int[][] corners = {{0, 2}, {1, 2}, {0, 3}, {1, 3}};
        for (int i = 0; i < corners.length; i++) {
            int a = corners[i][0], b = corners[i][1];
            if ((mask & (1 << a)) != 0 && (mask & (1 << b)) != 0
                    && joins(level, pos.relative(edges[a]).relative(edges[b]), state, face)) {
                mask |= 1 << (4 + i);
            }
        }
        return mask;
    }

    private static boolean joins(BlockGetter level, BlockPos neighbor, BlockState state, Direction face) {
        // A higher step has no coplanar exposed face, so it must not erase this face's rim.
        return material(level.getBlockState(neighbor))==material(state)
                && material(level.getBlockState(neighbor.relative(face)))!=material(state);
    }
    private static net.minecraft.world.level.block.Block material(BlockState state){
        var shell=org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlock.shell(state);
        return shell==null?state.getBlock():shell;
    }

    private ConstraintCubeConnections() {}
}
