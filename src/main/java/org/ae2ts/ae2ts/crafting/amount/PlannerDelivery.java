package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.helpers.patternprovider.PatternProviderLogic;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.crafting.EulerBatchDispatch;
import org.ae2ts.ae2ts.mixin.PatternProviderLogicAccessor;
import org.ae2ts.ae2ts.spatial.SpatialCraftingEngine;

import java.util.*;
import java.util.function.Supplier;

import static org.ae2ts.ae2ts.crafting.amount.PlannerTrace.*;

/** One bounded journal per order. Live objects exist only inside the synchronous handoff. */
public final class PlannerDelivery {
    private static final int SETTINGS = 512 * 1024, HEAD = 384 * 1024, TAIL = 1536 * 1024;
    private static final ThreadLocal<Push> CURRENT = new ThreadLocal<>();
    private final Map<String, String> settings = new LinkedHashMap<>();
    private final StringBuilder first = new StringBuilder();
    private final ArrayDeque<String> recent = new ArrayDeque<>();
    private int configChars, recentChars;
    private long sequence, omitted, errors;
    private boolean full;

    private String ref(String type, String value) {
        var name = type + " " + value;
        String ref = settings.get(name);
        if (ref == null) {
            if (configChars + name.length() + 16 > SETTINGS) {
                full = true;
                return type + "{" + clean(value) + "}";
            }
            ref = type + (settings.size() + 1);
            settings.put(name, ref);
            configChars += name.length() + 16;
        }
        return ref;
    }

    private void append(String line) {
        if (line.length() > 16384) line = line.substring(0, 16384) + " …本条截断";
        line += "\n";
        if (first.length() + line.length() <= HEAD && recent.isEmpty()) first.append(line);
        else {
            recent.addLast(line);
            recentChars += line.length();
            while (recentChars > TAIL) {
                recentChars -= recent.removeFirst().length();
                omitted++;
            }
        }
    }

    String export() {
        if (sequence == 0 && errors == 0) return "";
        var text = new StringBuilder("\n=== 投料设置快照（编号按内容复用，槽位从 1 开始） ===\n");
        settings.forEach((name, id) -> text.append(id).append("  ").append(name.substring(name.indexOf(' ') + 1)).append('\n'));
        if (full) text.append("… 设置表已满，新增设置随记录简写\n");
        text.append("\n=== 逐笔投料（UTC，时间相对下一页，材料为 AE 原始单位） ===\n")
                .append("交接编号数=").append(sequence).append(" 记录异常=").append(errors).append('\n').append(first);
        if (omitted != 0) text.append("… 中间省略 ").append(omitted).append(" 条投料记录 …\n");
        recent.forEach(text::append);
        return text.toString();
    }

    private static String contents(KeyCounter amounts, long copies) {
        var out = new StringBuilder("[");
        for (var entry : amounts) {
            if (entry.getLongValue() <= 0) continue;
            if (out.length() > 7900) { out.append("…截断"); break; }
            if (out.length() > 1) out.append(", ");
            out.append(key(entry.getKey())).append('×').append(Math.multiplyExact(entry.getLongValue(), copies));
        }
        return out.append(']').toString();
    }

    private static final class Push {
        final PlannerDebug.Session session;
        final Object provider;
        final KeyCounter unit = new KeyCounter();
        final long request;
        final String source, pattern, slots;
        String destination, delivered;
        String route;
        String buffer = "";
        boolean split;

        Push(PlannerDebug.Session session, Object provider, IPatternDetails pattern, KeyCounter[] slots, long request) {
            this.session = session;
            this.provider = provider instanceof EulerBatchDispatch.Receiver receiver ? receiver.routeKey() : provider;
            this.request = request;
            for (var slot : slots) if (slot != null) unit.addAll(slot);
            source = PlannerSettings.provider(this.provider);
            this.pattern = PlannerSettings.pattern(pattern);
            if (this.provider instanceof SpatialCraftingEngine engine)
                destination = "阵列内部 " + PlannerSettings.location(engine.host(), null);
            this.slots = PlannerSettings.slots(this.provider, pattern);
        }

        String route() {
            if (route == null) {
                var log = session.deliveries;
                route = "D" + (++log.sequence) + " " + log.ref("供应器", source) + " " + log.ref("样板", pattern);
            }
            return route;
        }

        void finish(long accepted) {
            if (accepted == 0 && !split) return;
            var log = session.deliveries;
            String prefix = session.log.timestamp(session.tick()) + " " + route() + slots + " 请求份数=" + request;
            if (accepted <= 0 || accepted > request) {
                log.append(prefix + " 交接结果不确定" + (destination == null ? "" : " 目标=" + destination));
                return;
            }
            String count = " 接收份数=" + accepted;
            if (split) log.append(prefix + count + " 分投合计=" + contents(unit, accepted));
            else if (destination == null) log.append(prefix + count + " 目标未公开，仅确认供应器接收=" + contents(unit, accepted));
            else log.append(prefix + count + " 目标=" + destination + " 送达=" + (delivered == null ? contents(unit, accepted) : delivered) + buffer);
        }
    }

    /** A boolean transfers all or none. The batch APIs return the number of refused copies. */
    public static <T> T observe(UUID job, Object provider, IPatternDetails pattern, KeyCounter[] unit,
                                long copies, Supplier<T> action) {
        var session = PlannerDebug.tracking(job);
        var previous = CURRENT.get();
        if (session == null && previous == null) return action.get();
        Push push = null;
        if (session != null) {
            try { push = new Push(session, provider, pattern, unit, copies); }
            catch (RuntimeException | LinkageError ignored) { session.deliveries.errors++; }
        }
        if (push == null) CURRENT.remove(); else CURRENT.set(push);
        T result = null;
        try {
            result = action.get();
            return result;
        } finally {
            if (previous == null) CURRENT.remove(); else CURRENT.set(previous);
            if (push != null) {
                try {
                    push.finish(result instanceof Boolean ok ? (ok ? copies : 0)
                            : result instanceof Long left && left >= 0 && left <= copies ? copies - left : -1);
                } catch (RuntimeException | LinkageError ignored) { session.deliveries.errors++; }
            }
        }
    }

    public static void machine(Object provider, BlockEntity target, Direction face) {
        var push = CURRENT.get();
        if (push == null || push.provider != provider) return;
        try { push.destination = PlannerSettings.location(target, face); }
        catch (RuntimeException | LinkageError ignored) { push.session.deliveries.errors++; }
    }

    /** Pending inventories hold only opaque identifiers. No reference back to the player or session. */
    public record Pending(UUID job, String route, String target) {
        public void sent(AEKey what, long amount) {
            if (amount <= 0) return;
            var session = PlannerDebug.tracking(job);
            if (session == null) return;
            try {
                session.deliveries.append(session.log.timestamp(session.tick()) + " " + route + " 缓冲补投 目标=" + target
                        + " 送达=[" + key(what) + "×" + amount + "]");
            } catch (RuntimeException | LinkageError ignored) { session.deliveries.errors++; }
        }
    }

    public static Direction advancedDirection(Object provider) {
        var push = CURRENT.get();
        if (push == null || push.provider != provider) return null;
        try { return (Direction) org.ae2ts.ae2ts.crafting.MachineReflection.get(provider, "sendDirection"); }
        catch (RuntimeException | LinkageError ignored) { push.session.deliveries.errors++; return null; }
    }

    public static Pending adjacent(Object provider, Direction direction, boolean inventory) {
        var push = CURRENT.get();
        if (push == null || push.provider != provider || direction == null) return null;
        try {
            var access = provider instanceof PatternProviderLogicAccessor accessor ? accessor : null;
            var host = access == null ? PlannerSettings.advancedHost(provider) : access.ae2ts$getHost().getBlockEntity();
            push.destination = PlannerSettings.location(host.getLevel(), host.getBlockPos().relative(direction),
                    inventory && access == null ? null : direction.getOpposite());
            if (!inventory) return null;
            if (access == null) push.destination += " 默认接收面=" + direction.getOpposite();
            @SuppressWarnings("unchecked")
            var queue = access != null ? access.ae2ts$getSendList() : (List<GenericStack>)
                    org.ae2ts.ae2ts.crafting.MachineReflection.get(provider, "sendList");
            if (!queue.isEmpty()) {
                // The synchronous retry has already run. Subtract only what is still in AE's send list.
                var held = new KeyCounter();
                for (var stack : queue) held.add(stack.what(), stack.amount());
                var sent = new KeyCounter();
                for (var entry : push.unit)
                    sent.set(entry.getKey(), Math.multiplyExact(entry.getLongValue(), push.request));
                for (var entry : held) sent.remove(entry.getKey(), entry.getLongValue());
                push.buffer = " 暂存=" + contents(held, 1);
                push.delivered = contents(sent, 1);
                return new Pending(push.session.job, push.route(), push.destination);
            }
        } catch (RuntimeException | LinkageError ignored) { push.session.deliveries.errors++; }
        return null;
    }

    public static void lightning(Object target, net.minecraft.server.level.ServerLevel level, Object result) {
        var push = CURRENT.get();
        if (push == null || !(push.provider instanceof PatternProviderLogic)
                || !push.provider.getClass().getName().startsWith("com.moakiee.ae2lt.")) return;
        try {
            int copies = (int) result.getClass().getMethod("acceptedCopies").invoke(result);
            if (copies <= 0) return;
            var pos = (net.minecraft.core.BlockPos) target.getClass().getMethod("pos").invoke(target);
            var face = (Direction) target.getClass().getMethod("boundFace").invoke(target);
            String destination = PlannerSettings.location(level, pos, face);
            var sent = new KeyCounter();
            for (var entry : push.unit) sent.set(entry.getKey(), Math.multiplyExact(entry.getLongValue(), copies));
            var held = new KeyCounter();
            for (var value : (List<?>) result.getClass().getMethod("overflow").invoke(result)) {
                var stack = (GenericStack) value;
                held.add(stack.what(), stack.amount());
                sent.remove(stack.what(), stack.amount());
            }
            push.split = true;
            push.session.deliveries.append(push.session.log.timestamp(push.session.tick()) + " " + push.route()
                    + " 目标=" + destination + " 分投份数=" + copies + " 送达=" + contents(sent, 1)
                    + (held.isEmpty() ? "" : " 暂存=" + contents(held, 1)));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { push.session.deliveries.errors++; }
    }

    public static Pending queued(Object provider, BlockEntity be, Direction face, KeyCounter assigned) {
        var push = CURRENT.get();
        if (push == null || push.provider != provider) return null;
        try {
            String target = PlannerSettings.location(be, face);
            push.split = true;
            push.session.deliveries.append(push.session.log.timestamp(push.session.tick()) + " " + push.route()
                    + " 目标=" + target + " 分配入缓冲=" + contents(assigned, 1));
            return new Pending(push.session.job, push.route(), target);
        } catch (RuntimeException | LinkageError ignored) { push.session.deliveries.errors++; return null; }
    }

    static void settled(PlannerDebug.Session session, PlannerDelivery log, Object provider, IPatternDetails pattern, ExactCount count, KeyCounter inputs) {
        if (session == null) return;
        try {
            var out = new StringBuilder(session.log.timestamp(session.tick())).append(" D").append(++log.sequence)
                    .append(' ').append(log.ref("供应器", PlannerSettings.provider(provider)))
                    .append(' ').append(log.ref("样板", PlannerSettings.pattern(pattern)))
                    .append(" 空间阵列内部直接结算 份数=").append(clean(count.display())).append(" 折算输入=[");
            for (var entry : inputs) {
                if (out.length() > 7900) { out.append("…截断"); break; }
                out.append(key(entry.getKey())).append('×').append(clean(count.multiply(entry.getLongValue()).display())).append(' ');
            }
            log.append(out.append(']').toString());
        } catch (RuntimeException | LinkageError ignored) { log.errors++; }
    }
}
