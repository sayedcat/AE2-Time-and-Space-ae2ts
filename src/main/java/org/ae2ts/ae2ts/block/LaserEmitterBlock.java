package org.ae2ts.ae2ts.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Receives light from its base and reports the current exposure requirements. */
public final class LaserEmitterBlock extends DirectionalBlock implements net.minecraft.world.level.block.EntityBlock {
    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state,net.minecraft.world.level.Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.phys.BlockHitResult hit){
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.lens.LaserReceiverEntity laser){
            org.ae2ts.ae2ts.lens.SpectrumNetwork.refresh(laser.getLevel());
            var input=laser.received();String actual=input==null?"无入射光":input.color()==org.ae2ts.ae2ts.lens.PrismSpectrum.WHITE?"白光 / 光强 "+input.strength():org.ae2ts.ae2ts.lens.PrismSpectrum.frequency(input.color())+"×10¹⁵ kHz / 光强 "+input.strength()+" / "+input.latticeEnergyJ().stripTrailingZeros().toPlainString()+" J";
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("入射："+actual),false);
            var stepIndex=Math.clamp(laser.processingStep,0,LaserAssemblySequence.STEPS.size()-1);var step=LaserAssemblySequence.STEPS.get(stepIndex);
            int progress=level.getGameTime()<=laser.processingUntil?laser.processingProgress:0;
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("机械芯片 · 第 "+(stepIndex+1)+"/"+LaserAssemblySequence.STEPS.size()+" 步 · 需要黄光 "+org.ae2ts.ae2ts.lens.PrismSpectrum.frequency(step.color())+"×10¹⁵ kHz / 光强 "+step.strength()+" / "+step.energy()+" J · 剩余 "+Math.max(0,step.ticks()-progress)+" 刻"),false);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos p,BlockState s){return new org.ae2ts.ae2ts.lens.LaserReceiverEntity(p,s);}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(net.minecraft.world.level.Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){return !level.isClientSide&&type==org.ae2ts.ae2ts.lens.LensRegistration.LASER_ENTITY.get()?(l,p,s,b)->org.ae2ts.ae2ts.lens.SpectrumNetwork.update(l):null;}
    public static final MapCodec<LaserEmitterBlock> CODEC = simpleCodec(LaserEmitterBlock::new);
    private static final VoxelShape[] SHAPES = new VoxelShape[6];
    static {
        for (int turn = 0; turn < 6; turn++) {
            VoxelShape shape = Shapes.empty();
            shape = Shapes.or(shape, section(-8, 8, 5.346666666666666, 6.68, -8, 8, turn, 1));
            shape = Shapes.or(shape, section(-7.333333333333333, 7.333333333333332, 4.946666666666665, 5.346666666666666, -7.333333333333333, 7.333333333333332, turn, 1));
            shape = Shapes.or(shape, section(-6.266666666666667, 6.266666666666666, 3.6133333333333333, 4.946666666666665, -6.266666666666667, 6.266666666666666, turn, 1));
            shape = Shapes.or(shape, section(-5.533333333333334, 5.533333333333335, 3.213333333333333, 3.6133333333333333, -5.533333333333334, 5.533333333333335, turn, 1));
            shape = Shapes.or(shape, section(-4.533333333333333, 4.533333333333333, 2.013333333333332, 3.213333333333333, -4.533333333333333, 4.533333333333333, turn, 1));
            shape = Shapes.or(shape, section(-3.5999999999999996, 3.5999999999999996, 0.9466666666666654, 2.013333333333332, -3.5999999999999996, 3.5999999999999996, turn, 1));
            shape = Shapes.or(shape, section(-2.9333333333333336, 2.9333333333333336, -0.7866666666666653, 0.9466666666666654, -2.9333333333333336, 2.9333333333333336, turn, 1));
            shape = Shapes.or(shape, section(-2.4000000000000004, 2.4000000000000004, -1.4533333333333331, -0.7866666666666653, -2.4000000000000004, 2.4000000000000004, turn, 1));
            shape = Shapes.or(shape, section(-1.7999999999999998, 1.8000000000000007, -3.9866666666666664, -1.4533333333333331, -1.7999999999999998, 1.8000000000000007, turn, 1));
            shape = Shapes.or(shape, section(-3.5999999999999996, -2.533333333333333, -5.986666666666666, -1.7200000000000006, -2.2666666666666666, 2.2666666666666657, turn, 1));
            shape = Shapes.or(shape, section(-3.5999999999999996, -2.533333333333333, -6.253333333333332, -5.986666666666666, -2.2666666666666666, 2.2666666666666657, turn, 1));
            shape = Shapes.or(shape, section(2.533333333333333, 3.5999999999999996, -5.986666666666666, -1.7200000000000006, -2.2666666666666666, 2.2666666666666657, turn, 1));
            shape = Shapes.or(shape, section(2.533333333333333, 3.5999999999999996, -6.253333333333332, -5.986666666666666, -2.2666666666666666, 2.2666666666666657, turn, 1));
            shape = Shapes.or(shape, section(-2.2666666666666666, 2.2666666666666657, -5.986666666666666, -1.7200000000000006, -3.5999999999999996, -2.533333333333333, turn, 1));
            shape = Shapes.or(shape, section(-2.2666666666666666, 2.2666666666666657, -6.253333333333332, -5.986666666666666, -3.5999999999999996, -2.533333333333333, turn, 1));
            shape = Shapes.or(shape, section(-2.2666666666666666, 2.2666666666666657, -5.986666666666666, -1.7200000000000006, 2.533333333333333, 3.5999999999999996, turn, 1));
            shape = Shapes.or(shape, section(-2.2666666666666666, 2.2666666666666657, -6.253333333333332, -5.986666666666666, 2.533333333333333, 3.5999999999999996, turn, 1));
            shape = Shapes.or(shape, section(-1.1333333333333329, 1.1333333333333329, -4.453333333333333, -3.9866666666666664, -1.1333333333333329, 1.1333333333333329, turn, 1));
            shape = Shapes.or(shape, section(-0.6399999999999997, 0.6400000000000006, -4.653333333333334, -4.453333333333333, -0.6399999999999997, 0.6400000000000006, turn, 1));
            SHAPES[turn] = shape.optimize();
        }
    }
    private static VoxelShape section(double x0, double x1, double d0, double d1,
            double h0, double h1, int turn, double scale) {
        double minX = 16, minY = 16, minZ = 16, maxX = 0, maxY = 0, maxZ = 0;
        for (double x : new double[]{8 + x0 * scale, 8 + x1 * scale}) {
            for (double y : new double[]{8 + h0 * scale, 8 + h1 * scale}) {
                for (double z : new double[]{(d0 + 9.32) * scale, (d1 + 9.32) * scale}) {
                    double rx = x, ry = y, rz = z;
                    if (turn < 4) {
                        for (int i = 0; i < turn; i++) { double oldX = rx; rx = 16 - rz; rz = oldX; }
                    } else if (turn == 4) { ry = 16 - z; rz = y; }
                    else { ry = z; rz = 16 - y; }
                    minX = Math.min(minX, rx); maxX = Math.max(maxX, rx);
                    minY = Math.min(minY, ry); maxY = Math.max(maxY, ry);
                    minZ = Math.min(minZ, rz); maxZ = Math.max(maxZ, rz);
                }
            }
        }
        return Block.box(minX, minY, minZ, maxX, maxY, maxZ);
    }
    public LaserEmitterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }
    @Override protected MapCodec<? extends DirectionalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.create(collisionShape(state).bounds());
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return collisionShape(state);
    }
    private static VoxelShape collisionShape(BlockState state) {
        return SHAPES[switch (state.getValue(FACING)) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; case UP -> 4; case DOWN -> 5; default -> 0; }];
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) { return state.setValue(FACING, rotation.rotate(state.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState state, Mirror mirror) { return state.rotate(mirror.getRotation(state.getValue(FACING))); }
}


