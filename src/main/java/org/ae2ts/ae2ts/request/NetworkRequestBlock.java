package org.ae2ts.ae2ts.request;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

public final class NetworkRequestBlock extends BaseEntityBlock {
    public static final MapCodec<NetworkRequestBlock> CODEC=simpleCodec(NetworkRequestBlock::new);
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public NetworkRequestBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new NetworkRequestBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,NetworkRequestRegistration.ENTITY.get(),NetworkRequestBlockEntity::tick);
    }
    private void open(Level level,BlockPos pos,Player player){
        if(!level.isClientSide&&player instanceof net.minecraft.server.level.ServerPlayer
                &&!player.isShiftKeyDown()&&level.getBlockEntity(pos) instanceof NetworkRequestBlockEntity be
                &&org.ae2ts.ae2ts.block.SpatialAccess.mayEdit(player,pos))
            appeng.menu.MenuOpener.open(NetworkRequestRegistration.MENU.get(),player,appeng.menu.locator.MenuLocators.forBlockEntity(be));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        open(level,pos,player);return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        open(level,pos,player);return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        if(!level.isClientSide&&placer instanceof Player player&&level.getBlockEntity(pos) instanceof NetworkRequestBlockEntity be)be.node.setOwningPlayer(player);
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state,LootParams.Builder builder){
        var drops=super.getDrops(state,builder);
        if(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof NetworkRequestBlockEntity be){
            for(var stack:drops)if(stack.is(asItem())){
                var tag=be.itemData();tag.putString("id","ae2ts:"+NetworkRequestRegistration.ID);
                stack.set(DataComponents.BLOCK_ENTITY_DATA,CustomData.of(tag));
            }
        }return drops;
    }
}
