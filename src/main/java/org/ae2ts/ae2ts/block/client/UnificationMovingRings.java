package org.ae2ts.ae2ts.block.client;

import java.util.HashMap;
import java.util.Map;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationStructure;

/** The renderer replaces only the four assembled rings. The frame and core stay visible. */
@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class UnificationMovingRings {
    private static ClientLevel level;
    private static final Map<BlockPos, UnificationControllerEntity> active = new HashMap<>();
    // Section builders can read this on worker threads. Never mutate a published map.
    private static volatile Long2ObjectMap<Block> hidden = Long2ObjectMaps.emptyMap();
    private static final LongOpenHashSet dirty = new LongOpenHashSet();
    private static int retry;

    public static boolean hides(BlockPos pos, BlockState state) {
        return hidden.get(pos.asLong()) == state.getBlock();
    }

    private static void reset(ClientLevel world) {
        level = world;
        active.clear();
        hidden = Long2ObjectMaps.emptyMap();
        dirty.clear();
        retry = 0;
    }

    static void track(UnificationControllerEntity be) {
        var current = Minecraft.getInstance().level;
        if (current != level) reset(current);
        if (current == null || be.getLevel() != current || be.isRemoved() || !be.formed()) return;
        if (active.get(be.getBlockPos()) != be) {
            active.put(be.getBlockPos(), be);
            rebuild();
        }
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var current = Minecraft.getInstance().level;
        if (current != level) reset(current);
        if (level == null) return;
        if (active.entrySet().removeIf(e -> e.getValue().isRemoved() || !e.getValue().formed()
                || !level.hasChunkAt(e.getKey()) || level.getBlockEntity(e.getKey()) != e.getValue())) rebuild();
        // A section already being baked during a transition can finish with stale geometry.
        if (retry > 0 && --retry == 0) {
            refresh();
            dirty.clear();
        }
    }

    private static void rebuild() {
        var next = new Long2ObjectOpenHashMap<Block>();
        for (var origin : active.keySet()) {
            for (var ring : UnificationStructure.rings()) {
                for (var cell : ring.cells()) next.put(origin.offset(cell.pos()).asLong(), cell.block());
            }
        }
        var old = hidden;
        hidden = Long2ObjectMaps.unmodifiable(next);
        old.forEach((pos, block) -> {
            if (next.get(pos.longValue()) != block) dirty.add(SectionPos.asLong(BlockPos.of(pos)));
        });
        next.forEach((pos, block) -> {
            if (old.get(pos.longValue()) != block) dirty.add(SectionPos.asLong(BlockPos.of(pos)));
        });
        refresh();
        retry = 20;
    }

    private static void refresh() {
        var renderer = Minecraft.getInstance().levelRenderer;
        var air = Blocks.AIR.defaultBlockState();
        for (long key : dirty) {
            var center = SectionPos.of(key).origin().offset(8, 8, 8);
            if (level.hasChunkAt(center)) renderer.blockChanged(level, center, air, air, 8);
        }
    }

    private UnificationMovingRings() {}
}
