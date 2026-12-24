package org.ae2ts.ae2ts.request;

import appeng.api.AECapabilities;
import appeng.menu.implementations.MenuTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class NetworkRequestRegistration {
    public static final String ID="spacetime_network_access_point";
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredBlock<NetworkRequestBlock> BLOCK=Ae2ts.BLOCKS.register(ID,()->new NetworkRequestBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.5f,8f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<NetworkRequestBlockEntity>> ENTITY=ENTITIES.register(ID,
            ()->BlockEntityType.Builder.of(NetworkRequestBlockEntity::new,BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<NetworkRequestMenu>> MENU=MENUS.register(ID,
            ()->MenuTypeBuilder.<NetworkRequestMenu,NetworkRequestBlockEntity>create(NetworkRequestMenu::new,NetworkRequestBlockEntity.class)
                    .withMenuTitle(be->be.getBlockState().getBlock().getName())
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,ID)));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);MENUS.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event)->
                event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be));
        // The private request cache deliberately has no ItemHandler, Container or MEStorage capability.
    }
    private NetworkRequestRegistration(){}
}
