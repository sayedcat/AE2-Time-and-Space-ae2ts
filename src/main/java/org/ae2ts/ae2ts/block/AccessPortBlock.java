package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import Item.ModItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public final class AccessPortBlock extends BaseEntityBlock {
    public static final MapCodec<AccessPortBlock> CODEC = simpleCodec(AccessPortBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public AccessPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    private net.minecraft.world.InteractionResult open(net.minecraft.world.level.Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player) {
        if(player.isShiftKeyDown())
            return net.minecraft.world.InteractionResult.PASS;
        if(level.getBlockState(pos).is(AccessPortRegistration.SPATIAL_GEOMETRY.block().get())){
            if(player instanceof net.minecraft.server.level.ServerPlayer server&&level.getBlockEntity(pos) instanceof AccessPortBlockEntity be&&SpatialAccess.mayEdit(player,pos))server.openMenu(be,buf->buf.writeBlockPos(pos));
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof AccessPortBlockEntity port)
            serverPlayer.openMenu(port, buffer -> buffer.writeBlockPos(pos));
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.phys.BlockHitResult hit) {
        return open(level, pos, player);
    }
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,
            BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand,
            net.minecraft.world.phys.BlockHitResult hit) {
        // Let the scheduler's item interaction run instead of consuming the click to open the port.
        if (stack.getItem() instanceof StructureSchedulerItem)
            return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (player.isShiftKeyDown())
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        open(level, pos, player);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
            net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide
                && placer instanceof net.minecraft.world.entity.player.Player player
                && level.getBlockEntity(pos) instanceof AccessPortBlockEntity port)
            port.mainNode().setOwningPlayer(player);
    }

    @Override protected void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
            BlockState replacement, boolean moving) {
        if(!state.is(replacement.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof AccessPortBlockEntity port){port.releaseCraftingCpu();if(!port.isSpatialPort())port.dropModules();if(port.spatial()!=null)port.spatial().dropContents();}
        super.onRemove(state,level,pos,replacement,moving);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AccessPortBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,
            BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide
                ? createTickerHelper(type, AccessPortRegistration.ENTITY.get(), AccessPortBlockEntity::serverTick) : null;
    }

    @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,net.minecraft.world.level.storage.loot.LootParams.Builder builder){
        var be=builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY);
        if(be instanceof AccessPortBlockEntity port && (port.replacesTimePortDrop()
                || (port.spatial()!=null && port.spatial().hasContents())))return java.util.List.of();
        return super.getDrops(state,builder);
    }

    @Override protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
        return net.minecraft.world.level.block.RenderShape.MODEL;
    }

    @Override protected MapCodec<? extends AccessPortBlock> codec() { return CODEC; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var player=context.getPlayer();
        var direction=context.getClickedFace();
        if(player!=null){
            double pitch=Math.toRadians(player.getXRot()),yaw=Math.toRadians(player.getYRot());
            direction=Direction.getNearest((float)(Math.sin(yaw)*Math.cos(pitch)),(float)Math.sin(pitch),(float)(-Math.cos(yaw)*Math.cos(pitch)));
        }
        if(this!=AccessPortRegistration.TIME_CUBE.block().get())direction=context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING,direction);
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
