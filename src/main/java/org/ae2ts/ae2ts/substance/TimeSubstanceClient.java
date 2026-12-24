package org.ae2ts.ae2ts.substance;

import appeng.api.client.AEKeyRenderHandler;
import appeng.api.client.AEKeyRendering;
import appeng.client.gui.style.Blitter;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.client.CreativeTimeCellClientTooltip;
import org.ae2ts.ae2ts.storage.CreativeTimeCellTooltip;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class TimeSubstanceClient implements AEKeyRenderHandler<TimeKey> {
    public static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "block/time_still");
    public static final ResourceLocation FLOW = ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "block/time_flow");
    public static final TimeSubstanceClient INSTANCE = new TimeSubstanceClient();
    private TimeSubstanceClient() { }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AEKeyRendering.register(TimeKeyType.INSTANCE, TimeKey.class, INSTANCE));
    }
    @SubscribeEvent public static void tooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(CreativeTimeCellTooltip.class, CreativeTimeCellClientTooltip::new);
    }
    private static TextureAtlasSprite sprite() {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(STILL);
    }
    @Override public void drawInGui(Minecraft minecraft, GuiGraphics graphics, int x, int y, TimeKey key) {
        Blitter.sprite(sprite()).dest(x, y, 16, 16).blit(graphics);
    }
    @Override public Component getDisplayName(TimeKey key) { return key.getDisplayName(); }
    @Override public void drawOnBlockFace(PoseStack pose, MultiBufferSource buffers, TimeKey key, float scale, int light, Level level) {
        var sprite = sprite();
        var vertex = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        var matrix = pose.last().pose();
        float half = scale / 2;
        vertex.addVertex(matrix, -half, -half, .01f).setColor(-1).setUv(sprite.getU0(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, half, -half, .01f).setColor(-1).setUv(sprite.getU1(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, half, half, .01f).setColor(-1).setUv(sprite.getU1(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, -half, half, .01f).setColor(-1).setUv(sprite.getU0(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
    }
}
