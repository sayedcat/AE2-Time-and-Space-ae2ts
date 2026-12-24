package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;

public final class ParityLeftHelixHubBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ParityLeftHelixHubBlock> CODEC=simpleCodec(ParityLeftHelixHubBlock::new);
    public ParityLeftHelixHubBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec(){return CODEC;}
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        if(player instanceof net.minecraft.server.level.ServerPlayer server&&SpatialAccess.mayEdit(player,pos)){
            var found=org.ae2ts.ae2ts.parity.ParityHelixStructure.inspect(level,pos);
            server.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.parity_helix."+(found.formed()?"formed":found.loaded()?"incomplete":"unloaded"),found.matched(),found.total()),false);
            if(found.mismatch()!=null)server.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ae2ts.parity_helix.missing",found.mismatch().toShortString()),false);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
}
