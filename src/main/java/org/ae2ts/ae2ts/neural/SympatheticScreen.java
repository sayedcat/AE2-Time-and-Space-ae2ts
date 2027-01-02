package org.ae2ts.ae2ts.neural;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AmountFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;

import java.math.*;
import java.util.*;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class SympatheticScreen extends AbstractContainerScreen<SympatheticMenu> {
    private static final int STORE = 0xff163e66, SHARED = 0xffc2394d, SINGLE = 0xff188598, EMPTY = 0xff787f88;
    private static final int PAPER = 0xfffcfcfd;
    private static final double[] LABEL_STOPS = {.50, .62, .38, .74, .26, .86, .14, .94, .06};
    private final StorageGraphLayout layout = new StorageGraphLayout();
    private final StorageGraphCanvas canvas = new StorageGraphCanvas();
    private final ConsolidationAnimation animation = new ConsolidationAnimation();
    private boolean smallFirst = true;
    private StorageGraph displayed = StorageGraph.EMPTY;
    private double panX, panY, zoom = 1, accumulator;
    private long lastFrame;
    private int hover = -1, dragged = -1, hoverEdge = -1, stores;
    private boolean panning, manualView;
    private int[] occupiedSides = {};
    private int[] xs = {}, ys = {}, radii = {}, visibleEdges = {};
    private String[] amounts = {}, names = {};
    private int visibleCount;

    public SympatheticScreen(SympatheticMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event) {
        event.register(SympatheticRegistration.MENU.get(), SympatheticScreen::new);
    }
    @Override protected void init() {
        imageWidth = width;
        imageHeight = height;
        super.init();
        leftPos = topPos = 0;
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {}
    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ae2ts.sympathetic." + key, args);
    }
    private int sx(double x) { return (int) Math.round(width / 2.0 + panX + x * zoom); }
    private int sy(double y) { return (int) Math.round((height + 28) / 2.0 + panY + y * zoom); }
    private boolean inCanvas(double x, double y) { return x >= 0 && x < width && y >= 52 && y < height - 24; }

    private void refresh() {
        animation.update(menu, displayed);
        if (menu.graph() == displayed || animation.playing()) return;
        boolean first = displayed.nodes().isEmpty();
        Object held = dragged < 0 ? null : displayed.nodes().get(dragged).identity();
        displayed = menu.graph();
        layout.update(displayed);
        dragged = -1;
        stores = 0;
        int n = displayed.nodes().size();
        xs = new int[n];
        ys = new int[n];
        radii = new int[n];
        names = new String[n];
        for (int i = 0; i < n; i++) {
            var node = displayed.nodes().get(i);
            if (node.storage()) stores++;
            if (node.identity().equals(held)) dragged = i;
        }
        visibleEdges = new int[displayed.links().size()];
        amounts = new String[visibleEdges.length];
        occupiedSides = new int[n];
        if (first) manualView = false;
        if (first || (!manualView && !panning && dragged < 0)) fit();
    }

    private void advance() {
        long now = System.nanoTime();
        double elapsed = (now - lastFrame) * 6e-8;
        lastFrame = now;
        if (!layout.moving()) { accumulator = 0; return; }
        // Limit catch-up after a stall. Large graphs advance at most once per frame.
        accumulator = Math.min(xs.length > 4096 || amounts.length > 16384 ? 1 : 4, accumulator + elapsed);
        while (accumulator >= 1) {
            layout.step(dragged);
            accumulator--;
        }
    }

    private void fit() {
        if (displayed.nodes().isEmpty()) { panX = panY = 0; zoom = 1; return; }
        double minX = Double.POSITIVE_INFINITY, minY = minX, maxX = -minX, maxY = -minX;
        for (int i = 0; i < xs.length; i++) {
            var at = layout.position(i);
            minX = Math.min(minX, at[0]);
            maxX = Math.max(maxX, at[0]);
            minY = Math.min(minY, at[1]);
            maxY = Math.max(maxY, at[1]);
        }
        zoom = Math.clamp(Math.min((width - 92) / Math.max(1, maxX - minX + 62),
                (height - 126) / Math.max(1, maxY - minY + 74)), .01, 1.5);
        panX = -(minX + maxX) / 2 * zoom;
        panY = -(minY + maxY) / 2 * zoom;
    }

    private int radius(int i) {
        int size = displayed.nodes().get(i).storage() ? 19 : 12;
        if (layout.degree(i) == 0) size = 14;
        else size += Math.min(8, (int) (Math.log(layout.degree(i)) * 3.5));
        return Math.clamp((int) Math.round(size * Math.pow(zoom, .73)), 2, 36);
    }
    private int color(int i) {
        if (layout.degree(i) == 0) return EMPTY;
        if (displayed.nodes().get(i).storage()) return STORE;
        return layout.degree(i) > 1 ? SHARED : SINGLE;
    }
    private int hit(double x, double y) {
        if (!inCanvas(x, y)) return -1;
        int closest = -1;
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < xs.length; i++) {
            var at = layout.position(i);
            double dx = x - sx(at[0]), dy = y - sy(at[1]);
            double d = dx * dx + dy * dy;
            int r = Math.max(5, radius(i) + 2);
            if (d <= r * r && d < best) { best = d; closest = i; }
        }
        return closest;
    }
    private boolean visible(int i) {
        int r = radii[i] + 5;
        return xs[i] + r >= 0 && xs[i] - r <= width && ys[i] + r >= 52 && ys[i] - r < height - 24;
    }
    private boolean focused(StorageGraph.Link edge) {
        return hover == edge.storage() || hover == edge.resource();
    }

    private static final int RIGHT = 1, LEFT = 2, BELOW = 4, ABOVE = 8;
    private static int sides(int dx, int dy) {
        int result = 0;
        if (Math.abs(dx) * 2 > Math.abs(dy)) result |= dx > 0 ? RIGHT : LEFT;
        if (Math.abs(dy) * 2 > Math.abs(dx)) result |= dy > 0 ? BELOW : ABOVE;
        return result;
    }
    private void geometry(GuiGraphics g, int mx, int my) {
        Arrays.fill(occupiedSides, 0);
        hoverEdge = -1;
        double nearest = 9;
        boolean pickLine = hover < 0 && !panning && inCanvas(mx, my);
        for (int i = 0; i < xs.length; i++) {
            var p = layout.position(i);
            xs[i] = sx(p[0]);
            ys[i] = sy(p[1]);
            radii[i] = radius(i);
        }
        canvas.begin(g, width, height - 24);
        visibleCount = 0;
        for (int i = 0; i < amounts.length; i++) {
            var edge = displayed.links().get(i);
            int a = edge.storage(), b = edge.resource();
            if (Math.max(xs[a], xs[b]) < 0 || Math.min(xs[a], xs[b]) > width
                    || Math.max(ys[a], ys[b]) < 52 || Math.min(ys[a], ys[b]) > height - 24) continue;
            visibleEdges[visibleCount++] = i;
            int dx = xs[b] - xs[a], dy = ys[b] - ys[a];
            occupiedSides[a] |= sides(dx, dy);
            occupiedSides[b] |= sides(-dx, -dy);
            if (pickLine && (dx != 0 || dy != 0)) {
                // Even when zoomed out too far for a label, the line itself still gives the exact amount.
                double x = mx - xs[a], y = my - ys[a];
                double t = (x * dx + y * dy) / ((double) dx * dx + (double) dy * dy);
                if (t < 0 || t > 1) continue;
                x -= t * dx;
                y -= t * dy;
                double d = x * x + y * y;
                if (d < nearest) { nearest = d; hoverEdge = i; }
            }
        }
        // Draw the active spokes last so crossing lines cannot obscure them.
        for (int pass = 0; pass <= (hover < 0 ? 0 : 1); pass++) {
            for (int j = 0; j < visibleCount; j++) {
                var edge = displayed.links().get(visibleEdges[j]);
                if (focused(edge) != (pass == 1)) continue;
                int a = edge.storage(), b = edge.resource();
                if (animation.replaces(a, b)) continue;
                int color = layout.degree(b) > 1 ? SHARED : STORE;
                boolean active = pass == 1 || visibleEdges[j] == hoverEdge;
                if (!active) color = (color & 0xffffff) | (hover >= 0 ? 0x49000000 : 0xce000000);
                canvas.arrow(xs[a], ys[a], xs[b], ys[b], radii[b] + 1, color, active);
            }
        }
        animation.paths(canvas, xs, ys, radii);
        animation.reserve(canvas, xs, ys, radii, width, height);
        for (int i = 0; i < xs.length; i++) {
            if (!visible(i)) continue;
            int x = xs[i], y = ys[i], r = radii[i];
            if (i == hover) canvas.disc(x, y, r + 5, (color(i) & 0xffffff) | 0x40000000);
            canvas.disc(x, y, r + 1, PAPER);
            canvas.disc(x, y, r, color(i));
            canvas.reserve(x - r - 2, y - r - 2, 2 * r + 5, 2 * r + 5);
        }
        canvas.end();
    }

    static String fullAmount(AEKey key, BigInteger amount) {
        String symbol = key.getUnitSymbol();
        if (key.getAmountPerUnit() == 1 && symbol == null) return amount.toString();
        var value = new BigDecimal(amount).divide(BigDecimal.valueOf(Math.max(1, key.getAmountPerUnit())),
                10, RoundingMode.HALF_UP).stripTrailingZeros();
        return value.toPlainString() + (symbol == null ? "" : " " + symbol);
    }
    private String amount(int index) {
        if (amounts[index] == null) {
            var edge = displayed.links().get(index);
            var key = displayed.nodes().get(edge.resource()).icon();
            var value = fullAmount(key, BigInteger.valueOf(edge.amount()));
            if (value.length() > 9) {
                value = key.formatAmount(edge.amount(), AmountFormat.SLOT)
                        + (key.getUnitSymbol() == null ? "" : " " + key.getUnitSymbol());
            }
            amounts[index] = value;
        }
        return amounts[index];
    }

    private void drawAmount(GuiGraphics g, int index, int mx, int my) {
        var edge = displayed.links().get(index);
        int a = edge.storage(), b = edge.resource();
        boolean active = focused(edge) || hoverEdge == index;
        if (!active && Math.max(Math.abs(xs[b] - xs[a]), Math.abs(ys[b] - ys[a])) < 14) return;
        String value = amount(index);
        int w = font.width(value) + 8, h = 13;
        for (double t : LABEL_STOPS) {
            int x = (int) Math.round(xs[a] + (xs[b] - xs[a]) * t) - w / 2;
            int y = (int) Math.round(ys[a] + (ys[b] - ys[a]) * t) - h / 2;
            if (!canvas.claim(x, y, w, h)) continue;
            boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
            if (over) hoverEdge = index;
            int ink = layout.degree(b) > 1 ? 0xffad253d : STORE;
            int highlight = layout.degree(b) > 1 ? 0xffffe6eb : 0xffdceefb;
            g.fill(x, y, x + w, y + h, over ? ink : active ? highlight : PAPER);
            g.drawString(font, value, x + 4, y + 3, over ? 0xffffffff : ink, false);
            return;
        }
    }

    private String name(int i) {
        if (names[i] == null) {
            var node = displayed.nodes().get(i);
            var label = node.icon().getDisplayName().getString();
            int slot = node.location().lastIndexOf(" #");
            if (node.storage() && slot >= 0) label += node.location().substring(slot);
            names[i] = label;
        }
        return names[i];
    }

    private void drawName(GuiGraphics g, int i) {
        int r = radii[i];
        if (r < 6 && i != hover) return;
        int x = xs[i], y = ys[i];
        String label = name(i);
        if (font.width(label) > 122) label = font.plainSubstrByWidth(label, 113) + "…";
        int w = font.width(label) + 4;
        // Prefer the side away from the arrows. If the full name won't fit, keep the drive slot visible.
        for (int pass = 0; pass < 2; pass++) {
            for (int side = RIGHT; side <= ABOVE; side <<= 1) {
                if (((occupiedSides[i] & side) != 0) != (pass == 1)) continue;
                int left = side == RIGHT ? x + r + 4 : side == LEFT ? x - r - w - 4 : x - w / 2;
                int top = side == ABOVE ? y - r - 15 : side == BELOW ? y + r + 3 : y - 6;
                if (!canvas.claim(left, top, w, 12)) continue;
                g.fill(left, top, left + w, top + 12, 0xf5fcfcfd);
                g.drawString(font, label, left + 2, top + 2, i == hover ? color(i) : 0xff273945, false);
                return;
            }
        }
        int slot = label.lastIndexOf(" #");
        if (slot >= 0 && displayed.nodes().get(i).storage()) {
            String id = label.substring(slot + 1);
            int left = x - font.width(id) / 2;
            if (canvas.claim(left - 2, y + r + 3, font.width(id) + 4, 12)) {
                g.fill(left - 2, y + r + 3, left + font.width(id) + 2, y + r + 15, PAPER);
                g.drawString(font, id, left, y + r + 5, STORE, false);
            }
        }
    }

    private void labels(GuiGraphics g, int mx, int my) {
        for (int pass = hover >= 0 ? 1 : 0; pass >= 0; pass--) {
            for (int j = 0; j < visibleCount; j++) {
                int index = visibleEdges[j];
                if (focused(displayed.links().get(index)) == (pass == 1)) drawAmount(g, index, mx, my);
            }
        }
        for (int i = 0; i < xs.length; i++) {
            if (!visible(i)) continue;
            int size = 2 * (int) Math.round(radii[i] * .62);
            if (size >= 8) TimePlanningSkin.item(g, displayed.nodes().get(i).icon(), xs[i] - size / 2, ys[i] - size / 2, size);
            drawName(g, i);
        }
    }

    private void button(GuiGraphics g, int x, String key, int mx, int my) {
        TimePlanningSkin.button(g, x, 12, 46, 24, mx >= x && mx < x + 46 && my >= 12 && my < 36);
        TimePlanningSkin.center(g, text(key), x + 3, 20, 40, TimePlanningSkin.INK, .85f);
    }

    private boolean onShape(double x, double y) {
        return x >= width - 246 && x < width - 166 && y >= 8 && y < 41;
    }

    private boolean canShape() {
        return displayed.online() && !displayed.truncated() && !displayed.links().isEmpty()
                && displayed == menu.graph() && !animation.busy();
    }

    private void shapeButton(GuiGraphics g, int mx, int my) {
        int x = width - 246;
        int accent = animation.busy() ? 0xff008c79 : canShape() ? STORE : TimePlanningSkin.MUTED;
        TimePlanningSkin.button(g, x, 8, 80, 33, onShape(mx, my) && !animation.busy());
        g.fill(x, 8, x + 2, 41, accent);
        TimePlanningSkin.center(g, text(animation.busy() ? "shape.busy" : "shape"), x + 4, 13, 72, accent, 1);
        TimePlanningSkin.center(g, text(smallFirst ? "shape.small" : "shape.large"), x + 4, 26, 72,
                TimePlanningSkin.INK, 1);
    }

    private void toolbar(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, width, 52, TimePlanningSkin.PANEL);
        g.fill(0, 51, width, 52, TimePlanningSkin.LINE);
        TimePlanningSkin.label(g, title, 14, 12, TimePlanningSkin.INK, 1.2f, width - 265);
        var counts = text("count", stores, xs.length - stores, amounts.length);
        TimePlanningSkin.label(g, counts, 14, 33, TimePlanningSkin.MUTED, .8f, width - 265);
        int space = 30 + Math.max((int) (font.width(title) * 1.2), (int) (font.width(counts) * .8));
        int x = width - 255;
        String[] keys = {"empty_store", "single", "shared", "storage"};
        int[] colors = {EMPTY, SINGLE, SHARED, STORE};
        int required = 0;
        for (String key : keys) required += font.width(text(key)) + 29;
        if (x - space >= required) {
            x -= (x - space - required) / 2;
            for (int i = 0; i < keys.length; i++) {
                var label = text(keys[i]);
                x -= font.width(label) + 29;
                g.fill(x, 21, x + 11, 28, colors[i]);
                g.drawString(font, label, x + 15, 21, TimePlanningSkin.INK, false);
            }
        }
        shapeButton(g, mx, my);
        button(g, width - 160, "fit", mx, my);
        button(g, width - 108, "reset", mx, my);
        button(g, width - 56, "close", mx, my);
        g.fill(0, height - 24, width, height, TimePlanningSkin.PANEL);
        g.fill(0, height - 24, width, height - 23, TimePlanningSkin.LINE);
        var hint = text(!displayed.online() ? "offline" : displayed.truncated() ? "limited" : "help");
        var status = animation.status();
        if (status != null && displayed.online()) {
            TimePlanningSkin.center(g, status, 12, height - 16, width - 24, STORE, 1);
        } else {
            TimePlanningSkin.label(g, hint, 12, height - 16, TimePlanningSkin.MUTED, .8f, width - 24);
        }
        if (xs.length == 0) TimePlanningSkin.center(g, text(displayed.online() ? "empty" : "waiting"),
                16, height / 2, width - 32, TimePlanningSkin.MUTED, 1);
    }

    private void details(GuiGraphics g, int mx, int my) {
        if (animation.busy()) return;
        if (onShape(mx, my) && !panning && dragged < 0) {
            g.renderTooltip(font, List.of(text("shape.controls"), text("shape.scope"),
                    text(smallFirst ? "shape.small_hint" : "shape.large_hint")), Optional.empty(), mx, my);
            return;
        }
        if (dragged >= 0 || panning || (hover < 0 && hoverEdge < 0)) return;
        List<Component> lines = new ArrayList<>();
        int accent;
        if (hover >= 0) {
            var node = displayed.nodes().get(hover);
            accent = color(hover);
            lines.add(Component.literal(name(hover)));
            if (node.storage()) {
                lines.add(Component.literal(node.location()));
                lines.add(text("types", layout.degree(hover)));
            } else {
                BigInteger total = BigInteger.ZERO;
                for (var edge : displayed.links()) {
                    if (edge.resource() == hover) total = total.add(BigInteger.valueOf(edge.amount()));
                }
                lines.add(text("amount", fullAmount(node.icon(), total), layout.degree(hover)));
                var tooltip = AEKeyRendering.getTooltip(node.icon());
                for (int i = 1; i < tooltip.size() && lines.size() < (height - 120) / 14; i++) {
                    lines.add(tooltip.get(i));
                }
            }
            lines.add(text("drag"));
        } else {
            var edge = displayed.links().get(hoverEdge);
            var key = displayed.nodes().get(edge.resource()).icon();
            accent = color(edge.resource());
            lines.add(Component.literal(name(edge.storage()) + " → " + name(edge.resource())));
            lines.add(text("stored", fullAmount(key, BigInteger.valueOf(edge.amount()))));
            lines.add(Component.literal(displayed.nodes().get(edge.storage()).location()));
        }
        int w = Math.min(width - 12, lines.stream().mapToInt(font::width).max().orElse(0) + 18);
        int h = 12 + 14 * lines.size();
        int x = Math.max(5, mx + w + 18 > width ? mx - w - 12 : mx + 12);
        int y = Math.clamp(my + 12, 53, Math.max(53, height - 28 - h));
        g.pose().pushPose();
        g.pose().translate(0, 0, 350);
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x260e2d46);
        g.fill(x, y, x + w, y + h, accent);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xffffffff);
        for (int i = 0; i < lines.size(); i++) {
            TimePlanningSkin.label(g, lines.get(i), x + 9, y + 8 + 14 * i,
                    i == 0 ? accent : TimePlanningSkin.INK, 1, w - 18);
        }
        g.pose().popPose();
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        refresh();
        advance();
        hover = dragged >= 0 ? dragged : panning ? -1 : hit(mx, my);
        g.fill(0, 0, width, height, PAPER);
        g.enableScissor(0, 52, width, height - 24);
        geometry(g, mx, my);
        labels(g, mx, my);
        animation.overlay(g, displayed);
        g.disableScissor();
        toolbar(g, mx, my);
        details(g, mx, my);
    }

    private static void clickSound() {
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance
                .forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1));
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (onShape(x, y) && (button == 0 || button == 1)) {
            if (animation.busy()) return true;
            if (button == 1) { clickSound(); smallFirst = !smallFirst; }
            else if (canShape()) { clickSound(); menu.shape(smallFirst); }
            return true;
        }
        if (button != 0) return false;
        if (y >= 12 && y < 36) {
            if (x >= width - 56 && x < width - 10) { clickSound(); onClose(); return true; }
            if (x >= width - 108 && x < width - 62) { clickSound(); manualView = false; layout.reset(); fit(); return true; }
            if (x >= width - 160 && x < width - 114) { clickSound(); manualView = false; fit(); return true; }
        }
        if (!inCanvas(x, y)) return true;
        dragged = hit(x, y);
        panning = dragged < 0;
        return true;
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button != 0) return false;
        if (dragged >= 0 || panning) manualView = true;
        if (dragged >= 0) { layout.move(dragged, dx / zoom, dy / zoom); return true; }
        if (panning) { panX += dx; panY += dy; return true; }
        return false;
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (button != 0) return false;
        dragged = -1;
        panning = false;
        return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (!inCanvas(x, y)) return false;
        manualView = true;
        double old = zoom;
        zoom = Math.clamp(zoom * Math.pow(1.12, dy), .01, 3);
        panX = (panX - (x - width / 2.0)) * (zoom / old) + (x - width / 2.0);
        panY = (panY - (y - (height + 28) / 2.0)) * (zoom / old) + (y - (height + 28) / 2.0);
        return true;
    }
    @Override public void resize(Minecraft client, int width, int height) { super.resize(client, width, height); fit(); }
}
