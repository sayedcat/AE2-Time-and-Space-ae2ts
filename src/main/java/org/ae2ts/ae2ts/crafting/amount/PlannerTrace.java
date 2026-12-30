package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.neoforged.fml.ModList;
import org.ae2ts.ae2ts.Config;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bounded per-order text. Never retain a plan, a pattern, a player's inventory or a live grid. */
final class PlannerTrace {
    private static final int HEAD = 16384, TAIL = 32768, DETAILS = 64000;
    private final StringBuilder first = new StringBuilder();
    private final ArrayDeque<String> recent = new ArrayDeque<>();
    private final long startNanos;
    private final int startTick;
    private final String header;
    private int recentSize, dropped, sequence;
    private String details = "";
    private String state = "PLANNING";
    private long endNanos;
    private int endTick;

    PlannerTrace(String player, String dimension, int tick, long nanos, Instant time) {
        startTick = tick;
        startNanos = nanos;
        header = "AE2TS / TimePlanner.log   UTF-8   format=2\n"
                + "trace=" + UUID.randomUUID() + "  玩家=" + clean(player) + "  维度=" + dimension + "\n"
                + "开始=" + time + "  serverTick=" + tick + "  AE2TS=" + version("ae2ts")
                + "  AE2=" + version("ae2") + "  NeoForge=" + version("neoforge")
                + "  Minecraft=" + version("minecraft") + "  Java=" + Runtime.version().feature() + "\n"
                + "规划限制 snapshotKeys=" + Config.exactPlannerMaxSnapshotKeys + " visits=" + Config.exactPlannerMaxVisits
                + " treeNodes=" + Config.exactPlannerMaxTreeNodes + " seconds=" + Config.exactPlannerMaxSeconds
                + " jointEnabled=" + !Boolean.getBoolean("ae2ts.disableJointPlanner") + "\n";
    }

    private static String version(String id) {
        return ModList.get().getModContainerById(id).map(m -> m.getModInfo().getVersion().toString()).orElse("?");
    }

    static String clean(String text) {
        if (text == null) return "-";
        return limit(text, 512).replace('\r', ' ').replace('\n', ' ').replace('\0', ' ').replace('\t', ' ');
    }

    private static String limit(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    static String key(AEKey key) {
        if (key == null) return "-";
        try {
            return key.getType().getId() + "/" + key.getId() + "#" + Integer.toHexString(key.hashCode());
        } catch (RuntimeException unsupported) {
            return key.getClass().getName();
        }
    }

    static String error(Throwable failure) {
        var cause = failure;
        for (int i = 0; i < 4 && cause.getCause() != null; i++) cause = cause.getCause();
        var frames = cause.getStackTrace();
        return cause.getClass().getName() + " " + clean(cause.getMessage())
                + (frames.length == 0 ? "" : " at " + frames[0]);
    }

    boolean ended() { return endNanos != 0; }
    String timestamp(int tick) {
        return Instant.ofEpochMilli(System.currentTimeMillis()) + " [+" + (tick - startTick) + "t +"
                + (System.nanoTime() - startNanos) / 1_000_000 + "ms]";
    }
    boolean in(String phase) { return state.equals(phase); }

    void event(int tick, String phase, String message) {
        if (ended()) return;
        if (phase != null) state = phase;
        String line = (++sequence) + " [+" + (tick - startTick) + "t +" + (System.nanoTime() - startNanos) / 1_000_000
                + "ms] [" + state + "] " + clean(message) + "\n";
        if (first.length() + line.length() <= HEAD && recent.isEmpty()) {
            first.append(line);
        } else {
            recent.addLast(line);
            recentSize += line.length();
            while (recentSize > TAIL) {
                recentSize -= recent.removeFirst().length();
                dropped++;
            }
        }
    }

    void finish(int tick, String phase, String message) {
        if (ended()) return;
        event(tick, phase, message);
        endTick = tick;
        endNanos = System.nanoTime();
    }

    String export(int tick) {
        long elapsed = (ended() ? endNanos : System.nanoTime()) - startNanos;
        var text = new StringBuilder(header).append("状态=").append(state)
                .append(ended() ? "  已结束" : "  进行中快照").append("  耗时=")
                .append(elapsed / 1_000_000).append("ms  游戏刻=").append((ended() ? endTick : tick) - startTick)
                .append("  导出=").append(Instant.now()).append('\n')
                .append("数量采用 AE 原始单位，# 后为本次运行内的键哈希。时间轴按服务端接收与处理事件记录。\n\n")
                .append("=== 时间轴 ===\n").append(first);
        if (dropped != 0) text.append("… 中间省略 ").append(dropped).append(" 条事件，保留起点和最近进展 …\n");
        recent.forEach(text::append);
        return text.append(details).toString();
    }

    void details(String text) { details = text; }

    // Build the longer tables on the existing calculation worker using its immutable snapshot.
    static String describe(ExactCraftingPlan plan, ExactCraftingPlanner.Snapshot snapshot, int revision) {
        var out = new StringBuilder("\n=== 规划明细 revision=" + revision + " ===\n");
        try {
            resources(out, "缺失", plan.missing(), snapshot);
            resources(out, "库存预留需求", plan.used(), snapshot);
            resources(out, "外部供给", plan.emitted(), snapshot);
            resources(out, "结余", plan.surplus(), snapshot);
            resources(out, "无限源补足", plan.infiniteCompletion(), snapshot);
            out.append("样板任务 × ").append(plan.tasks().size()).append('\n');
            int index = 0;
            for (var e : plan.tasks().entrySet()) {
                if (++index > 192 || out.length() >= DETAILS) { out.append("… 样板清单截断\n"); break; }
                var pattern = e.getKey();
                out.append("  P").append(index).append(" 次数=").append(clean(e.getValue().display()))
                        .append(" 类型=").append(pattern.getClass().getSimpleName()).append(" 输入候选=[");
                int slot = 0;
                for (var input : pattern.getInputs()) {
                    if (slot++ >= 16) { out.append("…"); break; }
                    out.append(input.getMultiplier()).append("×(");
                    int option = 0;
                    var candidates = snapshot.templates(input);
                    if (candidates == null) candidates = input.getPossibleInputs();
                    for (var stack : candidates) {
                        if (option++ >= 3) { out.append("…"); break; }
                        stack(out, stack);
                    }
                    out.append(") ");
                }
                out.append("] 输出=[");
                int count = 0;
                for (var stack : pattern.getOutputs()) {
                    if (++count > 12) { out.append("…"); break; }
                    stack(out, stack);
                }
                out.append("]\n");
            }
            if (!plan.schedule().isEmpty()) {
                out.append("有序执行（循环不展开）\n");
                schedule(out, plan.schedule(), 0, new int[]{128});
            }
        } catch (RuntimeException | LinkageError failed) {
            out.append("明细读取受限 ").append(error(failed)).append('\n');
        }
        return limit(out.toString(), DETAILS) + (out.length() > DETAILS ? "\n… 明细达到长度上限\n" : "");
    }

    private static void stack(StringBuilder out, GenericStack stack) {
        if (stack != null) out.append(key(stack.what())).append('×').append(stack.amount()).append(' ');
    }

    private static void resources(StringBuilder out, String title, Map<AEKey, ExactCount> counts,
                                  ExactCraftingPlanner.Snapshot snapshot) {
        if (counts.isEmpty()) return;
        out.append(title).append(" × ").append(counts.size()).append('\n');
        int lines = 0;
        for (var e : counts.entrySet()) {
            if (++lines > 128 || out.length() >= DETAILS) { out.append("… 材料清单截断\n"); break; }
            var key = e.getKey();
            out.append("  ").append(key(key)).append(" 数量=").append(clean(e.getValue().display()))
                    .append(" 可用=").append(snapshot.available(key)).append(" 候选样板=")
                    .append(snapshot.patterns(key).size()).append(" 可外供=").append(snapshot.canEmit(key)).append('\n');
        }
    }

    private static void schedule(StringBuilder out, List<ExactSchedule.Part> parts, int depth, int[] budget) {
        for (var part : parts) {
            if (budget[0] <= 0) return;
            if (--budget[0] == 0 || out.length() >= DETAILS) { out.append("… 步骤截断\n"); return; }
            out.append("  ".repeat(depth + 1)).append(clean(part.count().display())).append(" × ");
            IPatternDetails pattern = part.pattern();
            if (pattern != null) out.append(key(pattern.getPrimaryOutput().what())).append('\n');
            else {
                out.append("重复\n");
                if (depth < 10) schedule(out, part.body(), depth + 1, budget);
                else out.append("… 嵌套截断\n");
            }
        }
    }
}
