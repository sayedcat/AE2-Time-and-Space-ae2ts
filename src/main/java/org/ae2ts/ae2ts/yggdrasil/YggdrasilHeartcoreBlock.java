package org.ae2ts.ae2ts.yggdrasil;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class YggdrasilHeartcoreBlock extends BaseEntityBlock {
    public static final MapCodec<YggdrasilHeartcoreBlock> CODEC=simpleCodec(YggdrasilHeartcoreBlock::new);
    public YggdrasilHeartcoreBlock(Properties properties){super(properties);}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new YggdrasilHeartcoreBlockEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public int getFlammability(BlockState s,net.minecraft.world.level.BlockGetter l,BlockPos p,net.minecraft.core.Direction d){return 0;}
    @Override public int getFireSpreadSpeed(BlockState s,net.minecraft.world.level.BlockGetter l,BlockPos p,net.minecraft.core.Direction d){return 0;}
    @Override public boolean ignitedByLava(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.core.Direction d){return false;}
}
