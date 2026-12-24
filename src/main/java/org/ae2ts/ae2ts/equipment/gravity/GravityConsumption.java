package org.ae2ts.ae2ts.equipment.gravity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration;

@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class GravityConsumption {
    private static final ThreadLocal<Integer> DEPTH=ThreadLocal.withInitial(()->0);
    private static final ThreadLocal<Set<UUID>> PLAYERS=ThreadLocal.withInitial(HashSet::new);
    public static boolean suppressPlayerLoot(LivingEntity entity) { return PLAYERS.get().contains(entity.getUUID()); }
    @SubscribeEvent public static void preventSpawnedDrops(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && DEPTH.get()>0
                && (event.getEntity() instanceof ItemEntity || event.getEntity() instanceof ExperienceOrb)) event.setCanceled(true);
    }
    public static void swallow(ServerLevel level,ServerPlayer shooter,Vec3 center,double radius) {
        DEPTH.set(DEPTH.get()+1);
        try {
            var bounds=new AABB(center,center).inflate(radius);
            for (BlockPos mutable:BlockPos.betweenClosed(BlockPos.containing(bounds.minX,bounds.minY,bounds.minZ),
                    BlockPos.containing(bounds.maxX,bounds.maxY,bounds.maxZ))) {
                BlockPos pos=mutable.immutable();
                if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || Vec3.atCenterOf(pos).distanceToSqr(center)>radius*radius) continue;
                var state=level.getBlockState(pos);
                if (state.isAir() || state.is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get())
                        || state.is(LuxCrystalBlockRegistration.BLOCK.get()) || !level.mayInteract(shooter,pos)) continue;
                if (net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,pos,state,shooter)).isCanceled()) continue;
                if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
                level.removeBlock(pos,false);
            }
            for (Entity target:level.getEntitiesOfClass(Entity.class,bounds,e->e.isAlive() && !e.isSpectator())) {
                if (target.getBoundingBox().distanceToSqr(center)>radius*radius) continue;
                if (target instanceof ServerPlayer victim) {
                    // Players must use native death/respawn, never discard their network entity.
                    PLAYERS.get().add(victim.getUUID());
                    try {
                        if (!level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) victim.getInventory().clearContent();
                        victim.stopRiding();
                        victim.setHealth(0);
                        victim.die(level.damageSources().fellOutOfWorld());
                    } finally { PLAYERS.get().remove(victim.getUUID()); }
                } else if (target instanceof LivingEntity || target instanceof ItemEntity || target instanceof ExperienceOrb) {
                    target.discard(); // No death callbacks, loot tables, equipment or experience spawns.
                }
            }
        } finally {
            int remaining=DEPTH.get()-1;
            if(remaining==0) DEPTH.remove(); else DEPTH.set(remaining);
        }
    }
    private GravityConsumption() {}
}
