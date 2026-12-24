package org.ae2ts.ae2ts.machine;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class BatchRegistration {
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,"ae2ts");
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,"ae2ts");
    public static final DeferredHolder<RecipeType<?>,RecipeType<BatchRecipe>> TYPE=TYPES.register("batch",()->new RecipeType<>(){});
    public static final DeferredHolder<RecipeSerializer<?>,BatchRecipe.Serializer> SERIALIZER=SERIALIZERS.register("batch",BatchRecipe.Serializer::new);
    public static void register(IEventBus bus){TYPES.register(bus);SERIALIZERS.register(bus);}
    private BatchRegistration(){}
}
