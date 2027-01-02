package org.ae2ts.ae2ts.neural;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

import java.util.BitSet;

/** Batch all arrows and discs into one draw. Text and AE icons are drawn after the batch. */
final class StorageGraphCanvas {
    private static final int SIDES = 36;
    private static final float[] COS = new float[SIDES + 1], SIN = new float[SIDES + 1];
    static {
        for (int i = 0; i <= SIDES; i++) {
            COS[i] = (float) Math.cos(i * 2 * Math.PI / SIDES);
            SIN[i] = (float) Math.sin(i * 2 * Math.PI / SIDES);
        }
    }

    private BufferBuilder buffer;
    private Matrix4f matrix;
    private final BitSet occupied = new BitSet();
    private int width, bottom;

    void begin(GuiGraphics g, int width, int bottom) {
        this.width = width;
        this.bottom = bottom;
        occupied.clear();
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        matrix = g.pose().last().pose();
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    void end() {
        var data = buffer.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private void vertex(float x, float y, int color) {
        buffer.addVertex(matrix, x, y, 0).setColor(color);
    }

    void arrow(int x, int y, int xx, int yy, int radius, int color, boolean focus) {
        float distance = (float) Math.hypot(xx - x, yy - y);
        if (distance <= radius) return;
        float u = (xx - x) / distance, v = (yy - y) / distance;
        float ax = xx - u * radius, ay = yy - v * radius;
        float size = Math.min(radius * .8f, focus ? 7 : 5);
        float bx = ax - u * size * .75f, by = ay - v * size * .75f;
        float w = focus ? .95f : .55f, nx = -v * w, ny = u * w;
        vertex(x + nx, y + ny, color);
        vertex(bx + nx, by + ny, color);
        vertex(bx - nx, by - ny, color);
        vertex(x + nx, y + ny, color);
        vertex(bx - nx, by - ny, color);
        vertex(x - nx, y - ny, color);
        vertex(ax, ay, color);
        vertex(ax - u * size - v * size * .54f, ay - v * size + u * size * .54f, color);
        vertex(ax - u * size + v * size * .54f, ay - v * size - u * size * .54f, color);
    }

    void disc(int x, int y, int radius, int color) {
        int step = radius <= 4 ? 4 : radius <= 9 ? 2 : 1;
        for (int i = 0; i < SIDES; i += step) {
            vertex(x, y, color);
            vertex(x + radius * COS[i], y + radius * SIN[i], color);
            vertex(x + radius * COS[i + step], y + radius * SIN[i + step], color);
        }
    }

    // Screen-space reservations let a number slide along its own link without covering other labels.
    void reserve(int x, int y, int w, int h) {
        int left = Math.max(0, x), right = Math.min(width, x + w);
        if (left >= right) return;
        for (int row = Math.max(52, y); row < Math.min(bottom, y + h); row++) {
            occupied.set(row * width + left, row * width + right);
        }
    }

    boolean claim(int x, int y, int w, int h) {
        if (x < 2 || x + w > width - 2 || y < 53 || y + h > bottom - 1) return false;
        for (int row = y; row < y + h; row++) {
            int next = occupied.nextSetBit(row * width + x);
            if (next >= 0 && next < row * width + x + w) return false;
        }
        reserve(x, y, w, h);
        return true;
    }
}
