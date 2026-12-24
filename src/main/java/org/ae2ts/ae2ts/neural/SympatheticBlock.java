package org.ae2ts.ae2ts.neural;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;

public final class SympatheticBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<SympatheticBlock> CODEC=simpleCodec(SympatheticBlock::new);
    public SympatheticBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new SympatheticBlockEntity(pos,state);}
    private void open(Level level,BlockPos pos,net.minecraft.world.entity.player.Player player){
        if(!level.isClientSide&&!player.isShiftKeyDown()&&org.ae2ts.ae2ts.block.SpatialAccess.mayEdit(player,pos)
                &&level.getBlockEntity(pos) instanceof SympatheticBlockEntity be)
            appeng.menu.MenuOpener.open(SympatheticRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        open(level,pos,player);return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        if(player.isShiftKeyDown())return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        open(level,pos,player);return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return !level.isClientSide&&type==SympatheticRegistration.ENTITY.get()?(l,p,s,b)->SympatheticBlockEntity.tick(l,p,(SympatheticBlockEntity)b):null;
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity entity,ItemStack stack){
        super.setPlacedBy(level,pos,state,entity,stack);
        if(entity instanceof net.minecraft.world.entity.player.Player player&&level.getBlockEntity(pos) instanceof SympatheticBlockEntity be)be.node.setOwningPlayer(player);
    }
}
