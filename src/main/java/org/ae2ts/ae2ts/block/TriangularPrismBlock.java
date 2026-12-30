package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

/** Dimensions in block units, shared with the selection outline and triangular_prism.obj. */
public final class TriangularPrismBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<TriangularPrismBlock> CODEC=simpleCodec(TriangularPrismBlock::new);
    public static final float HALF_SPAN=7f/16, HEIGHT=15f/16;
    private static final int SLICES=30;
    private static final VoxelShape Z=shape(false),X=shape(true);
    public TriangularPrismBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    private static VoxelShape shape(boolean rotated){
        var result=Shapes.empty();
        // Half-pixel slices approximate the two slopes for ray picking and collision only.
        for(int i=0;i<SLICES;i++){
            double half=HALF_SPAN*(SLICES-i)/(double)SLICES;
            double x=rotated?HALF_SPAN:half, z=rotated?half:HALF_SPAN;
            double y0=HEIGHT*i/(double)SLICES, y1=HEIGHT*(i+1)/(double)SLICES;
            result=Shapes.joinUnoptimized(result,Shapes.box(.5-x,y0,.5-z,.5+x,y1,.5+z),BooleanOp.OR);
        }
        return result.optimize();
    }
    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return state.getValue(FACING).getAxis()==Direction.Axis.X?X:Z;}
    @Override protected boolean propagatesSkylightDown(BlockState state,BlockGetter level,BlockPos pos){return true;}
    @Override protected int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return 0;}
    @Override protected BlockState rotate(BlockState state,Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new org.ae2ts.ae2ts.lens.PrismBlockEntity(pos,state);}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){
        return !level.isClientSide&&type==org.ae2ts.ae2ts.lens.LensRegistration.PRISM_ENTITY.get()?(l,p,s,b)->org.ae2ts.ae2ts.lens.PrismBlockEntity.tick(l,p,s,(org.ae2ts.ae2ts.lens.PrismBlockEntity)b):null;
    }
}
