package org.ae2ts.ae2ts.io;

import appeng.init.client.InitScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeIOPortClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){
        InitScreens.<SpacetimeIOPortMenu,SpacetimeIOPortScreen>register(event,SpacetimeIOPortRegistration.MENU.get(),SpacetimeIOPortScreen::new,"/screens/ae2ts_spacetime_io_port.json");
    }
    private SpacetimeIOPortClient(){}
}
