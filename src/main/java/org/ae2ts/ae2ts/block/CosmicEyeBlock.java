package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;

public final class CosmicEyeBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING=BlockStateProperties.FACING;
    public static final MapCodec<CosmicEyeBlock> CODEC=simpleCodec(CosmicEyeBlock::new);
    public CosmicEyeBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos,BlockState state){return new org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,org.ae2ts.ae2ts.cosmiceye.CosmicEyeSystems.ENTITY.get(),(l,p,s,be)->be.tick());}
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        if(player.isShiftKeyDown())return net.minecraft.world.InteractionResult.PASS;
        if(player instanceof net.minecraft.server.level.ServerPlayer server&&SpatialAccess.mayEdit(player,pos)&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity be)
            server.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,p)->new org.ae2ts.ae2ts.cosmiceye.CosmicEyeMenu(id,inv,be),getName()),buf->buf.writeBlockPos(pos));
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        var player=context.getPlayer();
        var facing=player!=null&&player.getXRot()>45?Direction.UP:player!=null&&player.getXRot() < -45?Direction.DOWN:context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING,facing);
    }
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
}
