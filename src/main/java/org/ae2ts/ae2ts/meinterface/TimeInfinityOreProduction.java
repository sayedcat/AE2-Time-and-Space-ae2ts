package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import java.util.Collection;
import java.util.LinkedHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class TimeInfinityOreProduction {
    public static final long TIME_THRESHOLD_MB = (long) Integer.MAX_VALUE * 1000;
    private final TimeTechInterfacePart host;
    private long lastAttempt = Long.MIN_VALUE;

    public TimeInfinityOreProduction(TimeTechInterfacePart host) { this.host = host; }
    public void clear() { lastAttempt = Long.MIN_VALUE; }

    public boolean grounded() {
        if (host.getSide() != Direction.DOWN || !(host.getLevel() instanceof ServerLevel level)) return false;
        BlockPos target = host.adjacentPort().target();
        if (target.getY() < level.getMinBuildHeight() || target.getY() >= level.getMaxBuildHeight()
                || !level.hasChunkAt(target)) return false;
        var cursor = new BlockPos.MutableBlockPos(target.getX(), target.getY(), target.getZ());
        for (int y = target.getY(); y >= level.getMinBuildHeight(); y--) {
            cursor.setY(y);
            var state = level.getBlockState(cursor);
            if (state.isAir() || !Block.isShapeFullBlock(state.getCollisionShape(level, cursor))) return false;
        }
        return true;
    }

    public void tick() {
        if (!host.infinityMode() || !(host.getLevel() instanceof ServerLevel level)
                || !host.getMainNode().isActive()) return;
        long now = level.getGameTime();
        var recipe=InterfaceProductionRecipes.find(host,"ores",level.getBlockState(host.adjacentPort().target()));
        if (!InterfaceProductionRecipes.due(recipe,now) || lastAttempt == now) return;
        lastAttempt = now;
        // Attached spawners and mother rocks use their own products without grounding.
        if (host.attachedProduction().hasTarget() || !grounded()) return;
        replenish(recipe.products(TimeDimensionOres.ores(level)));
    }

    public boolean eligible() {
        return eligible(host);
    }

    public static boolean eligible(TimeTechInterfaceHost host) {
        if (!host.infinityMode() || !(host.getBlockEntity().getLevel() instanceof ServerLevel)
                || !host.getMainNode().isActive()) return false;
        var grid = host.timeLogic().grid();
        if (grid == null) return false;
        var storage = grid.getStorageService().getInventory();
        var source = host.timeLogic().source();
        // Strictly greater than Integer.MAX_VALUE B; simulation never consumes real time.
        return storage.extract(TimeKey.INSTANCE, TIME_THRESHOLD_MB + 1, Actionable.SIMULATE, source)
                > TIME_THRESHOLD_MB;
    }

    public boolean replenish(Collection<AEItemKey> products) {
        return replenish(host, products);
    }

    public static boolean replenish(TimeTechInterfaceHost host, Collection<AEItemKey> products) {
        if (products.isEmpty() || !eligible(host)) return false;
        var storage = host.timeLogic().grid().getStorageService().getInventory();
        var source = host.timeLogic().source();
        // Use a fresh inventory, not AE's once-per-tick cache: other interfaces may just have inserted.
        var present = storage.getAvailableStacks();
        boolean accepted = false;
        for (var key : new LinkedHashSet<>(products)) {
            long count = present.get(key);
            // Negative legacy/third-party overflow is treated as full, never as free room.
            if (count < 0 || count == Long.MAX_VALUE) continue;
            long room = Long.MAX_VALUE - count;
            if (storage.insert(key, room, Actionable.MODULATE, source) > 0) accepted = true;
        }
        // Rejected resources are not materialized, buffered, dropped or accumulated as debt.
        return accepted;
    }
}
