package org.ae2ts.ae2ts.provider;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ConjugatePatternProviderScreen extends MachineMarkedProviderScreen<ConjugatePatternProviderMenu> {
    public ConjugatePatternProviderScreen(ConjugatePatternProviderMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        setTextContent(TEXT_ID_DIALOG_TITLE, title.getString().isEmpty()
                ? Component.translatable("block.ae2ts.conjugate_pattern_provider") : title);
        addProviderModeButton();
    }

}
