package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Static appearance only; transport behaviour is intentionally undefined. */
public final class ConveyorBeltBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ConveyorBeltBlock> CODEC = simpleCodec(ConveyorBeltBlock::new);
    private static final double EDGE = 8 - 5.8 * 16 / 14;
    private static final double INNER = 8 - 4.7 * 16 / 14;
    private static final VoxelShape NORTH_SOUTH = Shapes.or(
            Block.box(EDGE, 0, 0, 16 - EDGE, 1.8 * 16 / 14, 16),
            Block.box(EDGE, 0, 0, INNER, 2.5 * 16 / 14, 16),
            Block.box(16 - INNER, 0, 0, 16 - EDGE, 2.5 * 16 / 14, 16));
    private static final VoxelShape EAST_WEST = Shapes.or(
            Block.box(0, 0, EDGE, 16, 1.8 * 16 / 14, 16 - EDGE),
            Block.box(0, 0, EDGE, 16, 2.5 * 16 / 14, INNER),
            Block.box(0, 0, 16 - INNER, 16, 2.5 * 16 / 14, 16 - EDGE));

    public ConveyorBeltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NORTH_SOUTH : EAST_WEST;
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
}
