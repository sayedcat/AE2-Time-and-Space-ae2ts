package org.ae2ts.ae2ts.entity.client;

import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.entity.FluixZombieRegistration;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class FluixZombieRenderer extends ZombieRenderer {
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,"textures/entity/fluix_infected_zombie.png");
    public FluixZombieRenderer(EntityRendererProvider.Context context){super(context);}
    @Override public ResourceLocation getTextureLocation(Zombie zombie){return TEXTURE;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(FluixZombieRegistration.ZOMBIE.get(),FluixZombieRenderer::new);}
    // The custom sprite already contains both shell and crystal colors.
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void eggColors(RegisterColorHandlersEvent.Item event){
        event.register((stack,layer)->0xFFFFFFFF,FluixZombieRegistration.EGG.get());
    }
}
