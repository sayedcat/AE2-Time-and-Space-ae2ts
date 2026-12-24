package org.ae2ts.ae2ts.client;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AmountFormat;
import appeng.client.gui.me.common.StackSizeRenderer;
import appeng.core.AEConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.ae2ts.ae2ts.storage.CreativeTimeCellTooltip;
import org.ae2ts.ae2ts.substance.TimeKey;

public record CreativeTimeCellClientTooltip(CreativeTimeCellTooltip tooltip) implements ClientTooltipComponent {
    @Override public int getHeight() { return 17; }
    @Override public int getWidth(Font font) { return 17; }

    @Override public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        AEKeyRendering.drawInGui(Minecraft.getInstance(), graphics, x, y, TimeKey.INSTANCE);
        boolean largeFonts = AEConfig.instance().isUseLargeFonts();
        var format = largeFonts ? AmountFormat.SLOT_LARGE_FONT : AmountFormat.SLOT;
        StackSizeRenderer.renderSizeLabel(graphics, font, x, y, tooltip.formatAmount(format), largeFonts);
    }
}
