package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.parts.IPartHost;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class CollapseInterfaceTimeProduction {
    private final TimeTechInterfaceHost host;
    private long lastTick = Long.MIN_VALUE;

    public CollapseInterfaceTimeProduction(TimeTechInterfaceHost host) { this.host = host; }

    public void tick() {
        var entity = host.getBlockEntity();
        if (entity == null || entity.isRemoved()) return;
        var level = entity.getLevel();
        if (level == null || level.isClientSide() || !CollapseRules.inside(level)
                || !level.hasChunkAt(entity.getBlockPos()) || level.getBlockEntity(entity.getBlockPos()) != entity) return;
        if (host instanceof TimeTechInterfacePart part
                && (!(entity instanceof IPartHost parts) || parts.getPart(part.getSide()) != part)) return;
        long now = level.getGameTime();
        if (lastTick == now || !host.getMainNode().isActive()) return;
        var grid = host.getMainNode().getGrid();
        if (grid == null) return;
        lastTick = now;
        var recipe=InterfaceProductionRecipes.find(host,"collapse_time",entity.getBlockState());
        if(!InterfaceProductionRecipes.due(recipe,now))return;
        // Rejected time is not stock, a return-buffer item, or an offline debt.
        grid.getStorageService().getInventory().insert(
                TimeKey.INSTANCE, recipe.amount(), Actionable.MODULATE, host.timeLogic().source());
    }
}
