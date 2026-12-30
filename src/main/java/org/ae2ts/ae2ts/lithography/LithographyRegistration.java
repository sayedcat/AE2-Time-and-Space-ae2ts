package org.ae2ts.ae2ts.lithography;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import org.ae2ts.ae2ts.Ae2ts;

public final class LithographyRegistration {
 private static final DeferredRegister<BlockEntityType<?>> ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,"ae2ts");
 private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,"ae2ts");
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<LithographyInputEntity>> ENTITY=ENTITIES.register("lithography_input",()->BlockEntityType.Builder.of(LithographyInputEntity::new,Ae2ts.SHIMMERING_BLOCK.get()).build(null));
 public static final DeferredHolder<MenuType<?>,MenuType<LithographyMenu>> MENU=MENUS.register("lithography",()->net.neoforged.neoforge.common.extensions.IMenuTypeExtension.create(LithographyMenu::new));
 public static void register(IEventBus bus){ENTITIES.register(bus);MENUS.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,ENTITY.get(),(be,side)->be.input()));}
 private LithographyRegistration(){}
}
