package org.ae2ts.ae2ts.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeLogicGateRegistration {
    public static final String ID = "spacetime_logic_gate";
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> ENTITIES =
            net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE, Ae2ts.MOD_ID);
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS =
            net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.MENU, Ae2ts.MOD_ID);
    public static final DeferredBlock<SpacetimeLogicGateBlock> BLOCK = Ae2ts.BLOCKS.register("spacetime_logic_gate",
            () -> new SpacetimeLogicGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(5.0F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM = Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity>> ENTITY = ENTITIES.register(ID,
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity::new, BLOCK.get()).build(null));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.inventory.MenuType<?>, net.minecraft.world.inventory.MenuType<org.ae2ts.ae2ts.logic.SpacetimeLogicGateMenu>> MENU = MENUS.register(ID,
            () -> appeng.menu.implementations.MenuTypeBuilder.<org.ae2ts.ae2ts.logic.SpacetimeLogicGateMenu, org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity>create(org.ae2ts.ae2ts.logic.SpacetimeLogicGateMenu::new, org.ae2ts.ae2ts.logic.SpacetimeLogicGateBlockEntity.class)
                    .withMenuTitle(be -> be.getBlockState().getBlock().getName())
                    .buildUnregistered(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, ID)));

    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (be, side) -> be));
    }
    private SpacetimeLogicGateRegistration() {}
}
