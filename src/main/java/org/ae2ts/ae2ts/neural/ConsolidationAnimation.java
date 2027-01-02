package org.ae2ts.ae2ts.neural;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Flow;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Outcome;
import org.ae2ts.ae2ts.neural.SympatheticNetwork.Progress;

import java.math.BigInteger;
import java.util.List;
import java.util.Locale;

/** Plays only server-confirmed movements, on the graph whose node indices the server used. */
final class ConsolidationAnimation {
    private static final int AMBER = 0xffd37617, JADE = 0xff008c79;
    private static final double SECONDS = 1.65, STAGGER = .095;
    private List<Flow> flows = List.of();
    private Progress report;
    private long started, noticeUntil;
    private double elapsed;
    private String amount = "";
    private int x, y, left, top, labelWidth;
    private String delta;

    boolean playing() { return !flows.isEmpty(); }
    boolean replaces(int disk, int key) {
        for (int i = 0; i < flows.size(); i++) {
            Flow f = flows.get(i);
            if (f.resource() == key && (disk == f.from() || disk == f.to())
                    && elapsed >= STAGGER * i && elapsed < SECONDS + STAGGER * i) return true;
        }
        return false;
    }
    boolean busy() { return playing() || (report != null && report.outcome() == Outcome.RUNNING); }

    void update(SympatheticMenu menu, StorageGraph displayed) {
        long now = System.nanoTime();
        if (!menu.graph().online()) {
            flows = List.of();
            report = menu.progress();
            noticeUntil = 0;
            return;
        }
        elapsed = (now - started) * 1e-9;
        if (playing() && elapsed >= SECONDS + STAGGER * (flows.size() - 1)) flows = List.of();
        if (report == menu.progress()) return;
        report = menu.progress();
        if (report == null) return;
        noticeUntil = now + 5_500_000_000L;
        if (!playing() && !report.flows().isEmpty() && displayed == menu.progressGraph()) {
            int n = displayed.nodes().size();
            flows = report.flows().stream().filter(f -> f.from() >= 0 && f.from() < n
                    && f.to() >= 0 && f.to() < n && f.resource() >= 0 && f.resource() < n && f.amount() > 0).toList();
            if (playing()) {
                started = now;
                elapsed = 0;
                var first = flows.getFirst();
                amount = SympatheticScreen.fullAmount(displayed.nodes().get(first.resource()).icon(),
                        BigInteger.valueOf(first.amount()));
            }
        }
    }

    Component status() {
        if (report == null) return null;
        if (playing()) {
            String phase = elapsed < .45 * SECONDS ? "out" : elapsed < .84 * SECONDS ? "in" : "land";
            return Component.translatable("gui.ae2ts.sympathetic.shape." + phase, amount);
        }
        if (!busy() && System.nanoTime() > noticeUntil) return null;
        return Component.translatable("gui.ae2ts.sympathetic.shape." + report.outcome().name().toLowerCase(Locale.ROOT),
                report.transfers());
    }

    // Smooth acceleration and braking on each half of the route.
    private static double ease(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
    private static int coordinate(int[] positions, Flow flow, double t) {
        int center = positions[flow.resource()];
        if (t <= .48) return (int) Math.round(positions[flow.from()] + (center - positions[flow.from()]) * ease((t - .10) / .38));
        return (int) Math.round(center + (positions[flow.to()] - center) * ease((t - .48) / .38));
    }

    void paths(StorageGraphCanvas canvas, int[] xs, int[] ys, int[] radii) {
        for (int i = 0; i < flows.size(); i++) {
            Flow f = flows.get(i);
            double t = (elapsed - STAGGER * i) / SECONDS;
            if (t < 0 || t >= 1) continue;
            int a = f.from(), b = f.resource(), c = f.to();
            canvas.arrow(xs[a], ys[a], xs[b], ys[b], radii[b] + 1, t < .48 ? AMBER : 0x75d37617, true);
            canvas.arrow(xs[b], ys[b], xs[c], ys[c], radii[c] + 1, t < .48 ? 0x75008c79 : JADE, true);
            int anchor = t < .36 ? a : t < .62 ? b : c;
            int tint = t < .48 ? AMBER : JADE;
            double pulse = t < .36 ? t / .36 : t < .62 ? (t - .36) / .26 : (t - .62) / .38;
            int r = radii[anchor] + 3 + (int) (14 * pulse);
            canvas.disc(xs[anchor], ys[anchor], r, (tint & 0xffffff) | (int) (90 * (1 - pulse)) << 24);
            canvas.disc(xs[anchor], ys[anchor], radii[anchor] + 3, tint);
            for (int k = 6; k >= 0; k--) {
                double u = t - k * .016;
                if (u < .10 || u > .86) continue;
                canvas.disc(coordinate(xs, f, u), coordinate(ys, f, u), 7 - k, (tint & 0xffffff) | (205 - 26 * k) << 24);
            }
        }
    }

    // Reserve space before the normal link labels choose their positions.
    void reserve(StorageGraphCanvas canvas, int[] xs, int[] ys, int[] radii, int width, int height) {
        delta = null;
        if (!playing()) return;
        var f = flows.getFirst();
        double t = elapsed / SECONDS;
        if (t >= 1) return;
        x = coordinate(xs, f, t);
        y = coordinate(ys, f, t);
        if (x < 0 || x >= width || y < 52 || y >= height - 24) return;
        delta = (t < .48 ? "−" : "+") + amount;
        labelWidth = Minecraft.getInstance().font.width(delta) + 10;
        int anchor = t < .3 ? f.from() : t < .67 ? f.resource() : f.to();
        int dy = Math.max(26, radii[anchor] + 19);
        top = y - dy < 54 ? y + dy - 14 : y - dy;
        left = Math.clamp(x - labelWidth / 2, 2, Math.max(2, width - labelWidth - 2));
        canvas.reserve(left - 1, top - 2, labelWidth + 2, 18);
        canvas.reserve(x - 9, y - 9, 18, 18);
    }

    void overlay(GuiGraphics g, StorageGraph graph) {
        if (delta == null) return;
        double t = elapsed / SECONDS;
        int tint = t < .48 ? AMBER : JADE;
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        if (t > .15 && t < .82) {
            TimePlanningSkin.item(g, graph.nodes().get(flows.getFirst().resource()).icon(), x - 8, y - 8, 16);
        }
        var font = Minecraft.getInstance().font;
        g.fill(left, top, left + labelWidth, top + 14, tint);
        g.drawString(font, delta, left + 5, top + 3, 0xffffffff, false);
        g.pose().popPose();
    }
}
