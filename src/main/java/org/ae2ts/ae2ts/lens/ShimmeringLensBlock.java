package org.ae2ts.ae2ts.lens;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.*;

public final class ShimmeringLensBlock extends GravitationalLensBlock {
    public static final MapCodec<ShimmeringLensBlock> CODEC=simpleCodec(ShimmeringLensBlock::new);
    public ShimmeringLensBlock(Properties p){super(p);registerDefaultState(defaultBlockState().setValue(MOUNTED,true));}
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c){
        boolean mounted=s.getValue(MOUNTED);
        var result=mounted?net.minecraft.world.level.block.Block.box(7,0,7,9,16,9):Shapes.empty();
        var facing=s.getValue(FACING);boolean x=s.getValue(AXIS)==Direction.Axis.X;
        // Stair-step bounds follow the tilted plate rather than an invisible full cube.
        for(int i=0;i<8;i++){
            double along=3+i*1.25,y=8-(along-8)*(facing.getAxisDirection()==Direction.AxisDirection.POSITIVE?1:-1);
            int shift=mounted?0:8;
            result=Shapes.or(result,x?box(10-shift,y-1,along,22-shift,y+1,along+1.25):box(along,y-1,10-shift,along+1.25,y+1,22-shift));
        }
        return result;
    }
}
