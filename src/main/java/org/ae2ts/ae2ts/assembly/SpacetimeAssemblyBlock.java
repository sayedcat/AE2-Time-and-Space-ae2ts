package org.ae2ts.ae2ts.assembly;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class SpacetimeAssemblyBlock extends BaseEntityBlock {
    public static final MapCodec<SpacetimeAssemblyBlock> CODEC=simpleCodec(SpacetimeAssemblyBlock::new);
    public static final BooleanProperty LIT=BlockStateProperties.LIT;
    public static final DirectionProperty FACING=BlockStateProperties.HORIZONTAL_FACING;
    public SpacetimeAssemblyBlock(Properties properties){
        super(properties);registerDefaultState(stateDefinition.any().setValue(LIT,false).setValue(FACING,Direction.NORTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(LIT,FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new SpacetimeAssemblyBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,SpacetimeAssemblyRegistration.ENTITY.get(),SpacetimeAssemblyBlockEntity::tick);
    }
    private InteractionResult open(Level level,BlockPos pos,Player player){
        if(player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof SpacetimeAssemblyBlockEntity be)
            server.openMenu(be,buffer->buffer.writeBlockPos(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){return open(level,pos,player);}
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        open(level,pos,player);return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected java.util.List<ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder builder){
        var drops=super.getDrops(state,builder);
        if(builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof SpacetimeAssemblyBlockEntity be)
            for(var stack:drops)if(stack.is(this.asItem())){be.attachBatchCredit(stack);break;}
        return drops;
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        if(!state.is(replacement.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof SpacetimeAssemblyBlockEntity be){
            for(int slot=0;slot<be.inventory().getSlots();slot++){
                var stack=be.inventory().getStackInSlot(slot).copy();
                while(!stack.isEmpty())popResource(level,pos,stack.split(stack.getMaxStackSize()));
            }
        }
        super.onRemove(state,level,pos,replacement,moving);
    }
}
