package org.ae2ts.ae2ts.spatial;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

public final class SpatialPartView implements BlockGetter {
    private final Map<BlockPos,BlockState> states;
    private final int minY,height;

    public SpatialPartView(SpatialMotion.Part part,Map<BlockPos,Block> materials){
        var copy=new HashMap<BlockPos,BlockState>();int min=Integer.MAX_VALUE,max=Integer.MIN_VALUE;
        for(var cell:part.cells()){
            var pos=new BlockPos(cell[0],cell[1],cell[2]);
            copy.put(pos,materials.get(pos).defaultBlockState());min=Math.min(min,pos.getY());max=Math.max(max,pos.getY());
        }
        states=Map.copyOf(copy);minY=min;height=max-min+1;
    }
    @Override public BlockState getBlockState(BlockPos pos){return states.getOrDefault(pos,Blocks.AIR.defaultBlockState());}
    @Override public FluidState getFluidState(BlockPos pos){return getBlockState(pos).getFluidState();}
    @Override public BlockEntity getBlockEntity(BlockPos pos){return null;}
    @Override public int getMinBuildHeight(){return minY;}
    @Override public int getHeight(){return height;}
}
