package org.ae2ts.ae2ts.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MachineStackCount {
    private static final String[] UNITS = {"K", "M", "B", "T", "P", "E"};
    private MachineStackCount() { }

    public static String format(long amount) {
        if (amount <= 1000) return Long.toString(amount);
        long divisor = 1000;
        int unit = 0;
        while (amount / divisor >= 1000 && unit < UNITS.length - 1) {
            divisor *= 1000;
            unit++;
        }
        // Truncate with integer arithmetic so labels never overstate the stored count.
        long whole = amount / divisor;
        if (whole < 10) {
            long tenth = (amount % divisor) / (divisor / 10);
            return whole + (tenth == 0 ? "" : "." + tenth) + UNITS[unit];
        }
        return whole + UNITS[unit];
    }

    public static void renderSlot(GuiGraphics graphics, Font font, ItemStack stack, Slot slot, String override) {
        graphics.renderItem(stack, slot.x, slot.y);
        // Retain durability/cooldown decorations, while drawing the count exactly once.
        graphics.renderItemDecorations(font, stack, slot.x, slot.y, "");
        if (override != null) renderLabel(graphics, font, slot.x, slot.y, override);
        else if (!stack.isEmpty() && stack.getCount() > 1)
            renderLabel(graphics, font, slot.x, slot.y, format(stack.getCount()));
    }

    public static void renderLabel(GuiGraphics graphics, Font font, int x, int y, String text) {
        float scale = Math.min(.75f, 18f / Math.max(1, font.width(text)));
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + 17, y + 17 - font.lineHeight * scale, 200);
        pose.scale(scale, scale, 1);
        graphics.drawString(font, text, -font.width(text), 0, 0xFFFFFFFF, true);
        pose.popPose();
    }
}
