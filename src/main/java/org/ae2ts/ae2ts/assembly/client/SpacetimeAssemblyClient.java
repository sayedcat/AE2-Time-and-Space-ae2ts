package org.ae2ts.ae2ts.assembly.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeAssemblyClient {
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){
        event.register(SpacetimeAssemblyRegistration.MENU.get(),SpacetimeAssemblyScreen::new);
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerBlockEntityRenderer(SpacetimeAssemblyRegistration.ENTITY.get(),SpacetimeAssemblyRenderer::new);
    }
    private SpacetimeAssemblyClient(){}
}
