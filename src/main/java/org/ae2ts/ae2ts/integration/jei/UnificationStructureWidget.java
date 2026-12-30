package org.ae2ts.ae2ts.integration.jei;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.ae2ts.ae2ts.block.client.UnificationControllerRenderer;
import org.joml.Vector3f;

public final class UnificationStructureWidget implements IRecipeWidget, IJeiGuiEventListener {
    public static final int WIDTH = 360, HEIGHT = 238;
    private static final int MODEL_RIGHT = 176, MATERIAL_X = 183, NAME_X = MATERIAL_X + 20;
    private static final int LAYERS = UnificationStructure.MAX_Y - UnificationStructure.MIN_Y + 1;
    private static final int[] X = {8,38,112,138,195}, W = {24,68,20,51,20};
    private final List<Map.Entry<Block,Integer>> materials = UnificationStructure.materials().entrySet().stream()
            .sorted(Map.Entry.<Block,Integer>comparingByValue().reversed()).toList();
    private UnificationControllerRenderer.Mesh frame;
    private Object token;
    private int layer = -1;
    private boolean cutaway;
    private float yaw = 23, pitch = 19, zoom = 1;

    private static Component text(String key, Object... args) {
        return Component.translatable("jei.ae2ts.bond_breaker." + key, args);
    }
    @Override public ScreenPosition getPosition() { return new ScreenPosition(0, 0); }
    @Override public ScreenRectangle getArea() { return new ScreenRectangle(0, 0, WIDTH, HEIGHT); }
    @Override public ScreenRectangle getScreenRectangle() { return getArea(); }

    @Override public void drawWidget(GuiGraphics g, double mx, double my) {
        var font = Minecraft.getInstance().font;
        g.fill(0, 0, WIDTH, HEIGHT, 0xff111827);
        g.drawString(font, text("layer", UnificationStructure.controllerHeight()), 8, 8, 0xffe3edf8, false);
        String dimensions = "69 × 62 × 69";
        g.drawString(font, dimensions, WIDTH - 8 - font.width(dimensions), 8, 0xffb6edf2, false);
        g.fill(8, 23, 352, 24, 0xff39445e);
        drawModel(g);
        int y = 32;
        for (var entry : materials) {
            g.renderItem(new ItemStack(entry.getKey()), MATERIAL_X, y);
            var name = entry.getKey().getName();
            float scale = Math.min(1f, (WIDTH - 8f - NAME_X) / Math.max(1, font.width(name)));
            g.pose().pushPose();
            g.pose().translate(NAME_X, y, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, name, 0, 0, 0xffe3edf8, false);
            g.pose().popPose();
            g.drawString(font, "× " + entry.getValue(), NAME_X, y + 10, 0xff9baecc, false);
            y += 23;
        }
        g.fill(8, 177, MODEL_RIGHT, 178, 0xff39445e);
        g.drawString(font, text("total", UnificationStructure.cells().size()), 8, 181, 0xffe3edf8, false);
        g.drawString(font, text("build"), 8, 193, 0xffb6edf2, false);
        String[] labels = {"↺", Component.translatable("jei.ae2ts.photoelectric.cutaway").getString(), "−",
                layer < 0 ? Component.translatable("jei.ae2ts.photoelectric.all").getString() : (layer + 1) + "/" + LAYERS, "+"};
        for (int i = 0; i < X.length; i++) {
            g.fill(X[i], 207, X[i] + W[i], 223, i == 1 && cutaway ? 0xff415579 : 0xff24334a);
            g.drawString(font, labels[i], X[i] + (W[i] - font.width(labels[i]))/2, 211, 0xffb6edf2, false);
        }
        g.drawString(font, text("controls"), 8, 228, 0xff9baecc, false);
    }

    private void drawModel(GuiGraphics g) {
        var current = UnificationControllerRenderer.modelToken();
        int height = layer + UnificationStructure.MIN_Y;
        if (frame == null || token != current) {
            var cells = UnificationStructure.cells().stream()
                    .filter(c -> layer < 0 || c.pos().getY() == height)
                    .filter(c -> !cutaway || c.pos().getZ() <= 0).toList();
            frame = new UnificationControllerRenderer.Mesh(cells);
            token = current;
        }
        g.flush();
        var poses = g.pose();
        var min = poses.last().pose().transformPosition(new Vector3f(8, 26, 0));
        var max = poses.last().pose().transformPosition(new Vector3f(MODEL_RIGHT, 175, 0));
        g.enableScissor(Mth.floor(min.x), Mth.floor(min.y), Mth.ceil(max.x), Mth.ceil(max.y));
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        Lighting.setupForFlatItems();
        poses.pushPose();
        try {
            RenderSystem.setShaderFogStart(1000000);
            RenderSystem.setShaderFogEnd(1000001);
            poses.translate((8 + MODEL_RIGHT) / 2f, 100, 250);
            float scale = (layer < 0 ? 1.58f : 2f) * zoom;
            poses.scale(scale, -scale, scale);
            poses.mulPose(Axis.XP.rotationDegrees(layer < 0 ? pitch : Mth.clamp(56 + pitch, -89, 89)));
            poses.mulPose(Axis.YP.rotationDegrees(yaw));
            poses.translate(0, layer < 0 ? -(UnificationStructure.MIN_Y + UnificationStructure.MAX_Y) * .5 : -height, 0);
            frame.draw(poses, g.bufferSource());
            if (layer < 0) UnificationControllerRenderer.drawParts(poses, g.bufferSource(),
                    (net.minecraft.Util.getMillis() % 720000L) / 1000d);
            g.flush();
        } finally {
            poses.popPose();
            Lighting.setupFor3DItems();
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
            g.disableScissor();
        }
    }

    @Override public void getTooltip(ITooltipBuilder tooltip, double mx, double my) {
        if (mx >= MATERIAL_X && mx < 352 && my >= 32 && my < 32 + materials.size() * 23)
            tooltip.add(materials.get((int)(my - 32)/23).getKey().getName());
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0 || y < 207 || y >= 223) return false;
        if (x >= 8 && x < 32) { yaw = 23; pitch = 19; zoom = 1; cutaway = false; layer = -1; }
        else if (x >= 38 && x < 106) { cutaway = !cutaway; layer = -1; }
        else if (x >= 112 && x < 132) { cutaway = false; layer = layer <= 0 ? LAYERS - 1 : layer - 1; }
        else if (x >= 138 && x < 189) { cutaway = false; layer = -1; }
        else if (x >= 195 && x < 215) { cutaway = false; layer = (layer + 1) % LAYERS; }
        else return false;
        frame = null;
        return true;
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button != 0 || x < 8 || x >= MODEL_RIGHT || y < 26 || y >= 175) return false;
        yaw += dx * .7f;
        pitch = Mth.clamp(pitch + (float)dy * .7f, -80, 80);
        return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x < 8 || x >= MODEL_RIGHT || y < 26 || y >= 175) return false;
        zoom = Mth.clamp(zoom * (float)Math.pow(1.12, vertical), .5f, 3);
        return true;
    }
}
