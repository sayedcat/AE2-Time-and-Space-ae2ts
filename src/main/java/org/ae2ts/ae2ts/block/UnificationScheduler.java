package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;

/** Controller-based repairs use the same protected placement and refunds as the moving preview. */
public final class UnificationScheduler {
    public static boolean build(ServerPlayer player, BlockPos controller) {
        var level = player.serverLevel();
        return level.hasChunkAt(controller)
                && level.getBlockState(controller).is(UnificationSquareControllerRegistration.BLOCK.get())
                && SchedulerCatalog.build(player, SchedulerCatalog.BOND_BREAKER, Direction.NORTH, controller);
    }

    private UnificationScheduler() {}
}
