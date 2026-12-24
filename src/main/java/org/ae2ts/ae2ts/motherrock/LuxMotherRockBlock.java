package org.ae2ts.ae2ts.motherrock;

import appeng.core.definitions.AEBlocks;
import appeng.decorative.solid.BuddingCertusQuartzBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.ae2ts.ae2ts.crystal.LuxCrystalGrowthRegistration;

public final class LuxMotherRockBlock extends Block {
    public static final MapCodec<LuxMotherRockBlock> CODEC = simpleCodec(LuxMotherRockBlock::new);
    public static final int LIGHT_CHECK_INTERVAL = 20 * 60;
    private static final Direction[] DIRECTIONS = Direction.values();

    public LuxMotherRockBlock(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends Block> codec() { return CODEC; }

    /** Opaque mother-rock cells contain no light; sample their illuminated surfaces too.
     * Local raw brightness includes the current sky darkening, unlike raw skylight. */
    public static int environmentalLight(Level level, BlockPos pos) {
        int light = level.getMaxLocalRawBrightness(pos);
        for (var direction : DIRECTIONS) {
            light = Math.max(light, level.getMaxLocalRawBrightness(pos.relative(direction)));
        }
        return light;
    }

    private void ensureLightCheck(ServerLevel level, BlockPos pos) {
        if (this == LuxMotherRockRegistration.SPARKLING.block().get()
                && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, LIGHT_CHECK_INTERVAL);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (level instanceof ServerLevel server) ensureLightCheck(server, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this != LuxMotherRockRegistration.SPARKLING.block().get()) return;
        if (environmentalLight(level, pos) < 8) {
            level.setBlockAndUpdate(pos, degradedBlock().defaultBlockState());
        } else {
            ensureLightCheck(level, pos);
        }
    }

    public Block degradedBlock() {
        var entries = LuxMotherRockRegistration.ALL;
        for (int i = 0; i < entries.size() - 1; i++) {
            if (this == entries.get(i).block().get()) return entries.get(i + 1).block().get();
        }
        return AEBlocks.QUARTZ_BLOCK.block();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Also initialize the timer for sparkling blocks placed in older saves.
        ensureLightCheck(level, pos);
        if (environmentalLight(level, pos) <= 12
                || random.nextInt(BuddingCertusQuartzBlock.GROWTH_CHANCE) != 0) return;
        var direction = Util.getRandom(DIRECTIONS, random);
        var targetPos = pos.relative(direction);
        var target = level.getBlockState(targetPos);
        var stages = LuxCrystalGrowthRegistration.ALL;
        Block next = null;
        if (BuddingCertusQuartzBlock.canClusterGrowAtState(target)) {
            next = stages.getFirst().block().get();
        } else if (target.hasProperty(AmethystClusterBlock.FACING)
                && target.getValue(AmethystClusterBlock.FACING) == direction) {
            for (int i = 0; i < stages.size() - 1; i++) {
                if (target.is(stages.get(i).block().get())) next = stages.get(i + 1).block().get();
            }
        }
        if (next == null) return;
        if (!level.setBlockAndUpdate(targetPos, next.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, direction)
                .setValue(AmethystClusterBlock.WATERLOGGED, target.getFluidState().getType() == Fluids.WATER))) return;
        if (this != LuxMotherRockRegistration.SPARKLING.block().get()
                && random.nextInt(BuddingCertusQuartzBlock.DECAY_CHANCE) == 0) {
            level.setBlockAndUpdate(pos, degradedBlock().defaultBlockState());
        }
    }
}
