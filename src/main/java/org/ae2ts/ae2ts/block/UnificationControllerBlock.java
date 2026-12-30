package org.ae2ts.ae2ts.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
public final class UnificationControllerBlock extends BaseEntityBlock {
 public static final MapCodec<UnificationControllerBlock> CODEC=simpleCodec(UnificationControllerBlock::new);
 public UnificationControllerBlock(Properties p){super(p);}
 @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
 @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
 @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new UnificationControllerEntity(p,s);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,
         BlockState state, BlockEntityType<T> type) {
     return level.isClientSide ? null : createTickerHelper(type, UnificationSquareControllerRegistration.ENTITY.get(),
             UnificationControllerEntity::tick);
 }
}
