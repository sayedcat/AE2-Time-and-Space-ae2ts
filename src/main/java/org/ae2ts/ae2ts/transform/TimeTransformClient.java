package org.ae2ts.ae2ts.transform;

import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeTransformClient {
    private TimeTransformClient() {}
    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(TimeTransformRegistration.DISPLAY.get(), ItemFrameRenderer::new);
    }
}
