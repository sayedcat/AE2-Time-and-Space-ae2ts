package org.ae2ts.ae2ts.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
public final class UnificationControllerBlock extends BaseEntityBlock {
 public static final MapCodec<UnificationControllerBlock> CODEC=simpleCodec(UnificationControllerBlock::new);
 public UnificationControllerBlock(Properties p){super(p);}
 @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level,
         BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
     if (player.isShiftKeyDown()) return net.minecraft.world.InteractionResult.PASS;
     if (player instanceof net.minecraft.server.level.ServerPlayer server)
         org.ae2ts.ae2ts.machine.MegastructureStatusNetwork.open(server, pos);
     return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
 }
 @Override public void setPlacedBy(net.minecraft.world.level.Level level, BlockPos pos, BlockState state,
         net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
     super.setPlacedBy(level, pos, state, placer, stack);
     if (!level.isClientSide && placer instanceof net.minecraft.world.entity.player.Player player
             && level.getBlockEntity(pos) instanceof UnificationControllerEntity be) be.node().setOwningPlayer(player);
 }
 @Override protected java.util.List<net.minecraft.world.item.ItemStack> getDrops(BlockState state,
         net.minecraft.world.level.storage.loot.LootParams.Builder builder) {
     var drops = super.getDrops(state, builder);
     if (builder.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.BLOCK_ENTITY)
             instanceof UnificationControllerEntity be) be.unweaver().preserveTanks(drops);
     return drops;
 }
 @Override protected void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos,
         BlockState next, boolean moving) {
     if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof UnificationControllerEntity be)
         be.unweaver().drop();
     super.onRemove(state, level, pos, next, moving);
 }
 @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new UnificationControllerEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,
         BlockState state, BlockEntityType<T> type) {
     return level.isClientSide ? null : createTickerHelper(type, UnificationSquareControllerRegistration.ENTITY.get(),
             UnificationControllerEntity::tick);
 }
}
