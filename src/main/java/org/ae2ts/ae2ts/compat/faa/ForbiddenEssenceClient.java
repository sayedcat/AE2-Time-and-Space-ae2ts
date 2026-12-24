package org.ae2ts.ae2ts.compat.faa;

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
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ForbiddenEssenceClient implements AEKeyRenderHandler<EssenceKey> {
    public static final ForbiddenEssenceClient INSTANCE = new ForbiddenEssenceClient();
    private ForbiddenEssenceClient() { }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AEKeyRendering.register(EssenceKeyType.INSTANCE, EssenceKey.class, INSTANCE));
        event.enqueueWork(() -> AEKeyRendering.register(ForgeUpgradeKey.TYPE,ForgeUpgradeKey.class,new AEKeyRenderHandler<ForgeUpgradeKey>(){
            @Override public void drawInGui(Minecraft mc,GuiGraphics g,int x,int y,ForgeUpgradeKey key){g.renderItem(key.icon(),x,y);}
            @Override public Component getDisplayName(ForgeUpgradeKey key){return key.getDisplayName();}
            @Override public void drawOnBlockFace(PoseStack p,MultiBufferSource b,ForgeUpgradeKey key,float s,int light,Level l){}
        }));
    }
    private static TextureAtlasSprite sprite(EssenceKey key) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "block/essence_" + key.name()));
    }
    @Override public void drawInGui(Minecraft minecraft, GuiGraphics graphics, int x, int y, EssenceKey key) {
        Blitter.sprite(sprite(key)).dest(x, y, 16, 16).blit(graphics);
    }
    @Override public Component getDisplayName(EssenceKey key) { return key.getDisplayName(); }
    @Override public void drawOnBlockFace(PoseStack pose, MultiBufferSource buffers, EssenceKey key, float scale, int light, Level level) {
        var sprite = sprite(key);
        var vertex = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        var matrix = pose.last().pose();
        float half = scale / 2;
        vertex.addVertex(matrix, -half, -half, .01f).setColor(-1).setUv(sprite.getU0(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, half, -half, .01f).setColor(-1).setUv(sprite.getU1(), sprite.getV1()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, half, half, .01f).setColor(-1).setUv(sprite.getU1(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vertex.addVertex(matrix, -half, half, .01f).setColor(-1).setUv(sprite.getU0(), sprite.getV0()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
    }
}
