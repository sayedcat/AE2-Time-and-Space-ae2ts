package org.ae2ts.ae2ts.factory;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration;

public final class FactoryRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<FactoryBlockEntity>> ENTITY=ENTITIES.register("spacetime_factory_nucleus",()->BlockEntityType.Builder.of(FactoryBlockEntity::new,SpacetimeFactoryNucleusRegistration.BLOCK.get()).build(null));
    public static final DeferredHolder<RecipeType<?>,RecipeType<FactoryRecipe>> TYPE=TYPES.register("spacetime_factory",()->new RecipeType<>(){
        @Override public String toString(){return "ae2ts:spacetime_factory";}
    });
    public static final DeferredHolder<RecipeSerializer<?>,FactoryRecipe.Serializer> SERIALIZER=SERIALIZERS.register("spacetime_factory",FactoryRecipe.Serializer::new);
    public static void register(IEventBus bus){ENTITIES.register(bus);TYPES.register(bus);SERIALIZERS.register(bus);}
    private FactoryRegistration(){}
}
