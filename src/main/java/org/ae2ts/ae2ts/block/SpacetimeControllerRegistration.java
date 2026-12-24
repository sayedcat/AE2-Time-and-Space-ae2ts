package org.ae2ts.ae2ts.block;
import org.ae2ts.ae2ts.Ae2ts;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.*;
public final class SpacetimeControllerRegistration {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,Ae2ts.MOD_ID);
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<appeng.blockentity.networking.ControllerBlockEntity>> ENTITY=TYPES.register("spacetime_controller",()->{
  var type=BlockEntityType.Builder.<appeng.blockentity.networking.ControllerBlockEntity>of(SpacetimeControllerEntity::new,Ae2ts.SPACETIME_CONTROLLER.get()).build(null);
  Ae2ts.SPACETIME_CONTROLLER.get().setBlockEntity(appeng.blockentity.networking.ControllerBlockEntity.class,type,null,(l,p,s,be)->((SpacetimeControllerEntity)be).tick());
  appeng.blockentity.AEBaseBlockEntity.registerBlockEntityItem(type,Ae2ts.SPACETIME_CONTROLLER_ITEM.get());return type;
 });
 private static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Ae2ts.MOD_ID);
 public static final DeferredHolder<net.minecraft.world.inventory.MenuType<?>,net.minecraft.world.inventory.MenuType<org.ae2ts.ae2ts.controller.ControllerDevicesMenu>> MENU=MENUS.register("spacetime_controller_devices",()->appeng.menu.implementations.MenuTypeBuilder.<org.ae2ts.ae2ts.controller.ControllerDevicesMenu,SpacetimeControllerEntity>create(org.ae2ts.ae2ts.controller.ControllerDevicesMenu::new,SpacetimeControllerEntity.class).buildUnregistered(net.minecraft.resources.ResourceLocation.parse("ae2ts:spacetime_controller_devices")));
 public static void register(net.neoforged.bus.api.IEventBus bus){TYPES.register(bus);MENUS.register(bus);bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e)->{
  e.registerBlockEntity(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,ENTITY.get(),(be,side)->be);
  e.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,ENTITY.get(),(be,side)->be.getEnergyStorage(side));
 });}
}
