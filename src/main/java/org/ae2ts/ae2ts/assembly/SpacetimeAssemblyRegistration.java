package org.ae2ts.ae2ts.assembly;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import appeng.api.AECapabilities;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeAssemblyRegistration {
    public static final String ID="spacetime_assembly_unit";
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredBlock<SpacetimeAssemblyBlock> BLOCK=Ae2ts.BLOCKS.register(ID,
            ()->new SpacetimeAssemblyBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                    .strength(3.5F,8F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<SpacetimeAssemblyBlockEntity>> ENTITY=ENTITIES.register(ID,
            ()->BlockEntityType.Builder.of(SpacetimeAssemblyBlockEntity::new,BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<SpacetimeAssemblyMenu>> MENU=MENUS.register(ID,
            ()->IMenuTypeExtension.create(SpacetimeAssemblyMenu::new));
    public static void register(IEventBus bus){ENTITIES.register(bus);MENUS.register(bus);bus.addListener(SpacetimeAssemblyRegistration::capabilities);}
    private static void capabilities(RegisterCapabilitiesEvent event){
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,ENTITY.get(),(be,side)->be.automation(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,ENTITY.get(),(be,side)->be.energyBuffer());
    }
    private SpacetimeAssemblyRegistration(){}
}
