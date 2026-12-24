package org.ae2ts.ae2ts.neural;

import appeng.api.AECapabilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class SympatheticRegistration {
    public static final String ID="me_sympathetic_unit";
    public static final DeferredBlock<SympatheticBlock> BLOCK=Ae2ts.BLOCKS.register(ID,()->new SympatheticBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(3.5f,8f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ITEM=Ae2ts.ITEMS.registerSimpleBlockItem(BLOCK);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<SympatheticBlockEntity>> ENTITY=ENTITIES.register(ID,
            ()->BlockEntityType.Builder.of(SympatheticBlockEntity::new,BLOCK.get()).build(null));
    public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<SympatheticMenu>> MENU=MENUS.register(ID,
            ()->appeng.menu.implementations.MenuTypeBuilder.<SympatheticMenu,SympatheticBlockEntity>create(SympatheticMenu::new,SympatheticBlockEntity.class)
                    .withMenuTitle(be->be.getBlockState().getBlock().getName())
                    .buildUnregistered(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,ID)));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);MENUS.register(bus);bus.addListener(SympatheticNetwork::register);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event)->
                event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be));
    }
    private SympatheticRegistration(){}
}
