package org.ae2ts.ae2ts.provider;

import java.util.List;
import java.util.function.BooleanSupplier;
import appeng.client.gui.Icon;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.IconButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ConjugateProviderModeButton extends IconButton {
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("ae2ts",
            "textures/gui/conjugate_provider_modes.png");
    private final BooleanSupplier networkBridge;

    public ConjugateProviderModeButton(BooleanSupplier networkBridge, Runnable toggle) {
        super(button -> toggle.run());
        this.networkBridge = networkBridge;
        updateMessage();
    }

    private void updateMessage() {
        setMessage(Component.translatable(networkBridge.getAsBoolean()
                ? "gui.ae2ts.provider_mode.bridge" : "gui.ae2ts.provider_mode.normal"));
    }

    @Override protected Icon getIcon() { return null; }

    @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        updateMessage();
        super.renderWidget(graphics, mouseX, mouseY, partial);
        if (visible) Blitter.texture(ICONS, 32, 16)
                .src(networkBridge.getAsBoolean() ? 16 : 0, 0, 16, 16)
                .dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
    }

    @Override public List<Component> getTooltipMessage() {
        updateMessage();
        return List.of(getMessage(), Component.translatable(networkBridge.getAsBoolean()
                ? "gui.ae2ts.provider_mode.bridge_hint" : "gui.ae2ts.provider_mode.normal_hint"));
    }
}
