package org.ae2ts.ae2ts.port;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.Icon;
import appeng.client.gui.NumberEntryType;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.TabButton;
import appeng.core.localization.GuiText;
import guideme.PageAnchor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

public final class PortAmountScreen extends AEBaseScreen<PortAmountMenu> {
    public PortAmountScreen(PortAmountMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        var amount = widgets.addNumberEntryWidget("amountToStock", NumberEntryType.of(menu.sample.what()));
        amount.setTextFieldStyle(style.getWidget("amountToStockInput"));
        amount.setMinValue(0);
        amount.setMaxValue(menu.maximum);
        amount.setLongValue(menu.sample.amount());
        amount.setHideValidationIcon(true);
        Runnable confirm = () -> amount.getLongValue().ifPresent(menu::confirm);
        amount.setOnConfirm(confirm);
        widgets.addButton("save", GuiText.Set.text(), confirm);
        widgets.add("back", new TabButton(Icon.BACK, title, button -> menu.back()));
    }

    @Override protected PageAnchor getHelpTopic() {
        return new PageAnchor(ResourceLocation.parse("ae2ts:time_io_ports.md"), null);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key != GLFW.GLFW_KEY_ESCAPE) return super.keyPressed(key, scan, mods);
        menu.back();
        return true;
    }
}
