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
    private static final int FIRST_ROW = 29, ROW = 17, OPTIONS_X = 259, OPTION_STEP = 19;
    private static final int GROUND_CLEARANCE = -UnificationStructure.MIN_Y;
    private static final int CORE_LAYER = UnificationStructure.controllerHeight() + UnificationStructure.CENTER_Y;
    private static final int LAYERS = UnificationStructure.MAX_Y - UnificationStructure.MIN_Y + 1;
    private static final int[] X = {8,38,112,138,195}, W = {24,68,20,51,20};
    private static final List<UnificationStructure.Cell> RING_CELLS = UnificationStructure.rings().stream()
            .flatMap(ring -> ring.cells().stream()).toList();
    private static final List<Map.Entry<Block,Integer>> MATERIALS = sorted(UnificationStructure.materials());
    private static final List<Map.Entry<Block,Integer>> RING_MATERIALS = sorted(RING_CELLS.stream()
            .collect(java.util.stream.Collectors.toMap(UnificationStructure.Cell::block, c -> 1, Integer::sum)));

    private static List<Map.Entry<Block,Integer>> sorted(Map<Block,Integer> counts) {
        return counts.entrySet().stream().sorted(Map.Entry.<Block,Integer>comparingByValue().reversed()).toList();
    }
    private UnificationControllerRenderer.Mesh frame;
    private Object token;
    private int layer = -1;
    private boolean cutaway, ringsOnly;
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
        g.fill(8, 4, 122, 20, 0xff24334a);
        g.fill(127, 4, 224, 20, 0xff24334a);
        g.drawString(font, text("layer", UnificationStructure.controllerHeight()), 13, 8, 0xffb6edf2, false);
        g.drawString(font, text("core", CORE_LAYER), 132, 8, 0xffb6edf2, false);
        g.fill(229, 4, 278, 20, ringsOnly ? 0xff415579 : 0xff24334a);
        var toggle = text(ringsOnly ? "full" : "rings");
        g.drawString(font, toggle, 253 - font.width(toggle)/2, 8, 0xffb6edf2, false);
        String dimensions = "69 × 62 × 69";
        g.drawString(font, dimensions, WIDTH - 8 - font.width(dimensions), 8, 0xffb6edf2, false);
        g.fill(8, 23, 352, 24, 0xff39445e);
        drawModel(g);
        int y = FIRST_ROW;
        for (var entry : ringsOnly ? RING_MATERIALS : MATERIALS) {
            g.renderItem(new ItemStack(entry.getKey()), MATERIAL_X, y);
            var name = entry.getKey().getName();
            String count = "× " + entry.getValue();
            int countX = WIDTH - 8 - font.width(count);
            float scale = Math.min(1f, (countX - 5f - NAME_X) / Math.max(1, font.width(name)));
            g.pose().pushPose();
            g.pose().translate(NAME_X, y + 8 - 4 * scale, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, name, 0, 0, 0xffe3edf8, false);
            g.pose().popPose();
            g.drawString(font, count, countX, y + 4, 0xff9baecc, false);
            y += ROW;
        }
        if (ringsOnly) {
            g.drawString(font, text("ring_cost"), MATERIAL_X, y + 6, 0xffb6edf2, false);
            g.drawString(font, text("transfer"), MATERIAL_X, y + 18, 0xff9baecc, false);
        } else {
            g.drawString(font, text("options"), 218, 211, 0xffb6edf2, false);
            var options = UnificationStructure.socketOptions();
            for (int i = 0; i < options.size(); i++)
                g.renderItem(new ItemStack(options.get(i)), OPTIONS_X + i * OPTION_STEP, 207);
        }
        g.fill(8, 177, MODEL_RIGHT, 178, 0xff39445e);
        var total = ringsOnly ? text("ring_total", RING_CELLS.size()) : text("total", UnificationStructure.cells().size());
        g.drawString(font, total, 8, 181, 0xffe3edf8, false);
        g.drawString(font, text("build"), 8, 193, 0xffb6edf2, false);
        String[] labels = {"↺", Component.translatable("jei.ae2ts.photoelectric.cutaway").getString(), "−",
                layer < 0 ? Component.translatable("jei.ae2ts.photoelectric.all").getString() : (layer + 1) + "/" + LAYERS, "+"};
        for (int i = 0; i < X.length; i++) {
            g.fill(X[i], 207, X[i] + W[i], 223, i == 1 && cutaway ? 0xff415579 : 0xff24334a);
            g.drawString(font, labels[i], X[i] + (W[i] - font.width(labels[i]))/2, 211, 0xffb6edf2, false);
        }
        var height = text("height", GROUND_CLEARANCE);
        g.drawString(font, height, 8, 228, 0xffb6edf2, false);
        g.drawString(font, text(ringsOnly ? "ring_controls" : "controls"), 20 + font.width(height), 228, 0xff9baecc, false);
    }

    private void drawModel(GuiGraphics g) {
        var current = UnificationControllerRenderer.modelToken();
        int height = layer + UnificationStructure.MIN_Y;
        if (frame == null || token != current) {
            var source = ringsOnly ? RING_CELLS : UnificationStructure.cells();
            var cells = source.stream()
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
            float scale = (ringsOnly ? (layer < 0 ? 3.3f : 3.8f) : layer < 0 ? 1.58f : 2f) * zoom;
            poses.scale(scale, -scale, scale);
            poses.mulPose(Axis.XP.rotationDegrees(layer < 0 ? pitch : Mth.clamp(56 + pitch, -89, 89)));
            poses.mulPose(Axis.YP.rotationDegrees(yaw));
            double center = ringsOnly ? UnificationStructure.CENTER_Y : (UnificationStructure.MIN_Y + UnificationStructure.MAX_Y) * .5;
            poses.translate(0, layer < 0 ? -center : -height, 0);
            frame.draw(poses, g.bufferSource());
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
        if (my >= 225 && my < HEIGHT && mx >= 8
                && mx < 8 + Minecraft.getInstance().font.width(text("height", GROUND_CLEARANCE))) {
            tooltip.add(text("height_hint", GROUND_CLEARANCE));
            tooltip.add(text("height_example", UnificationStructure.controllerHeight()));
        }
        var materials = ringsOnly ? RING_MATERIALS : MATERIALS;
        if (mx >= MATERIAL_X && mx < 352 && my >= FIRST_ROW && my < FIRST_ROW + materials.size() * ROW)
            tooltip.add(materials.get((int)(my - FIRST_ROW)/ROW).getKey().getName());
        if (!ringsOnly && mx >= 218 && mx < 352 && my >= 207 && my < 223) {
            if (mx >= OPTIONS_X) tooltip.add(UnificationStructure.socketOptions().get((int)(mx - OPTIONS_X)/OPTION_STEP).getName());
            tooltip.add(text("socket_hint"));
        }
        if (my >= 4 && my < 20) {
            if (mx >= 8 && mx < 122) tooltip.add(text("socket_hint"));
            if (mx >= 127 && mx < 224) tooltip.add(text("core_hint"));
            if (mx >= 229 && mx < 278) tooltip.add(text("rings_hint"));
        }
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        if (y >= 4 && y < 20 && x >= 229 && x < 278) {
            ringsOnly = !ringsOnly;
            layer = -1;
            cutaway = false;
            yaw = 23;
            pitch = 19;
            zoom = 1;
            frame = null;
            return true;
        }
        if (y >= 4 && y < 20 && (x >= 8 && x < 122 || x >= 127 && x < 224)) {
            ringsOnly = false;
            layer = (x < 122 ? UnificationStructure.controllerHeight() : CORE_LAYER) - 1;
            cutaway = false;
            yaw = 0;
            pitch = 33;
            zoom = 10;
            frame = null;
            return true;
        }
        if (y < 207 || y >= 223) return false;
        if (x >= 8 && x < 32) { ringsOnly = false; yaw = 23; pitch = 19; zoom = 1; cutaway = false; layer = -1; }
        else if (x >= 38 && x < 106) { cutaway = !cutaway; layer = -1; }
        else if (x >= 112 && x < 132) { cutaway = false; stepLayer(-1); }
        else if (x >= 138 && x < 189) { cutaway = false; layer = -1; }
        else if (x >= 195 && x < 215) { cutaway = false; stepLayer(1); }
        else return false;
        if (layer < 0 && zoom > 3) { yaw = 23; pitch = 19; zoom = 1; }
        frame = null;
        return true;
    }
    private void stepLayer(int direction) {
        if (!ringsOnly) {
            layer = layer < 0 ? (direction < 0 ? LAYERS - 1 : 0) : Math.floorMod(layer + direction, LAYERS);
            return;
        }
        if (layer < 0) {
            yaw = 0;
            pitch = 33;
            layer = CORE_LAYER - 1;
            return;
        }
        for (int i = 0; i < LAYERS; i++) {
            layer = Math.floorMod(layer + direction, LAYERS);
            int height = layer + UnificationStructure.MIN_Y;
            for (var ring : UnificationStructure.rings())
                for (var cell : ring.cells()) if (cell.pos().getY() == height) return;
        }
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button != 0 || x < 8 || x >= MODEL_RIGHT || y < 26 || y >= 175) return false;
        yaw += dx * .7f;
        pitch = Mth.clamp(pitch + (float)dy * .7f, -80, 80);
        return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x < 8 || x >= MODEL_RIGHT || y < 26 || y >= 175) return false;
        zoom = Mth.clamp(zoom * (float)Math.pow(1.12, vertical), .5f, layer < 0 ? 3 : 12);
        return true;
    }
}
