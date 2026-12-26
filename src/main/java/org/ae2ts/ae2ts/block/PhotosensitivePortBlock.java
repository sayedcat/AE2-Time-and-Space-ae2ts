package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class PhotosensitivePortBlock extends DirectionalBlock {
    public enum Mode implements net.minecraft.util.StringRepresentable {
        PHOTOSENSITIVE, INPUT, OUTPUT;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
        public Mode next() { return values()[(ordinal() + 1) % values().length]; }
    }
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<Mode> MODE =
            net.minecraft.world.level.block.state.properties.EnumProperty.create("mode", Mode.class);
    public static final MapCodec<PhotosensitivePortBlock> CODEC =
            simpleCodec(PhotosensitivePortBlock::new);

    public PhotosensitivePortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, Mode.PHOTOSENSITIVE));
    }

    @Override protected MapCodec<? extends DirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MODE);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}

