package org.ae2ts.ae2ts.block;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
public final class TimeRearCoreBlock extends BaseEntityBlock {
    public static final MapCodec<TimeRearCoreBlock> CODEC=simpleCodec(TimeRearCoreBlock::new);
    public TimeRearCoreBlock(Properties p){super(p);}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new TimeRearCoreEntity(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level l,BlockState s,BlockEntityType<T> t){return l.isClientSide?null:createTickerHelper(t,AccessPortRegistration.REAR_ENTITY.get(),TimeRearCoreEntity::tick);}
}
