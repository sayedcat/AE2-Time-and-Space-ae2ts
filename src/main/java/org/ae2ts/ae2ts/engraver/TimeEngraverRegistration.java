package org.ae2ts.ae2ts.engraver;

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

public final class TimeEngraverRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ae2ts.MOD_ID);
    public static final DeferredBlock<TimeEngraverBlock> BLOCK = Ae2ts.BLOCKS.register("time_engraver", () -> new TimeEngraverBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 8F).noOcclusion().requiresCorrectToolForDrops()
                    .sound(net.minecraft.world.level.block.SoundType.METAL).lightLevel(state -> state.getValue(TimeEngraverBlock.LIT) ? 7 : 0)));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem("time_engraver", BLOCK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TimeEngraverBlockEntity>> ENTITY = ENTITIES.register("time_engraver",
            () -> BlockEntityType.Builder.of(TimeEngraverBlockEntity::new, BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<TimeEngraverMenu>> MENU = MENUS.register("time_engraver", () -> IMenuTypeExtension.create(TimeEngraverMenu::new));
    public static final DeferredHolder<RecipeType<?>, RecipeType<TimeEngravingRecipe>> RECIPE_TYPE = RECIPES.register("time_engraving", () -> new RecipeType<>() {
        @Override public String toString() { return "ae2ts:time_engraving"; }
    });
    public static final DeferredHolder<RecipeSerializer<?>, TimeEngravingRecipe.Serializer> SERIALIZER = SERIALIZERS.register("time_engraving", TimeEngravingRecipe.Serializer::new);
    public static void register(IEventBus bus) {
        ENTITIES.register(bus); MENUS.register(bus); RECIPES.register(bus); SERIALIZERS.register(bus);
        bus.addListener(TimeEngraverRegistration::capabilities);
    }
    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, context) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(), (be, side) -> be.automation(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY.get(), (be, side) ->
                side == be.getBlockState().getValue(TimeEngraverBlock.FACING) ? null : be.energyBuffer());
    }
    private TimeEngraverRegistration() {}
}
