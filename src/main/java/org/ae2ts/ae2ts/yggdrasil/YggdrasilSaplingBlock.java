package org.ae2ts.ae2ts.yggdrasil;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class YggdrasilSaplingBlock extends BushBlock {
    public static final MapCodec<YggdrasilSaplingBlock> CODEC=simpleCodec(YggdrasilSaplingBlock::new);
    private static final VoxelShape SHAPE=Block.box(2,0,2,14,15,14);
    public YggdrasilSaplingBlock(Properties properties){super(properties);}
    @Override protected MapCodec<? extends BushBlock> codec(){return CODEC;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
    @Override protected boolean mayPlaceOn(BlockState soil,BlockGetter level,BlockPos pos){return soil.is(net.minecraft.tags.BlockTags.DIRT)||soil.is(Blocks.FARMLAND);}
    @Override protected void onPlace(BlockState state,net.minecraft.world.level.Level level,BlockPos pos,BlockState old,boolean moving){
        super.onPlace(state,level,pos,old,moving);
        if(level instanceof net.minecraft.server.level.ServerLevel server&&!old.is(this))YggdrasilGrowth.get(server).plant(server,pos);
    }
    @Override public int getFlammability(BlockState s,BlockGetter l,BlockPos p,net.minecraft.core.Direction d){return 0;}
    @Override protected void onRemove(BlockState state,net.minecraft.world.level.Level level,BlockPos pos,BlockState next,boolean moving){
        if(!next.is(this)&&level instanceof net.minecraft.server.level.ServerLevel server)YggdrasilGrowth.get(server).uproot(pos);
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public int getFireSpreadSpeed(BlockState s,BlockGetter l,BlockPos p,net.minecraft.core.Direction d){return 0;}
    @Override public boolean ignitedByLava(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p,net.minecraft.core.Direction d){return false;}
}
