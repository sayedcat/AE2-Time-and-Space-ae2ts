package org.ae2ts.ae2ts.io;

import appeng.api.AECapabilities;
import appeng.api.upgrades.Upgrades;
import appeng.block.AEBaseBlockItem;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.storage.IOPortBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.menu.implementations.MenuTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeIOPortRegistration {
    public static final String ID="spacetime_io_port";
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredBlock<SpacetimeIOPortBlock> BLOCK=Ae2ts.BLOCKS.register(ID,SpacetimeIOPortBlock::new);
    public static final DeferredItem<AEBaseBlockItem> ITEM=Ae2ts.ITEMS.register(ID,()->new AEBaseBlockItem(BLOCK.get(),new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<IOPortBlockEntity>> ENTITY=ENTITIES.register(ID,()->{
        var type=BlockEntityType.Builder.<IOPortBlockEntity>of(SpacetimeIOPortBlockEntity::new,BLOCK.get()).build(null);
        BLOCK.get().setBlockEntity(IOPortBlockEntity.class,type,null,null);
        AEBaseBlockEntity.registerBlockEntityItem(type,ITEM.get());
        return type;
    });
    public static final DeferredHolder<MenuType<?>,MenuType<SpacetimeIOPortMenu>> MENU=MENUS.register(ID,()->MenuTypeBuilder
            .<SpacetimeIOPortMenu,SpacetimeIOPortBlockEntity>create(SpacetimeIOPortMenu::new,SpacetimeIOPortBlockEntity.class)
            .withMenuTitle(be->be.getBlockState().getBlock().getName())
            .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,ID)));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);MENUS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event)->{
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,ENTITY.get(),(be,side)->be.getExposedItemHandler(side));
        });
        bus.addListener((FMLCommonSetupEvent event)->event.enqueueWork(()->{
            Upgrades.add(AEItems.SPEED_CARD,ITEM.get(),4);
            Upgrades.add(AEItems.REDSTONE_CARD,ITEM.get(),1);
        }));
    }
    private SpacetimeIOPortRegistration(){}
}
