package org.ae2ts.ae2ts.provider;

import appeng.api.AECapabilities;
import appeng.block.AEBaseBlockItem;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class ConjugatePatternProviderRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);

    public static final DeferredBlock<ConjugatePatternProviderBlock> BLOCK =
            Ae2ts.BLOCKS.register("conjugate_pattern_provider", ConjugatePatternProviderBlock::new);
    public static final DeferredItem<AEBaseBlockItem> ITEM = Ae2ts.ITEMS.register("conjugate_pattern_provider",
            () -> new AEBaseBlockItem(BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PatternProviderBlockEntity>> ENTITY =
            ENTITIES.register("conjugate_pattern_provider", () -> {
                var type = BlockEntityType.Builder.<PatternProviderBlockEntity>of(
                        ConjugatePatternProviderBlockEntity::new, BLOCK.get()).build(null);
                BLOCK.get().setBlockEntity(PatternProviderBlockEntity.class, type, null, null);
                AEBaseBlockEntity.registerBlockEntityItem(type, ITEM.get());
                return type;
            });
    public static final DeferredHolder<MenuType<?>, MenuType<ConjugatePatternProviderMenu>> MENU =
            MENUS.register("conjugate_pattern_provider", () -> MenuTypeBuilder
                    .<ConjugatePatternProviderMenu, ConjugatePatternProviderBlockEntity>create(
                            ConjugatePatternProviderMenu::new, ConjugatePatternProviderBlockEntity.class)
                    .withMenuTitle(ConjugatePatternProviderBlockEntity::getName)
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "conjugate_pattern_provider")));

    public static final DeferredBlock<ConjugatePatternProviderBlock> EXTENDED_BLOCK =
            Ae2ts.BLOCKS.register("extended_conjugate_pattern_provider", ConjugatePatternProviderBlock::new);
    public static final DeferredItem<AEBaseBlockItem> EXTENDED_ITEM = Ae2ts.ITEMS.register(
            "extended_conjugate_pattern_provider", () -> new AEBaseBlockItem(EXTENDED_BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PatternProviderBlockEntity>> EXTENDED_ENTITY =
            ENTITIES.register("extended_conjugate_pattern_provider", () -> {
                var type = BlockEntityType.Builder.<PatternProviderBlockEntity>of(
                        ExtendedConjugatePatternProviderBlockEntity::new, EXTENDED_BLOCK.get()).build(null);
                EXTENDED_BLOCK.get().setBlockEntity(PatternProviderBlockEntity.class, type, null, null);
                AEBaseBlockEntity.registerBlockEntityItem(type, EXTENDED_ITEM.get());
                return type;
            });
    public static final DeferredHolder<MenuType<?>, MenuType<ExtendedConjugatePatternProviderMenu>> EXTENDED_MENU =
            MENUS.register("extended_conjugate_pattern_provider", () -> MenuTypeBuilder
                    .<ExtendedConjugatePatternProviderMenu, ExtendedConjugatePatternProviderBlockEntity>create(
                            ExtendedConjugatePatternProviderMenu::new, ExtendedConjugatePatternProviderBlockEntity.class)
                    .withMenuTitle(ExtendedConjugatePatternProviderBlockEntity::getName)
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,
                            "extended_conjugate_pattern_provider")));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(ConjugatePatternProviderRegistration::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, side) -> be);
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                ENTITY.get(), (be, side) -> reverseInput(be));
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                EXTENDED_ENTITY.get(), (be, side) -> reverseInput(be));
        // AE2 adapts its generic return inventory for both item and fluid automation.
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, ENTITY.get(),
                (be, side) -> ((ConjugatePatternProviderLogic)be.getLogic()).refreshFactoryMode()?null:be.getLogic().getReturnInv());
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, EXTENDED_ENTITY.get(), (be, side) -> be);
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, EXTENDED_ENTITY.get(),
                (be, side) -> ((ConjugatePatternProviderLogic)be.getLogic()).refreshFactoryMode()?null:be.getLogic().getReturnInv());
    }

    private static net.neoforged.neoforge.items.IItemHandler reverseInput(PatternProviderBlockEntity provider) {
        var cube = org.ae2ts.ae2ts.hollow.HollowStructure.owner(provider);
        return cube != null && cube.unweaver().enabled() ? cube.unweaver().inlet(provider) : null;
    }

    private ConjugatePatternProviderRegistration() {}
}
