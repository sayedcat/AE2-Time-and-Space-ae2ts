package org.ae2ts.ae2ts.wormhole;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/** One record for both ends, even if the other dimension is unloaded. No surrogate terrain blocks. */
public final class WormholeData extends SavedData {
    private static final Factory<WormholeData> FACTORY = new Factory<>(WormholeData::new, WormholeData::load);
    public static final double RADIUS = 1.5;
    public record Link(UUID id, UUID owner, GlobalPos first, GlobalPos second) {
        public GlobalPos other(GlobalPos at) { return first.equals(at) ? second : first; }
    }
    public record Mouth(Link link, GlobalPos at) {
        public GlobalPos to() { return link.other(at); }
        public Vec3 center() { return at.pos().getCenter(); }
    }

    private final Map<UUID, Link> links = new HashMap<>();
    private final Map<ResourceKey<Level>, Map<Long, List<Mouth>>> index = new HashMap<>();
    private long revision;
    final WormholeTravel travel = new WormholeTravel();
    final WormholeInteraction interaction = new WormholeInteraction();

    public static WormholeData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ae2ts_wormholes");
    }

    public Link find(UUID id) { return links.get(id); }
    public boolean isEmpty() { return links.isEmpty(); }
    long revision() { return revision; }

    private void index(Link link, GlobalPos at, boolean add) {
        if (at == null) return;
        var map = index.computeIfAbsent(at.dimension(), k -> new HashMap<>());
        long chunk = ChunkPos.asLong(at.pos());
        var mouths = map.computeIfAbsent(chunk, k -> new ArrayList<>());
        if (add) mouths.add(new Mouth(link, at));
        else {
            mouths.removeIf(m -> m.link().id().equals(link.id()) && m.at().equals(at));
            if (mouths.isEmpty()) map.remove(chunk);
            if (map.isEmpty()) index.remove(at.dimension());
        }
    }

    private void insert(Link link) {
        links.put(link.id(), link);
        index(link, link.first(), true);
        index(link, link.second(), true);
        revision++;
    }

    public void remove(Link link) {
        if (!links.remove(link.id(), link)) return;
        index(link, link.first(), false);
        index(link, link.second(), false);
        revision++;
        travel.invalidate(link);
        setDirty();
    }

    Link place(UUID owner, Link pending, GlobalPos at) {
        if (pending != null && (!owner.equals(pending.owner()) || pending.second() != null
                || !pending.equals(links.get(pending.id())))) throw new IllegalArgumentException("Not an open endpoint");
        Link link;
        if (pending == null) link = new Link(UUID.randomUUID(), owner, at, null);
        else {
            remove(pending);
            link = new Link(pending.id(), owner, pending.first(), at);
        }
        insert(link);
        setDirty();
        return link;
    }

    public List<Mouth> nearby(ResourceKey<Level> level, Vec3 point, double radius) {
        var map = index.get(level);
        if (map == null || map.isEmpty()) return List.of();
        List<Mouth> result = new ArrayList<>();
        for (int x = (int)Math.floor(point.x - radius) >> 4; x <= (int)Math.floor(point.x + radius) >> 4; x++) {
            for (int z = (int)Math.floor(point.z - radius) >> 4; z <= (int)Math.floor(point.z + radius) >> 4; z++) {
                var section = map.get(ChunkPos.asLong(x, z));
                if (section != null) for (Mouth m : section)
                    if (m.center().distanceToSqr(point) <= radius * radius) result.add(m);
            }
        }
        result.sort(Comparator.comparingDouble(m -> m.center().distanceToSqr(point)));
        return result;
    }

    private static void write(CompoundTag nbt, String name, GlobalPos pos) {
        nbt.putString(name, pos.dimension().location().toString());
        nbt.putLong(name + "Pos", pos.pos().asLong());
    }

    private static GlobalPos read(CompoundTag nbt, String name) {
        if (!nbt.contains(name, Tag.TAG_STRING) || !nbt.contains(name + "Pos", Tag.TAG_LONG)) return null;
        var key = ResourceLocation.tryParse(nbt.getString(name));
        var pos = BlockPos.of(nbt.getLong(name + "Pos"));
        if (key == null || key.getPath().isEmpty() || !Level.isInSpawnableBounds(pos)) return null;
        return GlobalPos.of(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, key), pos);
    }

    boolean overlaps(GlobalPos at) {
        return !nearby(at.dimension(), at.pos().getCenter(), 2 * RADIUS).isEmpty();
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (var link : links.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", link.id());
            entry.putUUID("Owner", link.owner());
            write(entry, "A", link.first());
            if (link.second() != null) write(entry, "B", link.second());
            list.add(entry);
        }
        tag.put("Links", list);
        return tag;
    }

    public static WormholeData load(CompoundTag tag, HolderLookup.Provider registries) {
        WormholeData data = new WormholeData();
        var entries = tag.getList("Links", Tag.TAG_COMPOUND);
        for (Tag entry : entries) {
            var n = (CompoundTag)entry;
            if (!n.hasUUID("Id") || !n.hasUUID("Owner") || data.links.containsKey(n.getUUID("Id"))) continue;
            GlobalPos a = read(n, "A"), b = read(n, "B");
            // A genuine pending link has neither B field. Never turn a broken pair into a new pending end.
            if (a == null || data.overlaps(a)) continue;
            if (n.contains("B") || n.contains("BPos")) {
                if (b == null || data.overlaps(b) || (a.dimension().equals(b.dimension())
                        && a.pos().distSqr(b.pos()) <= 4 * RADIUS * RADIUS)) continue;
            }
            data.insert(new Link(n.getUUID("Id"), n.getUUID("Owner"), a, b));
        }
        if (entries.size() != data.links.size()) com.mojang.logging.LogUtils.getLogger().warn(
                "Skipped {} malformed or conflicting wormhole records", entries.size() - data.links.size());
        return data;
    }
}
