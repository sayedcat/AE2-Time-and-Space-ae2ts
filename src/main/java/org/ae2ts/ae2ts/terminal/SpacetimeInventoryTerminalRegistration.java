package org.ae2ts.ae2ts.terminal;

import appeng.items.parts.PartItem;
import appeng.menu.implementations.MenuTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.ae2ts.ae2ts.Ae2ts;

public final class SpacetimeInventoryTerminalRegistration {
    public static final String ID = "spacetime_inventory_management_terminal";
    public static final DeferredItem<PartItem<SpacetimeInventoryTerminalPart>> ITEM = Ae2ts.ITEMS.register(ID,
            () -> new PartItem<>(new Item.Properties(), SpacetimeInventoryTerminalPart.class,
                    SpacetimeInventoryTerminalPart::new));
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Ae2ts.MOD_ID);
    public static final DeferredHolder<MenuType<?>, MenuType<SpacetimeInventoryMenu>> MENU = MENUS.register(ID,
            () -> MenuTypeBuilder.<SpacetimeInventoryMenu, SpacetimeInventoryTerminalPart>create(SpacetimeInventoryMenu::new, SpacetimeInventoryTerminalPart.class)
                    .withMenuTitle(host -> host.getMainMenuIcon().getHoverName())
                    .buildUnregistered(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, ID)));

    public static void register(IEventBus bus) {
        MENUS.register(bus);
        bus.addListener(TerminalFlowLocatorNetwork::register);
        appeng.api.parts.PartModels.registerModels(SpacetimeInventoryTerminalPart.BASE,
                SpacetimeInventoryTerminalPart.ON, SpacetimeInventoryTerminalPart.OFF, SpacetimeInventoryTerminalPart.MARKED);
    }

    private SpacetimeInventoryTerminalRegistration() {}
}
