package org.ae2ts.ae2ts.terminal;

import appeng.init.client.InitScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class SpacetimeInventoryTerminalClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        InitScreens.<SpacetimeInventoryMenu, SpacetimeInventoryScreen>register(event,
                SpacetimeInventoryTerminalRegistration.MENU.get(), SpacetimeInventoryScreen::new,
                "/screens/terminals/ae2ts_spacetime_inventory.json");
    }

    private SpacetimeInventoryTerminalClient() {}
}
