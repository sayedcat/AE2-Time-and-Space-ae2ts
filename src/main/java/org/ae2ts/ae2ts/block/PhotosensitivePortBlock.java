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

public final class PhotosensitivePortBlock extends DirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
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
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos,BlockState state){return new org.ae2ts.ae2ts.lens.PhotosensitivePortEntity(pos,state);}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){return !level.isClientSide&&type==org.ae2ts.ae2ts.lens.LensRegistration.PORT_ENTITY.get()?(l,p,s,b)->{org.ae2ts.ae2ts.lens.SpectrumNetwork.update(l);((org.ae2ts.ae2ts.lens.PhotosensitivePortEntity)b).tickItems();}:null;}
    @Override protected void onRemove(BlockState s,net.minecraft.world.level.Level l,net.minecraft.core.BlockPos p,BlockState next,boolean moving){if(!s.is(next.getBlock())&&l.getBlockEntity(p) instanceof org.ae2ts.ae2ts.lens.PhotosensitivePortEntity be){if(!l.isClientSide)be.dropItems();l.invalidateCapabilities(p);}super.onRemove(s,l,p,next,moving);}
}

