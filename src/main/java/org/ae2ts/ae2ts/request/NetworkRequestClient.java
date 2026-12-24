package org.ae2ts.ae2ts.request;

import appeng.init.client.InitScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class NetworkRequestClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){
        InitScreens.<NetworkRequestMenu,NetworkRequestScreen>register(event,NetworkRequestRegistration.MENU.get(),
                NetworkRequestScreen::new,"/screens/ae2ts_network_request.json");
    }
    private NetworkRequestClient(){}
}
