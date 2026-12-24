package org.ae2ts.ae2ts.transform;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeTransformRegistration {
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ae2ts.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Ae2ts.MOD_ID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<TimeTransformRecipe>> TYPE = TYPES.register("transform", () -> new RecipeType<>() {
        @Override public String toString() { return "ae2ts:transform"; }
    });
    public static final DeferredHolder<RecipeSerializer<?>, TimeTransformRecipe.Serializer> SERIALIZER = SERIALIZERS.register("transform", TimeTransformRecipe.Serializer::new);
    public static final DeferredHolder<EntityType<?>, EntityType<TimeCrystalDisplay>> DISPLAY = ENTITIES.register("time_crystal_display",
            () -> EntityType.Builder.<TimeCrystalDisplay>of(TimeCrystalDisplay::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(20).build("ae2ts:time_crystal_display"));

    private TimeTransformRegistration() {}
    public static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); ENTITIES.register(bus); }
}
