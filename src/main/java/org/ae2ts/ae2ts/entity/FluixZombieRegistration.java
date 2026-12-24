package org.ae2ts.ae2ts.entity;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class FluixZombieRegistration {
    public static final String ID="fluix_infected_zombie";
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(Ae2ts.MOD_ID);
    private static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOMES=DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS,Ae2ts.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<FluixInfectedZombie>> ZOMBIE=ENTITIES.register(ID,
            ()->EntityType.Builder.of(FluixInfectedZombie::new,MobCategory.MONSTER).sized(.6F,1.95F).eyeHeight(1.74F)
                    .passengerAttachments(2.0125F).ridingOffset(-.7F).clientTrackingRange(8).build(Ae2ts.MOD_ID+":"+ID));
    public static final DeferredItem<DeferredSpawnEggItem> EGG=ITEMS.register(ID+"_spawn_egg",
            ()->new DeferredSpawnEggItem(ZOMBIE,0x61755A,0xAD96CE,new Item.Properties()));
    public static final DeferredHolder<MapCodec<? extends BiomeModifier>,MapCodec<FluixZombieSpawns>> SPAWNS=BIOMES.register("fluix_zombie_spawns",()->MapCodec.unit(FluixZombieSpawns.INSTANCE));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);ITEMS.register(bus);BIOMES.register(bus);
        bus.addListener(FluixZombieRegistration::attributes);bus.addListener(FluixZombieRegistration::placements);
    }
    private static void attributes(EntityAttributeCreationEvent event){event.put(ZOMBIE.get(),Zombie.createAttributes().build());}
    private static void placements(RegisterSpawnPlacementsEvent event){
        event.register(ZOMBIE.get(),SpawnPlacements.getPlacementType(EntityType.ZOMBIE),SpawnPlacements.getHeightmapType(EntityType.ZOMBIE),
                (type,level,reason,pos,random)->SpawnPlacements.checkSpawnRules(EntityType.ZOMBIE,level,reason,pos,random),RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    private FluixZombieRegistration(){}
}
