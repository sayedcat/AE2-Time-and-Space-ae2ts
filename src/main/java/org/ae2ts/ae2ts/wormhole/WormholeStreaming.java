package org.ae2ts.ae2ts.wormhole;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Opening;

/** Optional Immersive Portals API. Only the server decides which linked chunks a player can watch. */
final class WormholeStreaming {
    private record Api(Constructor<?> loader, Method add, Method remove, Method teleport) {
        static Api find() {
            if (!ModList.get().isLoaded("immersive_portals_core")) return null;
            try {
                var portal = Class.forName("qouteall.imm_ptl.core.api.PortalAPI");
                var loader = Class.forName("qouteall.imm_ptl.core.chunk_loading.ChunkLoader");
                return new Api(loader.getConstructor(ResourceKey.class, int.class, int.class, int.class),
                        portal.getMethod("addChunkLoaderForPlayer", ServerPlayer.class, loader),
                        portal.getMethod("removeChunkLoaderForPlayer", ServerPlayer.class, loader),
                        portal.getMethod("teleportEntity", Entity.class, ServerLevel.class, Vec3.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                LogUtils.getLogger().warn("Wormholes will use terrain snapshots", e);
                return null;
            }
        }
    }
    private static final Api API = Api.find();
    private final Map<GlobalPos, Object> tickets = new HashMap<>();
    private boolean failed;

    void update(ServerPlayer player, List<Opening> ordered) {
        if (API == null) return;
        // Keep these across ticks, and share a loader when two exits occupy the same chunk.
        var desired = ordered.stream().filter(m -> m.to() != null && !failed
                        && m.at().pos().getCenter().distanceToSqr(player.getEyePosition()) <= 28*28
                        && player.server.getLevel(m.to().dimension()) != null)
                .limit(2).map(m -> key(m.to())).distinct().toList();
        tickets.entrySet().removeIf(entry -> {
            if (desired.contains(entry.getKey())) return false;
            try {
                API.remove.invoke(null, player, entry.getValue());
            } catch (ReflectiveOperationException | LinkageError e) {
                LogUtils.getLogger().warn("Cannot release wormhole chunk loader", e);
            }
            return true;
        });
        for (var at : desired) {
            if (tickets.containsKey(at)) continue;
            try {
                var chunk = new ChunkPos(at.pos());
                var loader = API.loader.newInstance(at.dimension(),chunk.x,chunk.z,4);
                API.add.invoke(null, player, loader);
                tickets.put(at, loader);
            } catch (ReflectiveOperationException | LinkageError e) {
                failed = true;
                LogUtils.getLogger().warn("Cannot subscribe to wormhole exit, using terrain snapshots",e);
                break;
            }
        }
    }

    private static GlobalPos key(GlobalPos at) {
        return GlobalPos.of(at.dimension(), new ChunkPos(at.pos()).getWorldPosition());
    }

    private boolean watching(GlobalPos at) {
        return !failed && !tickets.isEmpty() && tickets.containsKey(key(at));
    }

    /** The destination has already passed the normal landing, support and collision checks. */
    boolean transfer(ServerPlayer player, GlobalPos exit, ServerLevel target, Vec3 feet) {
        if (!watching(exit)) return false;
        if (player.level() != target && !CommonHooks.onTravelToDimension(player,target.dimension())) return true;
        try {
            API.teleport.invoke(null, player, target, feet);
        } catch (ReflectiveOperationException | LinkageError e) {
            // Never repeat a teleport after an API error: it may have already moved the player.
            failed = true;
            LogUtils.getLogger().warn("Immersive Portals could not finish a wormhole transfer",e);
        }
        return true;
    }
}
