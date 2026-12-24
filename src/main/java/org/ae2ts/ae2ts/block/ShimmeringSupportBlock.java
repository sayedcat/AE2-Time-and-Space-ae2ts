package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A fixed vertical shaft. Neighbours never add horizontal arms or collision shapes. */
public final class ShimmeringSupportBlock extends Block {
    public static final MapCodec<ShimmeringSupportBlock> CODEC = simpleCodec(ShimmeringSupportBlock::new);
    private static final VoxelShape SHAFT = Block.box(7, 0, 7, 9, 16, 9);
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LIGHT=net.minecraft.world.level.block.state.properties.BlockStateProperties.LEVEL;

    public ShimmeringSupportBlock(Properties properties) { super(properties.lightLevel(s->s.getValue(LIGHT)));registerDefaultState(stateDefinition.any().setValue(LIGHT,0)); }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(LIGHT);}
    @Override protected void tick(BlockState s,net.minecraft.server.level.ServerLevel l,BlockPos p,net.minecraft.util.RandomSource random){
        int n=org.ae2ts.ae2ts.lens.LensBeam.lightAt(l,p);
        if(s.getValue(LIGHT)!=n)l.setBlock(p,s.setValue(LIGHT,n),3);
        if(n>0)l.scheduleTick(p,this,5);
    }

    @Override protected MapCodec<? extends Block> codec() { return CODEC; }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) { return SHAFT; }

    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) { return SHAFT; }

    @Override protected boolean skipRendering(BlockState state, BlockState neighbour, Direction direction) {
        return direction.getAxis().isVertical() && neighbour.is(this)
                || super.skipRendering(state, neighbour, direction);
    }
}
