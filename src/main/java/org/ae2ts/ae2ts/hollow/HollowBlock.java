package org.ae2ts.ae2ts.hollow;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class HollowBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING=net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
    public static final MapCodec<HollowBlock> CODEC = simpleCodec(HollowBlock::new);

    public HollowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos,BlockState state){return new org.ae2ts.ae2ts.hollow.HollowBlockEntity(pos,state);}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,org.ae2ts.ae2ts.hollow.HollowRegistration.ENTITY.get(),(l,p,s,be)->be.tick());
    }
    @Override protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state){return net.minecraft.world.level.block.RenderShape.MODEL;}
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        if(player.isShiftKeyDown())return net.minecraft.world.InteractionResult.PASS;
        if(player instanceof net.minecraft.server.level.ServerPlayer server)org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.open(server,pos);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    public static void open(net.minecraft.world.entity.player.Player player,HollowBlockEntity be){
        if(player instanceof net.minecraft.server.level.ServerPlayer server&&org.ae2ts.ae2ts.block.SpatialAccess.mayEdit(player,be.getBlockPos()))
            server.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,p)->new HollowMenu(id,inv,be),net.minecraft.network.chat.Component.translatable("gui.ae2ts.hollow.title")),buf->buf.writeBlockPos(be.getBlockPos()));
    }
    @Override protected void onRemove(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,BlockState replacement,boolean moving){
        if(!state.is(replacement.getBlock())&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.hollow.HollowBlockEntity be)be.dropPacked();
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
