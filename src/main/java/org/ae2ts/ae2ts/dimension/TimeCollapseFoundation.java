package org.ae2ts.ae2ts.dimension;

import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.block.FieldFoundationRegistration;

public final class TimeCollapseFoundation {
    public static final int VERSION = 2;
    public static final BlockPos CORE = TimeCollapseDimension.FOUNDATION.below();

    public static void prepare(ServerLevel level, TimeCollapseState state) {
        if (state.foundationVersion() >= VERSION) return;

        boolean legacy = state.hasFoundation();
        // A removed or replaced legacy mother is a player edit, not an invitation to regenerate.
        boolean canPlace = !legacy || level.getBlockState(TimeCollapseDimension.FOUNDATION)
                .is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block());
        for (BlockPos pos : BlockPos.betweenClosed(CORE.offset(-1, -1, -1), CORE.offset(1, 1, 1))) {
            if (!level.isEmptyBlock(pos) && !(legacy && pos.equals(TimeCollapseDimension.FOUNDATION)
                    && level.getBlockState(pos).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()))) {
                canPlace = false;
            }
        }
        // Preflight the entire volume so player builds are never partially overwritten.
        if (canPlace) {
            for (BlockPos pos : BlockPos.betweenClosed(CORE.offset(-1, -1, -1), CORE.offset(1, 1, 1))) {
                level.setBlockAndUpdate(pos, (pos.equals(CORE)
                        ? FieldFoundationRegistration.BLACK_HOLE_NUCLEON
                        : FieldFoundationRegistration.FIELD_SHELL).get().defaultBlockState());
            }
        }
        // Record even a skipped migration: later mining must not trigger a delayed replacement.
        state.markFoundation();
    }

    private TimeCollapseFoundation() {}
}
