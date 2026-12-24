package org.ae2ts.ae2ts.lens;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.shapes.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

public class GravitationalLensBlock extends BaseEntityBlock {
    public static final MapCodec<GravitationalLensBlock> CODEC = simpleCodec(GravitationalLensBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final IntegerProperty LIGHT = BlockStateProperties.LEVEL;
    public static final BooleanProperty MOUNTED = BooleanProperty.create("mounted");
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape DISC = Block.box(1,7,1,15,9,15);
    public GravitationalLensBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(AXIS,Direction.Axis.X).setValue(LIGHT,0).setValue(MOUNTED,false).setValue(FACING,Direction.NORTH)); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(AXIS,LIGHT,MOUNTED,FACING); }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.MODEL; }
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState s,Level l,BlockPos p,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        if(!player.isShiftKeyDown()||!player.mayBuild()||!l.mayInteract(player,p))return net.minecraft.world.InteractionResult.PASS;
        if(!l.isClientSide){
            l.setBlock(p,s.getValue(MOUNTED)?ShimmeringSupportRegistration.BLOCK.get().defaultBlockState():Blocks.AIR.defaultBlockState(),3);
            var stack=new net.minecraft.world.item.ItemStack(asItem());
            if(!player.getInventory().add(stack))Block.popResource(l,p,stack);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override protected VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        if(!s.getValue(MOUNTED))return DISC;
        return Shapes.or(Block.box(7,0,7,9,16,9),s.getValue(AXIS)==Direction.Axis.X?Block.box(10,7,2,22,9,14):Block.box(2,7,10,14,9,22));
    }
    @Override protected boolean propagatesSkylightDown(BlockState s,BlockGetter l,BlockPos p) { return true; }
    @Override protected int getLightBlock(BlockState s,BlockGetter l,BlockPos p) { return 0; }
    public static boolean supported(LevelReader l,BlockPos p,Direction.Axis axis) {
        var d=Direction.get(Direction.AxisDirection.POSITIVE,axis);
        // Unloaded neighbours are unknown, never a reason to destroy a saved lens.
        return (!l.hasChunkAt(p.relative(d)) || l.getBlockState(p.relative(d)).is(ShimmeringSupportRegistration.BLOCK.get()))
                && (!l.hasChunkAt(p.relative(d.getOpposite())) || l.getBlockState(p.relative(d.getOpposite())).is(ShimmeringSupportRegistration.BLOCK.get()));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return null;
    }
    @Override protected boolean canSurvive(BlockState s,LevelReader l,BlockPos p) {
        if(!s.getValue(MOUNTED))return supported(l,p,s.getValue(AXIS));
        var q=p.relative(Direction.get(Direction.AxisDirection.POSITIVE,s.getValue(AXIS)));
        return !l.hasChunkAt(q)||l.getBlockState(q).is(ShimmeringSupportRegistration.BLOCK.get());
    }
    @Override protected BlockState updateShape(BlockState s,Direction d,BlockState n,LevelAccessor l,BlockPos p,BlockPos np) {
        if(s.canSurvive(l,p))return s;
        if(s.getValue(MOUNTED)){
            if(l instanceof net.minecraft.server.level.ServerLevel server)Block.popResource(server,p,new net.minecraft.world.item.ItemStack(asItem()));
            return ShimmeringSupportRegistration.BLOCK.get().defaultBlockState();
        }
        // Returning air invokes Block.updateOrDestroy, which drops the lens through its loot table.
        // The legacy mounted branch above replaces the block with a post, so only that branch drops manually.
        return Blocks.AIR.defaultBlockState();
    }
    @Override protected void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving) {
        if(!s.is(next.getBlock()) && !l.isClientSide) LensBeam.clearOutput(l,p,s);
        super.onRemove(s,l,p,next,moving);
    }
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s) { return new LensBlockEntity(p,s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t) {
        return l.isClientSide?null:createTickerHelper(t,LensRegistration.ENTITY.get(),LensBlockEntity::tick);
    }
}
