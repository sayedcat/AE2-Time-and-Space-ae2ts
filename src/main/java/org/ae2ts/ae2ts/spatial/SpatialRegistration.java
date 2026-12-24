package org.ae2ts.ae2ts.spatial;

import appeng.api.AECapabilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.*;

public final class SpatialRegistration {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<SpatialModuleBlockEntity>> MODULE=ENTITIES.register("spatial_module",()->BlockEntityType.Builder.of(SpatialModuleBlockEntity::new,
            AeUnitRegistration.SPACETIME_PATTERN.block().get(),
            AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get(),AeUnitRegistration.INSTANT_EXECUTION.block().get(),
            ProgressiveSpatialCoreRegistration.BLOCK.get()).build(null));
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredHolder<MenuType<?>,MenuType<SpatialPatternMenu>> PATTERNS=MENUS.register("spatial_patterns",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(SpatialPatternMenu::new));
    public static final DeferredHolder<MenuType<?>,MenuType<SpatialPortMenu>> PORT=MENUS.register("spatial_port",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(SpatialPortMenu::new));
    public static void register(IEventBus bus){
        ENTITIES.register(bus);MENUS.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event)->event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST,MODULE.get(),(be,ctx)->be));
    }
    private SpatialRegistration(){}
}
