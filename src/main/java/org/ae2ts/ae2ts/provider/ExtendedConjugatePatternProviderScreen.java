package org.ae2ts.ae2ts.provider;

import appeng.client.gui.Icon;
import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.IconButton;
import appeng.menu.SlotSemantics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

public final class ExtendedConjugatePatternProviderScreen
        extends MachineMarkedProviderScreen<ExtendedConjugatePatternProviderMenu> {
    private final IconButton previousPage;
    private final IconButton nextPage;

    public ExtendedConjugatePatternProviderScreen(ExtendedConjugatePatternProviderMenu menu, Inventory inventory,
            Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        setTextContent(TEXT_ID_DIALOG_TITLE, title.getString().isEmpty()
                ? Component.translatable("block.ae2ts.extended_conjugate_pattern_provider") : title);
        previousPage = addToLeftToolbar(new PageButton(Icon.ARROW_LEFT,
                "gui.ae2ts.previous_pattern_page", () -> menu.selectPage(menu.getCurrentPage() - 1)));
        nextPage = addToLeftToolbar(new PageButton(Icon.ARROW_RIGHT,
                "gui.ae2ts.next_pattern_page", () -> menu.selectPage(menu.getCurrentPage() + 1)));
        addProviderModeButton();
    }

    @Override protected void init() {
        super.init();
        updatePageSlots();
    }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        updatePageSlots();
        previousPage.active = menu.getCurrentPage() > 0;
        nextPage.active = menu.getCurrentPage() < ExtendedConjugatePatternProviderMenu.PAGE_COUNT - 1;
        setTextContent("pattern_page", Component.literal(
                (menu.getCurrentPage() + 1) + " / " + ExtendedConjugatePatternProviderMenu.PAGE_COUNT));
    }

    private void updatePageSlots() {
        menu.updatePageSlots();
        var slots = menu.getSlots(SlotSemantics.ENCODED_PATTERN);
        for (int i = 0; i < slots.size(); i++) {
            var slot = slots.get(i);
            var position = (SlotPositionAccessor) slot;
            int local = i % ExtendedConjugatePatternProviderMenu.SLOTS_PER_PAGE;
            position.ae2ts$setX(slot.isActive() ? 8 + local % 9 * 18 : -10000);
            position.ae2ts$setY(slot.isActive() ? 42 + local / 9 * 18 : -10000);
        }
    }

    private static final class PageButton extends IconButton {
        private final Icon icon;

        PageButton(Icon icon, String translation, Runnable action) {
            super(button -> action.run());
            this.icon = icon;
            setMessage(Component.translatable(translation));
        }

        @Override protected Icon getIcon() {
            return icon;
        }
    }
}
