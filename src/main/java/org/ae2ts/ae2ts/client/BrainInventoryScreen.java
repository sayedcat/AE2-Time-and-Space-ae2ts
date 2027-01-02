package org.ae2ts.ae2ts.client;

import appeng.api.config.Settings;
import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.client.gui.me.items.CraftingTermScreen;
import appeng.client.gui.style.*;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.client.gui.widgets.VerticalButtonBar;
import appeng.core.AEConfig;
import appeng.init.client.InitScreens;
import appeng.menu.SlotSemantics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.BrainInventoryMenu;
import org.ae2ts.ae2ts.mixin.ProviderToolbarAccessor;
import org.ae2ts.ae2ts.mixin.TerminalPartitionToolbarAccessor;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class BrainInventoryScreen extends CraftingTermScreen<BrainInventoryMenu> {
    private static final int GRID_X = 184;
    private static final int COLUMNS = 9;
    private static final int ROWS = 8;
    private static final int HEIGHT = 22 + ROWS * 18;
    private final Layout layout;
    private final VerticalButtonBar toolbar;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        InitScreens.<BrainInventoryMenu, AEBaseScreen<BrainInventoryMenu>>register(event, BrainInventoryMenu.TYPE.get(),
                (menu, inv, title, source) -> {
                    var style = new Layout(source);
                    return menu.hidden() ? new Compact(menu, inv, title, style) : new BrainInventoryScreen(menu, inv, title, style);
                }, "/screens/terminals/ae2ts_brain_inventory.json");
    }

    private BrainInventoryScreen(BrainInventoryMenu menu, Inventory inv, Component title, Layout style) {
        super(menu, inv, title, style);
        layout = style;
        toolbar = ((ProviderToolbarAccessor) (Object) this).ae2ts$providerToolbar();
    }

    // AE2's toolbar backdrop is an open-ended tab for the left edge of a terminal.
    // Keep its buttons and layout, but draw the backpack and right rail on one panel.
    @Override protected boolean shouldAddToolbar() { return false; }

    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        toolbar.updateBeforeRender();
    }

    @Override public void init() {
        TerminalPartitionClient.register(this, repo);
        int columns = Math.clamp((width - GRID_X - 46) / 18, 4, COLUMNS);
        layout.grid.setSlotsPerRow(columns);
        repo.setRowSize(columns);
        imageWidth = layout.grid.getScreenWidth();
        int end = GRID_X + columns * 18;
        layout.getWidget("scrollbar").setLeft(end + 4);
        layout.getWidget("craftingStatus").setLeft(end + 1);
        int searchStart = GRID_X + titleWidth(columns) + 20;
        layout.getWidget("search").setLeft(searchStart);
        search().resize(end - searchStart - 2, 12);
        super.init();
        toolbar.setPosition(new Point(imageWidth - 2, 6));
        toolbar.populateScreen(widget -> {
            if (widget instanceof SettingToggleButton<?> toggle && toggle.getSetting() == Settings.TERMINAL_STYLE) {
                widget.visible = false;
                return;
            }
            addRenderableWidget(widget);
        }, new Rect2i(leftPos, topPos, imageWidth, imageHeight), this);
        toolbar.updateBeforeRender();
        var partition = TerminalPartitionClient.button(this);
        partition.setX(leftPos + searchStart - 20);
        partition.setY(topPos + 2);
        addRenderableWidget(partition);
        addRenderableWidget(toggle(menu, leftPos, topPos));
    }

    private appeng.client.gui.widgets.AETextField search() {
        return ((TerminalPartitionToolbarAccessor) (Object) this).ae2ts$searchField();
    }

    private static int titleWidth(int columns) { return columns >= 7 ? 48 : 22; }

    @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float delta) {
        int columns = repo.getRowSize();
        int bottom = y + imageHeight;
        AeGuiTheme.panel(g, x, y, imageWidth, imageHeight);
        drawInventory(g, menu, x, y, mx, my);
        var title = columns >= 7 ? Component.translatable("gui.ae2.Terminal") : Component.literal("ME");
        g.drawString(font, font.plainSubstrByWidth(title.getString(), titleWidth(columns) - 2),
                x + GRID_X, y + 6, AeGuiTheme.TEXT, false);
        var search = search();
        if (search.isVisible()) {
            int sx = search.getX(), sy = search.getY();
            g.fill(sx - 2, sy - 1, sx + search.getWidth() + 2, sy + 12, AeGuiTheme.LIGHT);
            g.fill(sx - 1, sy, sx + search.getWidth() + 1, sy + 11, AeGuiTheme.INSET);
            search.render(g, mx, my, delta);
        }
        for (var slot : menu.slots) {
            if (!(slot instanceof RepoSlot)) continue;
            AeGuiTheme.slot(g, x + slot.x, y + slot.y);
            if (repo.hasPinnedRow() && slot.y == 18)
                g.fill(x + slot.x, y + 18, x + slot.x + 16, y + 34, 0x447092ed);
        }
        int scroll = x + layout.getWidget("scrollbar").getLeft();
        g.fill(scroll - 1, y + 17, scroll + 13, bottom - 5, AeGuiTheme.LIGHT);
        g.fill(scroll, y + 18, scroll + 12, bottom - 6, AeGuiTheme.INSET);
    }

    private static void drawInventory(GuiGraphics g, BrainInventoryMenu menu, int x, int y, int mx, int my) {
        var mc = Minecraft.getInstance();
        for (var semantic : java.util.List.of(SlotSemantics.STORAGE, SlotSemantics.PLAYER_INVENTORY,
                SlotSemantics.PLAYER_HOTBAR, SlotSemantics.CRAFTING_GRID, SlotSemantics.CRAFTING_RESULT)) {
            for (var slot : menu.getSlots(semantic)) AeGuiTheme.slot(g, x + slot.x, y + slot.y);
        }
        g.fill(x + 25, y + 7, x + 76, y + 79, AeGuiTheme.LIGHT);
        g.fill(x + 26, y + 8, x + 75, y + 78, 0xff08080b);
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 26, y + 8, x + 75, y + 78,
                30, 0.0625f, mx, my, menu.getPlayer());
        g.drawString(mc.font, Component.translatable("container.crafting"), x + 96, y + 6, AeGuiTheme.TEXT, false);
        g.fill(x + 150, y + 44, x + 156, y + 47, AeGuiTheme.TEXT);
        for (int i = 0; i < 5; i++)
            g.fill(x + 155 + i, y + 40 + i, x + 156 + i, y + 51 - i, AeGuiTheme.TEXT);
    }

    private static Button toggle(BrainInventoryMenu menu, int x, int y) {
        var label = Component.translatable(menu.hidden() ? "gui.ae2ts.brain.show" : "gui.ae2ts.brain.hide");
        var button = new Button(x + 151, y + 18, 11, 11, label, b -> menu.toggle(), narration -> narration.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                int x = getX(), y = getY();
                AeGuiTheme.button(g, x, y, 11, 11, isHoveredOrFocused());
                int color = isHoveredOrFocused() ? 0xffffffff : AeGuiTheme.EDGE;
                for (int i = -3; i <= 3; i++) {
                    int offset = menu.hidden() ? 0 : i;
                    g.fill(x + 5 + i, y + 5 + offset, x + 6 + i, y + 6 + offset, color);
                    g.fill(x + 5 - offset, y + 5 + i, x + 6 - offset, y + 6 + i, color);
                }
            }
        };
        if (menu.hidden()) button.setTooltip(Tooltip.create(label));
        return button;
    }

    /** A hidden terminal keeps the same server crafting matrix but no network repo or shortcuts. */
    private static final class Compact extends AEBaseScreen<BrainInventoryMenu> {
        Compact(BrainInventoryMenu menu, Inventory inventory, Component title, ScreenStyle style) {
            super(menu, inventory, title, style);
            imageWidth = 184;
            imageHeight = HEIGHT;
        }

        @Override protected boolean shouldAddToolbar() { return false; }
        @Override protected void init() {
            super.init();
            addRenderableWidget(toggle(menu, leftPos, topPos));
        }
        @Override public void drawBG(GuiGraphics g, int x, int y, int mx, int my, float delta) {
            AeGuiTheme.panel(g, x, y, imageWidth, imageHeight);
            drawInventory(g, menu, x, y, mx, my);
        }
    }

    /** AE2's standard terminal begins at x=8. Its inventory, link status and hitboxes must move together. */
    private static final class Layout extends ScreenStyle {
        private final ScreenStyle source;
        private final java.util.Map<String, WidgetStyle> widgets = new java.util.HashMap<>();
        private final TerminalStyle grid = new TerminalStyle() {
            @Override public int getScreenWidth() { return GRID_X + getSlotsPerRow() * 18 + 46; }
            @Override public int getScreenHeight(int rows) { return HEIGHT; }
            @Override public Point getSlotPos(int row, int col) { return new Point(GRID_X + col * 18, 18 + row * 18); }
            @Override public int getPossibleRows(int availableHeight) {
                // MEStorageScreen scales this limit by the global style. Keep the backpack at eight rows.
                var preference = AEConfig.instance().getTerminalStyle();
                int space = ROWS;
                while (preference.getRows(space) < ROWS) space++;
                return space;
            }
        };

        Layout(ScreenStyle source) {
            this.source = source;
            getSlots().putAll(source.getSlots());
            grid.setSlotsPerRow(COLUMNS);
            grid.setSupportsAutoCrafting(true);
            grid.setRow(source.getTerminalStyle().getRow());
            grid.setHeader(source.getTerminalStyle().getHeader());
        }

        @Override public TerminalStyle getTerminalStyle() { return grid; }
        @Override public Color getColor(PaletteColor color) { return source.getColor(color); }
        @Override public String getHelpTopic() { return source.getHelpTopic(); }
        @Override public WidgetStyle getWidget(String id) {
            return widgets.computeIfAbsent(id, key -> {
                var widget = source.getWidget(key);
                var copy = new WidgetStyle();
                copy.setLeft(widget.getLeft());
                copy.setTop(widget.getTop());
                copy.setRight(widget.getRight());
                copy.setBottom(widget.getBottom());
                copy.setWidth(widget.getWidth());
                copy.setHeight(widget.getHeight());
                return copy;
            });
        }
    }
}
