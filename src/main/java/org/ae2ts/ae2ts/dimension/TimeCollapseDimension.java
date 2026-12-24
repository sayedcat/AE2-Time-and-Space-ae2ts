package org.ae2ts.ae2ts.dimension;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class TimeCollapseDimension {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "time_collapse_field");
    public static final ResourceKey<Level> KEY = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ID);
    public static final BlockPos FOUNDATION = new BlockPos(0, -1, 0);
    public static final double SAFE_RADIUS = 100.0;

    public static boolean isOutside(Vec3 position) {
        return position.lengthSqr() > SAFE_RADIUS * SAFE_RADIUS;
    }

    public static void prepareArrival(ServerPlayer player) {
        if (!player.level().dimension().equals(KEY)) return;
        ServerLevel level = player.serverLevel();
        TimeCollapseState state = TimeCollapseState.get(level);
        TimeCollapseFoundation.prepare(level, state);
        if (state.hasVisited(player.getUUID())) return;
        state.markVisited(player.getUUID());
        player.teleportTo(0.0, 0.0, 0.0);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) prepareArrival(player);
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) prepareArrival(player);
    }

    @SubscribeEvent
    public static void tickPlayer(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().dimension().equals(KEY)) return;
        // Also handles other mods transferring a player without the normal dimension-change event.
        prepareArrival(player);
        if (!player.isSpectator() && player.tickCount % 20 == 0 && isOutside(player.position())
                && !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                        .is(org.ae2ts.ae2ts.equipment.travel.TravelArmorRegistration.CHESTPLATE.get())) {
            player.hurt(player.damageSources().fellOutOfWorld(), 4.0F);
        }
    }

    @SubscribeEvent
    public static void checkSpawn(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getLevel().getLevel().dimension().equals(KEY)) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    @SubscribeEvent
    public static void entityAdded(EntityJoinLevelEvent event) {
        // Players, dropped blocks, projectiles and vehicles remain functional.
        // Mobs are also rejected for spawn eggs, spawners, commands and portals.
        if (!event.getLevel().isClientSide() && event.getLevel().dimension().equals(KEY)
                && event.getEntity() instanceof Mob) {
            event.setCanceled(true);
        }
    }

    private TimeCollapseDimension() {}
}
