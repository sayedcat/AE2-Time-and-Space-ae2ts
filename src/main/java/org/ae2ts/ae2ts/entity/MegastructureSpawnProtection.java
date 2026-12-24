package org.ae2ts.ae2ts.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

@EventBusSubscriber(modid="ae2ts")
public final class MegastructureSpawnProtection {
    public static boolean blocked(Level level,BlockPos pos,EntityType<?> type,MobSpawnType reason){
        if(type.getCategory()!=MobCategory.MONSTER||reason==MobSpawnType.COMMAND||reason==MobSpawnType.SPAWN_EGG
                ||reason==MobSpawnType.CONVERSION||reason==MobSpawnType.BREEDING)return false;
        return org.ae2ts.ae2ts.worldgen.EdenSanctuary.contains(level,pos,16)
                ||org.ae2ts.ae2ts.hollow.HollowInvalidation.preventsMonsterSpawn(level,pos)
                ||org.ae2ts.ae2ts.cosmiceye.CosmicEyeInvalidation.preventsMonsterSpawn(level,pos)
                ||org.ae2ts.ae2ts.spatial.SpatialInvalidation.preventsMonsterSpawn(level,pos)
                ||org.ae2ts.ae2ts.block.TimeArrayImmediateInvalidation.preventsMonsterSpawn(level,pos);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void placement(MobSpawnEvent.SpawnPlacementCheck event){
        if(blocked(event.getLevel().getLevel(),event.getPos(),event.getEntityType(),event.getSpawnType()))
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void position(MobSpawnEvent.PositionCheck event){
        if(blocked(event.getLevel().getLevel(),BlockPos.containing(event.getX(),event.getY(),event.getZ()),event.getEntity().getType(),event.getSpawnType()))
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }
    private MegastructureSpawnProtection(){}
}
