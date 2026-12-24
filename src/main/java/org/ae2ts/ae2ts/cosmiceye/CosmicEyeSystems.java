package org.ae2ts.ae2ts.cosmiceye;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.CosmicEyeRegistration;

public final class CosmicEyeSystems {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<CosmicEyeBlockEntity>> ENTITY=ENTITIES.register(CosmicEyeRegistration.ID,()->BlockEntityType.Builder.of(CosmicEyeBlockEntity::new,CosmicEyeRegistration.BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>,MenuType<CosmicEyeMenu>> MENU=MENUS.register(CosmicEyeRegistration.ID,()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(CosmicEyeMenu::new));
    public static void register(net.neoforged.bus.api.IEventBus bus){ENTITIES.register(bus);MENUS.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event)->event.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be));}
    private CosmicEyeSystems(){}
}
