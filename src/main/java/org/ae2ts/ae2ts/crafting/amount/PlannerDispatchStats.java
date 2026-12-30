package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.helpers.patternprovider.PatternProviderLogic;
import java.util.LinkedHashMap;
import org.ae2ts.ae2ts.crafting.EulerBatchDispatch;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import org.ae2ts.ae2ts.spatial.SpatialCraftingEngine;

/** Per-player bounded counters. No references to any grid, block entity or pattern survive the call. */
final class PlannerDispatchStats {
    private record Route(int provider, int pattern) {}
    private static final class Stats {
        final String name;
        long attempted, accepted, calls, refused, partial, skipped, peak;
        String last = "-", blocked = "-";
        Stats(String name) { this.name = name; }
    }
    private final LinkedHashMap<Route, Stats> routes = new LinkedHashMap<>();
    private boolean truncated;
    private int tick, initial, remaining, limitedTicks, lastLimited;
    private int activeTick, activeInitial, activeRemaining;
    private boolean dispatched;
    private boolean sampled;

    private static long add(long a, long b) { return a + Math.min(Long.MAX_VALUE - a, b); }

    void budget(int now, int offered, int used, boolean limited) {
        if (!sampled || now != tick) {
            tick = now;
            initial = remaining = offered;
            sampled = true;
        }
        remaining = Math.max(0, Math.min(remaining, offered) - used);
        // Waiting for a return can produce many later probes with no operations.
        if (used > 0) {
            dispatched = true;
            activeTick = now;
            activeInitial = initial;
            activeRemaining = remaining;
        }
        if (limited && lastLimited != now) {
            lastLimited = now;
            limitedTicks++;
        }
    }

    void record(Object provider, IPatternDetails pattern, long requested, long accepted, String reason) {
        if (provider instanceof EulerBatchDispatch.Receiver r) provider = r.routeKey();
        var route = new Route(System.identityHashCode(provider), pattern.hashCode());
        var stats = routes.get(route);
        if (stats == null) {
            if (routes.size() >= 64) { truncated = true; return; }
            String label = provider.getClass().getSimpleName();
            if (provider instanceof PatternProviderLogic logic) {
                var host = ((PatternProviderLogicAccessor)logic).ae2ts$getHost();
                label = host.getClass().getSimpleName() + "@" + host.getBlockEntity().getBlockPos().toShortString();
            } else if (provider instanceof SpatialCraftingEngine engine) {
                label = "空间阵列@" + engine.host().getBlockPos().toShortString();
            } else label += "#" + Integer.toHexString(route.provider());
            stats = new Stats(PlannerTrace.clean(label + " 输出=" + PlannerTrace.key(pattern.getPrimaryOutput().what())
                    + " 样板=" + Integer.toHexString(route.pattern())));
            routes.put(route, stats);
        }
        if (requested > 0) {
            stats.calls++;
            stats.attempted = add(stats.attempted, requested);
            stats.accepted = add(stats.accepted, accepted);
            stats.peak = Math.max(stats.peak, accepted);
            if (accepted == 0) stats.refused++;
            else if (accepted < requested) stats.partial++;
        } else stats.skipped++;
        stats.last = reason;
        if (requested == 0 || accepted < requested) stats.blocked = reason;
    }

    String export() {
        if (routes.isEmpty() && !sampled) return "";
        var text = new StringBuilder("\n=== 供应器发配统计（份） ===\n");
        if (dispatched) text.append("最近发配刻=").append(activeTick).append(" 操作额度=").append(activeInitial)
                .append(" 剩余并行=").append(activeRemaining).append('\n');
        if (sampled) text.append("最近调度刻=").append(tick).append(" 操作额度=").append(initial)
                .append(" 剩余并行=").append(remaining).append(" 触及调度时间限制的刻数=").append(limitedTicks).append('\n');
        for (var s : routes.values()) {
            if (text.length() >= 10600) { text.append("… 统计达到长度上限\n"); break; }
            text.append(s.name).append(" 请求=").append(s.attempted).append(" 接收=").append(s.accepted)
                    .append(" 峰值批量=").append(s.peak).append(" 调用=").append(s.calls).append(" 拒收=").append(s.refused)
                    .append(" 部分接收=").append(s.partial).append(" 跳过=").append(s.skipped)
                    .append(" 最近结果=").append(s.last).append(" 最近受限原因=").append(s.blocked).append('\n');
        }
        if (truncated) text.append("… 仅统计前 64 条供应器与样板组合\n");
        return text.toString();
    }
}
