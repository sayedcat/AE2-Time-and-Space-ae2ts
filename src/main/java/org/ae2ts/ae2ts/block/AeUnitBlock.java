package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public class AeUnitBlock extends HorizontalDirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
    public static final MapCodec<AeUnitBlock> CODEC = simpleCodec(AeUnitBlock::new);

    public AeUnitBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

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

    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos,BlockState state) {
        return new org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity(pos,state);
    }
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return !level.isClientSide&&type==org.ae2ts.ae2ts.spatial.SpatialRegistration.MODULE.get()?(l,p,s,b)->org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity.tick(l,p,s,(org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity)b):null;
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit) {
        if(!player.isShiftKeyDown()&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity be&&be.isPattern()) {
            if(player instanceof net.minecraft.server.level.ServerPlayer server&&SpatialAccess.mayEdit(player,pos)&&be.canOpen())server.openMenu(be,buf->buf.writeBlockPos(pos));
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        return net.minecraft.world.InteractionResult.PASS;
    }
    @Override protected void onRemove(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity be)be.dropPatterns();
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public void setPlacedBy(net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity entity,net.minecraft.world.item.ItemStack stack){
        super.setPlacedBy(level,pos,state,entity,stack);
        if(entity instanceof net.minecraft.world.entity.player.Player player&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.spatial.SpatialModuleBlockEntity be)be.node.setOwningPlayer(player);
    }
}
