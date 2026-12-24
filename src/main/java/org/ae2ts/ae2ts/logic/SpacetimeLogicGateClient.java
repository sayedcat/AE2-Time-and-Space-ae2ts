package org.ae2ts.ae2ts.logic;

import appeng.init.client.InitScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.SpacetimeLogicGateRegistration;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class SpacetimeLogicGateClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        InitScreens.<SpacetimeLogicGateMenu, SpacetimeLogicGateScreen>register(event, SpacetimeLogicGateRegistration.MENU.get(),
                SpacetimeLogicGateScreen::new, "/screens/ae2ts_logic_gate.json");
    }
    private SpacetimeLogicGateClient() {}
}
