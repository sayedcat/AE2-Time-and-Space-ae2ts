package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class GravitySlingshotClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GravitySlingshotRegistration.BLACK_HOLE.get(),GravityBlackHoleRenderer::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {event.enqueueWork(()->{
        ItemProperties.register(GravitySlingshotRegistration.ITEM.get(),ResourceLocation.withDefaultNamespace("pull"),
                (stack,level,entity,seed)->entity!=null && entity.getUseItem()==stack?(stack.getUseDuration(entity)-entity.getUseItemRemainingTicks())/20F:0);
        ItemProperties.register(GravitySlingshotRegistration.ITEM.get(),ResourceLocation.withDefaultNamespace("pulling"),
                (stack,level,entity,seed)->entity!=null && entity.isUsingItem() && entity.getUseItem()==stack?1:0);
    });}
    private GravitySlingshotClient() {}
}
