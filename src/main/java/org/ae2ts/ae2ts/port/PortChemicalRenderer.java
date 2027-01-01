package org.ae2ts.ae2ts.port;

import appeng.api.client.AEKeyRenderHandler;
import appeng.api.client.AEKeyRendering;
import appeng.client.gui.style.Blitter;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;

final class PortChemicalRenderer implements AEKeyRenderHandler<PortChemicalKey> {
    static void register() {
        AEKeyRendering.register(PortChemicalKey.TYPE, PortChemicalKey.class, new PortChemicalRenderer());
    }

    @Override public void drawInGui(Minecraft mc, GuiGraphics g, int x, int y, PortChemicalKey key) {
        var sprite = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(key.chemical.value().getIcon());
        int tint = key.chemical.value().getTint();
        Blitter.sprite(sprite).dest(x, y, 16, 16)
                .color((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f).blit(g);
    }
    @Override public Component getDisplayName(PortChemicalKey key) { return key.getDisplayName(); }
    @Override public void drawOnBlockFace(PoseStack pose, MultiBufferSource buffers, PortChemicalKey key,
                                          float scale, int light, Level level) {}
}
