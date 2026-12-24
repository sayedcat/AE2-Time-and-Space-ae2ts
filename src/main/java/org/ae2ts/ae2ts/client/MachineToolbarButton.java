package org.ae2ts.ae2ts.client;

import java.util.function.Supplier;
import appeng.client.gui.Icon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class MachineToolbarButton extends Button {
    private static final ResourceLocation OUTPUT_SIDES = ResourceLocation.parse("ae2ts:textures/gui/output_sides.png");
    private final Supplier<Icon> icon;

    public MachineToolbarButton(int x, int y, Supplier<Icon> icon, OnPress action) {
        super(x, y, 18, 20, Component.empty(), action, DEFAULT_NARRATION);
        this.icon = icon;
    }

    @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        (isHoveredOrFocused() ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER : Icon.TOOLBAR_BUTTON_BACKGROUND)
                .getBlitter().dest(getX(), getY()).blit(graphics);
        Icon image = icon.get();
        if (image != null) image.getBlitter().dest(getX() + 1, getY() + 1).blit(graphics);
        else graphics.blit(OUTPUT_SIDES, getX() + 1, getY() + 1, 0, 0, 16, 16, 16, 16);
    }
}
