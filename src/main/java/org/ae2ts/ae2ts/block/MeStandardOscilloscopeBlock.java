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

/** Terminal-shaped appearance only. Measurement and network behaviour are undefined. */
public final class MeStandardOscilloscopeBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MeStandardOscilloscopeBlock> CODEC = simpleCodec(MeStandardOscilloscopeBlock::new);
    private static final VoxelShape NORTH = Shapes.or(Block.box(2, 2, 13, 14, 14, 15), Block.box(4, 4, 15, 12, 12, 16));
    private static final VoxelShape SOUTH = Shapes.or(Block.box(2, 2, 1, 14, 14, 3), Block.box(4, 4, 0, 12, 12, 1));
    private static final VoxelShape EAST = Shapes.or(Block.box(1, 2, 2, 3, 14, 14), Block.box(0, 4, 4, 1, 12, 12));
    private static final VoxelShape WEST = Shapes.or(Block.box(13, 2, 2, 15, 14, 14), Block.box(15, 4, 4, 16, 12, 12));

    public MeStandardOscilloscopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace() : context.getHorizontalDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) { case EAST -> EAST; case SOUTH -> SOUTH; case WEST -> WEST; default -> NORTH; };
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
}

