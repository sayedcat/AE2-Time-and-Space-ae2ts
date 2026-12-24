package org.ae2ts.ae2ts.lens;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

/** Persisted scheduled ticks revalidate illumination after reload, even if the source is gone. */
public final class LensLightBlock extends Block {
    public static final MapCodec<LensLightBlock> CODEC=simpleCodec(LensLightBlock::new);
    public LensLightBlock(Properties p) { super(p);registerDefaultState(stateDefinition.any().setValue(GravitationalLensBlock.LIGHT,0)); }
    @Override protected MapCodec<? extends Block> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(GravitationalLensBlock.LIGHT);}
    @Override protected RenderShape getRenderShape(BlockState s){return RenderShape.INVISIBLE;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){return Shapes.empty();}
    @Override protected boolean propagatesSkylightDown(BlockState s,BlockGetter l,BlockPos p){return true;}
    @Override protected int getLightBlock(BlockState s,BlockGetter l,BlockPos p){return 0;}
    @Override protected void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){if(!l.isClientSide)l.scheduleTick(p,this,5);}
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource random){
        int light=LensBeam.lightAt(l,p);
        if(light==0){l.setBlock(p,Blocks.AIR.defaultBlockState(),3);return;}
        if(s.getValue(GravitationalLensBlock.LIGHT)!=light)l.setBlock(p,s.setValue(GravitationalLensBlock.LIGHT,light),3);
        l.scheduleTick(p,this,5);
    }
}
