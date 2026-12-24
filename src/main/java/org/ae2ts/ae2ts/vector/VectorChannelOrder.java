package org.ae2ts.ae2ts.vector;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** World-local, persistent ordering independent of host/chunk load order. */
public final class VectorChannelOrder extends SavedData {
    private static final Factory<VectorChannelOrder> FACTORY = new Factory<>(VectorChannelOrder::new,
            (tag, registries) -> { var order = new VectorChannelOrder(); order.last = Math.max(0, tag.getLong("Last")); return order; });
    private long last;
    private static VectorChannelOrder get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "ae2ts_vector_channel_order");
    }
    public static long next(ServerLevel level) {
        var order = get(level);
        order.last = Math.incrementExact(order.last);
        order.setDirty();
        return order.last;
    }
    public static void observe(ServerLevel level, long value) {
        var order = get(level);
        if (value > order.last) { order.last = value; order.setDirty(); }
    }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("Last", last);
        return tag;
    }
}
