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

public final class SpacetimeLogicGateBlock extends HorizontalDirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
    public static final MapCodec<SpacetimeLogicGateBlock> CODEC = simpleCodec(SpacetimeLogicGateBlock::new);

    public SpacetimeLogicGateBlock(Properties properties) {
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

    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos, BlockState state) {
        return new org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity(pos, state);
    }

    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level, BlockState state, net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        return !level.isClientSide && type == SpacetimeLogicGateRegistration.ENTITY.get()
                ? (l, p, s, be) -> org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity.tick(l, p, s, (org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity) be) : null;
    }

    private void open(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player) {
        if (!player.isShiftKeyDown() && player instanceof net.minecraft.server.level.ServerPlayer
                && SpatialAccess.mayEdit(player, pos)
                && level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity be)
            appeng.menu.MenuOpener.open(SpacetimeLogicGateRegistration.MENU.get(), player, appeng.menu.locator.MenuLocators.forBlockEntity(be));
    }

    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        open(level, pos, player);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (player.isShiftKeyDown()) return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        open(level, pos, player);
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void setPlacedBy(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity entity, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(level, pos, state, entity, stack);
        if (!level.isClientSide && entity instanceof net.minecraft.world.entity.player.Player player
                && level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity be) be.node.setOwningPlayer(player);
    }

    @Override protected void onRemove(BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity be) be.cancelRequests();
        super.onRemove(state, level, pos, next, moving);
    }

    @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY) instanceof org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity be)
            for (var stack : drops) if (stack.is(asItem())) {
                var tag = be.itemData(); tag.putString("id", "ae2ts:" + SpacetimeLogicGateRegistration.ID);
                stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.CustomData.of(tag));
            }
        return drops;
    }
}
