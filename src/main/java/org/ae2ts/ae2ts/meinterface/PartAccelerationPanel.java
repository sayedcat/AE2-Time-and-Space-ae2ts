package org.ae2ts.ae2ts.meinterface;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;

final class PartAccelerationPanel {
    private static final int WIDTH = 230, HEIGHT = 177;
    private final TimeTechInterfaceMenu menu;
    private boolean open;
    private record Layout(float scale, int left, int top) {
        double x(double x) { return (x - left) / scale; }
        double y(double y) { return (y - top) / scale; }
    }
    PartAccelerationPanel(TimeTechInterfaceMenu menu) { this.menu = menu; }
    boolean isOpen() { return open; }
    void open() { if (!menu.supportsVector()) open = true; }
    void close() { open = false; }
    private Layout layout(int width, int height) {
        float scale = Math.min(1F, Math.min((width - 8F) / WIDTH, (height - 8F) / HEIGHT));
        return new Layout(scale, (int)((width - WIDTH * scale) / 2), (int)((height - HEIGHT * scale) / 2));
    }
    Rect2i bounds(int width, int height) {
        var l = layout(width, height);
        return new Rect2i(l.left(), l.top(), (int)Math.ceil(WIDTH * l.scale()), (int)Math.ceil(HEIGHT * l.scale()));
    }
    private boolean inside(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }
    private boolean supported(int tier) { return (menu.vectorAccelerationMask & (1 << tier)) != 0; }
    private boolean selected(int tier) { return menu.vectorOutput&&(menu.vectorOutputMode==0||menu.vectorOutputMode==2)&&tier==menu.vectorAccelerationTier; }
    private boolean allowed(int tier) { return supported(tier); }
    void render(GuiGraphics g, int mouseX, int mouseY, int width, int height) {
        var l = layout(width, height);
        double mx = l.x(mouseX), my = l.y(mouseY);
        var font = Minecraft.getInstance().font;
        g.fill(0, 0, width, height, 0xA0101018);
        g.pose().pushPose();
        g.pose().translate(l.left(), l.top(), 0); g.pose().scale(l.scale(), l.scale(), 1);
        g.fill(0, 0, WIDTH, HEIGHT, 0xFF454554);
        g.fill(1, 1, WIDTH-1, HEIGHT-1, 0xFFF2F2F7);
        g.fill(3, 3, WIDTH-3, HEIGHT-3, 0xFFC8C8D1);
        appeng.client.gui.style.Blitter.texture(net.minecraft.resources.ResourceLocation.parse(
                "ae2ts:textures/gui/interface_acceleration.png"), 16, 16).src(0, 0, 16, 16).dest(10, 9).blit(g);
        g.drawString(font, Component.translatable("gui.ae2ts.interface_toolbar.acceleration"), 31, 13, 0xFF353546, false);
        int row = 0;
        for (int tier = 0; tier < 4; tier++) {
            if (!supported(tier)) continue;
            int y = 49 + row++ * 23;
            boolean enabled = allowed(tier), selected = selected(tier);
            g.fill(11, y, WIDTH-11, y+20, 0xFF606071);
            g.fill(12, y+1, WIDTH-12, y+19, enabled && inside(mx,my,11,y,WIDTH-22,20) ? 0xFFDDEBF0 : 0xFFBDBDCB);
            g.fill(12, y+1, WIDTH-12, y+2, 0xFFF3F3F8);
            if (selected) g.fill(13, y+3, 15, y+17, enabled ? 0xFF428D9F : 0xFF898994);
            g.drawString(font, (128 << tier) + "×", 21, y+6, enabled ? 0xFF353546 : 0xFF858592, false);
            String cost = org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.costBucketsLabel(tier) + " B/t";
            g.drawString(font, cost, WIDTH-21-font.width(cost), y+6, enabled ? 0xFF56566A : 0xFF858592, false);
        }
        g.fill(WIDTH-56, HEIGHT-27, WIDTH-11, HEIGHT-9, 0xFF606071);
        g.fill(WIDTH-55, HEIGHT-26, WIDTH-12, HEIGHT-10, inside(mx,my,WIDTH-56,HEIGHT-27,45,18) ? 0xFFDDEBF0 : 0xFFBDBDCB);
        g.drawString(font, Component.translatable("gui.ae2ts.vector.manager.back"), WIDTH-49, HEIGHT-22, 0xFF353546, false);
        g.pose().popPose();
    }
    boolean click(double x, double y, int button, int width, int height) {
        if (button != 0 && button != 1) return true;
        var l = layout(width, height); double mx = l.x(x), my = l.y(y);
        boolean action = false;
        if (inside(mx,my,WIDTH-56,HEIGHT-27,45,18)) { close(); action = true; }
        else {
            int row = 0;
            for (int tier = 0; tier < 4; tier++) {
                if (!supported(tier)) continue;
                int ry = 49 + row++ * 23;
                if (inside(mx,my,11,ry,WIDTH-22,20) && allowed(tier)) {
                    menu.setPartAcceleration(tier); action = true; break;
                }
            }
        }
        if (action) Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1F));
        return true;
    }
}
