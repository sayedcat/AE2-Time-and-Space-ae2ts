package org.ae2ts.ae2ts.meinterface;

import appeng.init.client.InitScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeTechInterfaceClient {
    @SubscribeEvent public static void renderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TimeTechInterfaceRegistration.ENTITY.get(), context -> {
            var renderer = new org.ae2ts.ae2ts.vector.VectorConnectionRenderer(context);
            return new net.minecraft.client.renderer.blockentity.BlockEntityRenderer<appeng.blockentity.misc.InterfaceBlockEntity>() {
                @Override public void render(appeng.blockentity.misc.InterfaceBlockEntity host, float partial,
                        com.mojang.blaze3d.vertex.PoseStack poses, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
                    renderer.render((TimeTechInterfaceBlockEntity) host, partial, poses, buffers, light, overlay);
                }
                @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(appeng.blockentity.misc.InterfaceBlockEntity host) {
                    return renderer.getRenderBoundingBox((TimeTechInterfaceBlockEntity) host);
                }
                @Override public boolean shouldRender(appeng.blockentity.misc.InterfaceBlockEntity host, net.minecraft.world.phys.Vec3 camera) {
                    return renderer.shouldRender((TimeTechInterfaceBlockEntity) host, camera);
                }
                @Override public int getViewDistance() { return 160; }
            };
        });
    }
    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        InitScreens.register(event, TimeTechInterfaceRegistration.MENU.get(),
                TimeTechInterfaceScreen::new, "/screens/ae2ts_time_interface.json");
    }

    private TimeTechInterfaceClient() {}
}
