package org.ae2ts.ae2ts.logic;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.ae2ts.ae2ts.client.AeGuiTheme;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

public final class SpacetimeLogicGateScreen extends AEBaseScreen<SpacetimeLogicGateMenu> {
    private static final int VISIBLE = 6, LIST_Y = 42, PITCH = 18;
    private final EditBox[] amounts = new EditBox[64];
    private final SilverButton[] operations = new SilverButton[64], toggles = new SilverButton[64];
    private final String[] synced = new String[64];
    private final boolean[] dirty = new boolean[64], focused = new boolean[64];
    private final int[] pending = new int[64];
    private boolean syncing, dragging;
    private int offset;
    public SpacetimeLogicGateScreen(SpacetimeLogicGateMenu menu, Inventory inv, Component title, ScreenStyle style) { super(menu, inv, title, style); }
    private static Component tr(String key, Object... args) { return Component.translatable("gui.ae2ts.logic." + key, args); }
    @Override protected void init() {
        super.init();
        for (int i = 0; i < 64; i++) {
            final int index = i;
            amounts[i] = new EditBox(font, 0, 0, 59, 14, tr("quantity"));
            amounts[i].setMaxLength(19); amounts[i].setFilter(s -> s.isEmpty() || s.matches("[0-9]{1,19}"));
            amounts[i].setValue(menu.target(i)); addRenderableWidget(amounts[i]);
            amounts[i].setResponder(value -> { if (!syncing) { dirty[index] = true; pending[index] = 8; } });
            if (i % 2 == 0) operations[i] = addRenderableWidget(new SilverButton(0, 0, 24, 16, Component.empty(),
                    b -> send(index, (menu.rule(index).ordinal() + 1) % 3)));
            if (i % 2 == 1) toggles[i] = addRenderableWidget(new SilverButton(0, 0, 28, 16, Component.empty(), b -> {
                send(index - 1, menu.rule(index - 1).ordinal());
                send(index, menu.rule(index).ordinal());
                menu.toggle(index);
            }));
        }
        layout();
    }
    private void send(int index, int comparison) {
        try { menu.configure(index + ":" + comparison + ":" + Long.parseLong(amounts[index].getValue())); }
        catch (NumberFormatException ignored) {}
    }
    @Override public void containerTick() {
        super.containerTick();
        for (int i = 0; i < 64; i++) if (pending[i] > 0 && --pending[i] == 0) send(i, menu.rule(i).ordinal());
    }
    @Override protected void updateBeforeRender() { super.updateBeforeRender(); layout(); }
    private void layout() {
        if (amounts[0] == null) return;
        for (int i = 0; i < 64; i++) {
            int side = i % 2, row = i / 2 - offset;
            int x = leftPos + 10 + side * 154, y = topPos + LIST_Y + row * PITCH;
            boolean visible = row >= 0 && row < VISIBLE;
            amounts[i].visible = visible;
            if (!visible) amounts[i].setFocused(false);
            amounts[i].setPosition(x + 20, y + 1);
            if (side == 0) {
                operations[i].visible = visible;
                operations[i].setPosition(x + 82, y);
                operations[i].setMessage(Component.literal(menu.rule(i).symbol));
            }
            if (side == 1) {
                toggles[i].visible = visible;
                toggles[i].setPosition(x + 108, y);
                toggles[i].setMessage(Component.literal(menu.enabled(i) ? "√" : "×"));
                toggles[i].text = menu.enabled(i) ? 0xff24803e : 0xffbf4242;
            }
            if (focused[i] && !amounts[i].isFocused() && dirty[i]) { send(i, menu.rule(i).ordinal()); pending[i] = 0; }
            focused[i] = amounts[i].isFocused();
            String value = menu.target(i);
            if (dirty[i] && value.equals(amounts[i].getValue())) dirty[i] = false;
            if (!dirty[i] && !java.util.Objects.equals(synced[i], value) && !amounts[i].isFocused()) {
                syncing = true; amounts[i].setValue(value); syncing = false; synced[i] = value;
            }
            var slot = menu.slots.get(i); ((AppEngSlot) slot).setActive(visible);
            var position = (SlotPositionAccessor) slot;
            position.ae2ts$setX(visible ? x - leftPos : -10000); position.ae2ts$setY(visible ? y - topPos : -10000);
        }
    }
    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float partial) {
        super.drawBG(g, x, y, mx, my, partial);
        g.fill(x + 8, y + 25, x + 304, y + 39, 0xffb1c3c9);
        for (int row = 0; row < VISIBLE; row++) {
            int top = y + LIST_Y + row * PITCH;
            // Continuous row backing and a connector keep both halves visibly paired.
            g.fill(x + 8, top - 1, x + 304, top + 17, row % 2 == 0 ? 0xffbec4ca : 0xffc6ccd2);
            g.fill(x + 118, top + 7, x + 162, top + 9, 0xff608c95);
            g.fill(x + 159, top + 5, x + 161, top + 11, 0xff608c95);
        }
        int top = y + LIST_Y + (108 - 18) * offset / 26;
        g.fill(x + 307, y + LIST_Y, x + 312, y + LIST_Y + 108, 0xff939aa1);
        g.fill(x + 308, top, x + 311, top + 18, 0xffe3e7eb);
        for (var slot : menu.slots) if (slot.isActive() && !(slot.container instanceof Inventory)) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xff777d83);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xffeeeeee);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xffa3a7aa);
        }
        AeGuiTheme.inventory(g, menu, x, y);
    }
    @Override public void drawFG(GuiGraphics g, int x, int y, int mx, int my) {
        g.drawString(font, title, 8, 7, 0xff343b43, false);
        g.drawString(font, tr("condition"), 12, 28, 0xff286b72, false);
        g.drawString(font, tr("output"), 166, 28, 0xff286b72, false);
        g.drawString(font, Component.literal((offset + 1) + "–" + (offset + 6) + " / 32"), 250, 154, 0xff59636a, false);
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0 && x >= leftPos + 8 && x < leftPos + 314 && y >= topPos + LIST_Y && y < topPos + LIST_Y + 108) {
            scroll((dy > 0 ? -1 : 1) * (int) Math.min(32, Math.ceil(Math.abs(dy)))); return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }
    private void scroll(int step) { offset = Math.clamp(offset + step, 0, 26); layout(); }
    private void dragBar(double y) { int target = Math.clamp((int) Math.round((y - topPos - LIST_Y - 9) / 90 * 26), 0, 26); scroll(target - offset); }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && x >= leftPos + 306 && x < leftPos + 314 && y >= topPos + LIST_Y && y < topPos + LIST_Y + 108) { dragging = true; dragBar(y); return true; }
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) { if (dragging) { dragBar(y); return true; } return super.mouseDragged(x, y, button, dx, dy); }
    @Override public boolean mouseReleased(double x, double y, int button) { if (dragging) { dragging = false; return true; } return super.mouseReleased(x, y, button); }
    @Override public void removed() {
        for (int i = 0; i < 64; i++) if (dirty[i]) send(i, menu.rule(i).ordinal());
        super.removed();
    }
    private final class SilverButton extends Button {
        private int text = 0xff343c44;
        SilverButton(int x, int y, int w, int h, Component label, OnPress press) { super(x, y, w, h, label, press, DEFAULT_NARRATION); }
        @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x = getX(), y = getY(); g.fill(x, y, x + width, y + height, 0xff7d858d);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, isHoveredOrFocused() ? 0xffe2e7eb : 0xffc6ccd2);
            g.fill(x + 1, y + 1, x + width - 1, y + 2, 0xfff1f3f5);
            g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, 0xff9ba3ab);
            if (isFocused()) g.renderOutline(x - 1, y - 1, width + 2, height + 2, 0xff527d8d);
            g.drawString(font, getMessage(), x + (width - font.width(getMessage())) / 2, y + (height - font.lineHeight) / 2, text, false);
        }
    }
}
