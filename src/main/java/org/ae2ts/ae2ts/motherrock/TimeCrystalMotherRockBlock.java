package org.ae2ts.ae2ts.motherrock;

import appeng.core.definitions.AEBlocks;
import appeng.decorative.solid.BuddingCertusQuartzBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.ae2ts.ae2ts.crystal.TimeCrystalGrowthRegistration;

public final class TimeCrystalMotherRockBlock extends Block {
    public static final MapCodec<TimeCrystalMotherRockBlock> CODEC = simpleCodec(TimeCrystalMotherRockBlock::new);
    private static final Direction[] DIRECTIONS = Direction.values();

    public TimeCrystalMotherRockBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(BuddingCertusQuartzBlock.GROWTH_CHANCE) != 0) return;

        var direction = Util.getRandom(DIRECTIONS, random);
        var targetPos = pos.relative(direction);
        var target = level.getBlockState(targetPos);
        Block next = null;
        if (BuddingCertusQuartzBlock.canClusterGrowAtState(target)) {
            next = TimeCrystalGrowthRegistration.SPORE.get();
        } else if (target.hasProperty(AmethystClusterBlock.FACING)
                && target.getValue(AmethystClusterBlock.FACING) == direction) {
            if (target.is(TimeCrystalGrowthRegistration.SPORE.get())) next = TimeCrystalGrowthRegistration.SPROUT.get();
            else if (target.is(TimeCrystalGrowthRegistration.SPROUT.get())) next = TimeCrystalGrowthRegistration.PLANT.get();
            else if (target.is(TimeCrystalGrowthRegistration.PLANT.get())) next = TimeCrystalGrowthRegistration.CLUSTER.get();
        }
        if (next == null) return;

        level.setBlockAndUpdate(targetPos, next.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, direction)
                .setValue(AmethystClusterBlock.WATERLOGGED, target.getFluidState().getType() == Fluids.WATER));

        // Decay is rolled only after growth succeeds; flawless mother rock never decays while growing.
        if (this == TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get()
                || random.nextInt(BuddingCertusQuartzBlock.DECAY_CHANCE) != 0) return;
        Block degraded;
        if (this == TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get()) {
            degraded = TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get();
        } else if (this == TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get()) {
            degraded = TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get();
        } else {
            degraded = AEBlocks.QUARTZ_BLOCK.block();
        }
        level.setBlockAndUpdate(pos, degraded.defaultBlockState());
    }
}
