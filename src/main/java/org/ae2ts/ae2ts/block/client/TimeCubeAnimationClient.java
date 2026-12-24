package org.ae2ts.ae2ts.block.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.AccessPortRegistration;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimeCubeAnimationClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AccessPortRegistration.ENTITY.get(),TimeCubeAnimationRenderer::new);
    }
    private TimeCubeAnimationClient() { }
}
