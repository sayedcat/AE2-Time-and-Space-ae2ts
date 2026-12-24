package org.ae2ts.ae2ts.dimension.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration;

/** One-time conversion of old saved entity NBT; no legacy entity is instantiated. */
public final class LegacyTimeCollapsePortal {
    public static void schedule(ServerLevel level, CompoundTag legacy) {
        var positions=legacy.getList("Pos",Tag.TAG_DOUBLE);
        if(positions.size()!=3) return;
        BlockPos center=BlockPos.containing(positions.getDouble(0),positions.getDouble(1),positions.getDouble(2));
        CompoundTag state=legacy.copy();
        level.getServer().execute(()->{
            var existing=level.getBlockState(center);
            if(!existing.isAir() && !existing.is(LuxCrystalBlockRegistration.BLOCK.get())) return;
            level.setBlockAndUpdate(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState());
            if(level.getBlockEntity(center) instanceof TimeCollapsePortalBlockEntity field) {
                field.loadWithComponents(state,level.registryAccess());field.setChanged();
                level.sendBlockUpdated(center,field.getBlockState(),field.getBlockState(),2);
            }
        });
    }
    private LegacyTimeCollapsePortal() {}
}
