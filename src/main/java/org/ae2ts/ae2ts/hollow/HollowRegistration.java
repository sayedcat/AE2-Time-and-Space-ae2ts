package org.ae2ts.ae2ts.hollow;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;

public final class HollowRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> TYPES=DeferredRegister.create(Registries.RECIPE_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<HollowBlockEntity>> ENTITY=ENTITIES.register("hollow_dimension",()->BlockEntityType.Builder.of(HollowBlockEntity::new,GeometricDeconstructionCubeRegistration.BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<HollowMenu>> MENU=MENUS.register("hollow_dimension",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(HollowMenu::new));
    public static final DeferredHolder<RecipeType<?>,RecipeType<HollowRecipe>> TYPE=TYPES.register("hollow_dimension",()->new RecipeType<>(){@Override public String toString(){return "ae2ts:hollow_dimension";}});
    public static final DeferredHolder<RecipeSerializer<?>,HollowRecipe.Serializer> SERIALIZER=SERIALIZERS.register("hollow_dimension",HollowRecipe.Serializer::new);
    public static void register(IEventBus bus){ENTITIES.register(bus);MENUS.register(bus);TYPES.register(bus);SERIALIZERS.register(bus);bus.addListener(HollowRegistration::capabilities);}
    private static void capabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, ENTITY.get(),
                (be, side) -> be.unweaver().enabled() ? be.unweaver().inlet(null) : null);
    }
    private HollowRegistration(){}
}
