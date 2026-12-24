package org.ae2ts.ae2ts.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import appeng.client.gui.style.Blitter;

public final class MachineEnergyBar {
    public static final int X = 151, Y = 37, WIDTH = 6, HEIGHT = 18;
    private static final ResourceLocation TEXTURE = ResourceLocation.parse("ae2ts:textures/gui/machine_energy_bar.png");

    public static void render(GuiGraphics graphics, int left, int top, int stored, int capacity) {
        int x = left + X, y = top + Y;
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFFF2F2F2);
        // Keep the empty segmented trough dark, with a brighter central highlight.
        for (int row = 0; row < 16; row++) {
            boolean stripe = row % 2 == 0;
            graphics.fill(x + 1, y + 1 + row, x + WIDTH - 1, y + 2 + row,
                    stripe ? 0xFF666080 : 0xFF3F3B58);
            graphics.fill(x + 3, y + 1 + row, x + 4, y + 2 + row,
                    stripe ? 0xFF827596 : 0xFF57506F);
        }
        int filled = capacity <= 0 ? 0 : (int) Math.round(16.0 * Math.clamp(stored, 0, capacity) / capacity);
        if (filled > 0)
            Blitter.texture(TEXTURE, 6, 18).src(1, 17 - filled, 4, filled)
                    .dest(x + 1, y + 17 - filled).blit(graphics);
    }

    public static boolean hovered(int mouseX, int mouseY, int left, int top) {
        return mouseX >= left + X && mouseX < left + X + WIDTH
                && mouseY >= top + Y && mouseY < top + Y + HEIGHT;
    }

    public static Component tooltip(int stored, int capacity) {
        return Component.translatable("gui.ae2ts.machine.energy", stored, capacity);
    }

    private MachineEnergyBar() {}
}
