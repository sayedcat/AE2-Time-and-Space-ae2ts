package org.ae2ts.ae2ts.dimension;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Realm-local persistent state, including arrival history across deaths and server restarts. */
public final class TimeCollapseState extends SavedData {
    public static final Factory<TimeCollapseState> FACTORY = new Factory<>(TimeCollapseState::new, TimeCollapseState::load);
    private final Set<UUID> visitors = new HashSet<>();
    private boolean foundation;
    private int foundationVersion;

    public static TimeCollapseState get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "ae2ts_time_collapse");
    }

    public boolean hasVisited(UUID uuid) { return visitors.contains(uuid); }
    public boolean hasFoundation() { return foundation; }
    public int foundationVersion() { return foundationVersion; }
    public void markFoundation() {
        foundation = true;
        foundationVersion = TimeCollapseFoundation.VERSION;
        setDirty();
    }
    public void markVisited(UUID uuid) { if (visitors.add(uuid)) setDirty(); }

    public static TimeCollapseState load(CompoundTag tag, HolderLookup.Provider registries) {
        TimeCollapseState state = new TimeCollapseState();
        state.foundation = tag.getBoolean("FoundationCreated");
        state.foundationVersion = tag.contains("FoundationVersion", Tag.TAG_INT)
                ? tag.getInt("FoundationVersion") : (state.foundation ? 1 : 0);
        ListTag list = tag.getList("Visitors", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try { state.visitors.add(UUID.fromString(list.getString(i))); }
            catch (IllegalArgumentException ignored) { /* Ignore malformed visitor entries. */ }
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("FoundationCreated", foundation);
        tag.putInt("FoundationVersion", foundationVersion);
        ListTag list = new ListTag();
        visitors.stream().sorted().forEach(uuid -> list.add(StringTag.valueOf(uuid.toString())));
        tag.put("Visitors", list);
        return tag;
    }
}
