package org.ae2ts.ae2ts.injector;

import appeng.api.AECapabilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class TimeInjectorRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ae2ts.MOD_ID);
    public static final DeferredBlock<TimeInjectorBlock> BLOCK = Ae2ts.BLOCKS.register("time_injector", () -> new TimeInjectorBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8F).noOcclusion().requiresCorrectToolForDrops()
                    .sound(net.minecraft.world.level.block.SoundType.METAL).lightLevel(state -> state.getValue(TimeInjectorBlock.LIT) ? 7 : 0)));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem("time_injector", BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimeInjectorBlockEntity>> ENTITY = ENTITIES.register("time_injector",
            () -> BlockEntityType.Builder.of(TimeInjectorBlockEntity::new, BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<TimeInjectorMenu>> MENU = MENUS.register("time_injector", () -> IMenuTypeExtension.create(TimeInjectorMenu::new));
    public static final DeferredHolder<RecipeType<?>, RecipeType<TimeInjectionRecipe>> RECIPE_TYPE = RECIPES.register("time_injection", () -> new RecipeType<>() {
        @Override public String toString() { return "ae2ts:time_injection"; }
    });
    public static final DeferredHolder<RecipeSerializer<?>, TimeInjectionRecipe.Serializer> SERIALIZER = SERIALIZERS.register("time_injection", TimeInjectionRecipe.Serializer::new);
    public static void register(IEventBus bus) {
        ENTITIES.register(bus); MENUS.register(bus); RECIPES.register(bus); SERIALIZERS.register(bus);
        bus.addListener(TimeInjectorRegistration::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, context) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(), (be, side) -> be.automation(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY.get(), (be, side) ->
                side == be.getBlockState().getValue(TimeInjectorBlock.FACING) || side == be.getBlockState().getValue(TimeInjectorBlock.FACING).getOpposite() ? null : be.energyBuffer());
    }
    private TimeInjectorRegistration() {}
}
