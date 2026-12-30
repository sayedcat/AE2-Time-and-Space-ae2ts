package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor;
import org.ae2ts.ae2ts.mixin.CraftingTaskProgressAccessor;
import org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor;

import java.lang.ref.WeakReference;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.ae2ts.ae2ts.crafting.amount.PlannerTrace.*;

/** Server thread only. The newest confirmation owns the trace, not whichever CPU finishes last. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID)
public final class PlannerDebug {
    private static final Map<UUID, Session> LAST = new HashMap<>();
    private static final Map<UUID, Session> JOBS = new HashMap<>();
    private static final ThreadLocal<Click> CLICK = new ThreadLocal<>();
    private record Click(ServerPlayer player, String expression, boolean missing, boolean auto,
                         long nanos, Instant time) {}
    private PlannerDebug() {}

    public static void next(ServerPlayer player, OrderAmountNetwork.Request request, Runnable action) {
        var previous = CLICK.get();
        CLICK.set(new Click(player, request.expression(), request.missingOnly(), request.autoStart(),
                System.nanoTime(), Instant.now()));
        try { action.run(); }
        finally { if (previous == null) CLICK.remove(); else CLICK.set(previous); }
    }

    static final class Session {
        final MinecraftServer server;
        final PlannerTrace log;
        final PlannerDispatchStats routes = new PlannerDispatchStats();
        PlannerDelivery deliveries = new PlannerDelivery();
        WeakReference<CraftConfirmMenu> menu;
        WeakReference<Object> logic;
        WeakReference<ICraftingLink> externalLink;
        UUID job;
        int revision, lastSample, lastChange, lastReport, lastAccess;
        long dispatched, batches, sampledBatches, returns, sampledReturns;
        String lastProgress, lastPattern, lastReturn;
        boolean assisting;

        Session(ServerPlayer player, CraftConfirmMenu menu) {
            server = player.serverLevel().getServer();
            this.menu = new WeakReference<>(menu);
            var click = CLICK.get();
            if (click != null && click.player() != player) click = null;
            lastAccess = tick();
            log = new PlannerTrace(player.getGameProfile().getName(), player.level().dimension().location().toString(),
                    tick(), click == null ? System.nanoTime() : click.nanos(), click == null ? Instant.now() : click.time());
            event("NEXT", "下一页 menu=" + menu.containerId + " terminal=" + menu.getTarget().getClass().getSimpleName()
                    + (click != null ? " expression=" + clean(click.expression()) + " missingOnly=" + click.missing()
                    + " autoStart=" + click.auto() : " autoStart=" + menu.isAutoStart()));
        }
        int tick() { return server.getTickCount(); }
        void event(String phase, String text) { log.event(tick(), phase, text); }
        void note(String text) { event(null, text); }
        void fail(Throwable error) { end("FAILED", "异常 " + error(error)); }
        void end(String state, String text) {
            if (job != null) JOBS.remove(job, this);
            logic = null;
            externalLink = null;
            menu.clear();
            lastAccess = tick();
            log.finish(tick(), state, text);
        }

        void result(ExactCraftingPlan plan, String diagnostic, String details) {
            if (log.ended()) return;
            note(diagnostic);
            event("PREVIEW", "规划结果 目标=" + key(plan.output()) + " 数量=" + clean(plan.amount().display())
                    + " bytes=" + clean(plan.bytes().display()) + " simulation=" + plan.simulation()
                    + " multiplePaths=" + plan.multiplePaths() + " tasks=" + plan.tasks().size()
                    + " used=" + plan.used().size() + " missing=" + plan.missing().size()
                    + " emitted=" + plan.emitted().size() + " surplus=" + plan.surplus().size()
                    + " infiniteKeys=" + plan.infiniteKeys().size() + " scheduleParts=" + plan.schedule().size());
            log.details(details);
        }

        void observe(boolean force) {
            if ((logic == null && externalLink == null) || (!force && tick() - lastSample < 20)) return;
            lastSample = tick();
            try {
                String progress;
                if (externalLink != null) {
                    var link = externalLink.get();
                    if (link == null) {
                        end("UNTRACKED", "外部 CPU 已释放任务链接，无法确认最终结果 job=" + job);
                        return;
                    }
                    boolean cancelled = link.isCanceled();
                    if (cancelled || link.isDone()) {
                        finished(job, !cancelled);
                        return;
                    }
                    progress = "外部 CPU 任务未结束 job=" + job;
                } else {
                    var target = logic.get();
                    progress = target == null || !job.equals(linkId(target))
                            ? "CPU 暂不可见，等待原任务" : progress(target);
                }
                boolean changed = !progress.equals(lastProgress) || sampledBatches != batches || sampledReturns != returns;
                if (changed) lastChange = tick();
                if (force || changed || tick() - lastReport >= 200) {
                    lastReport = tick();
                    note("进度 " + progress + " 观测投料批次=" + batches + " 份数=" + dispatched
                            + (lastPattern == null ? "" : " 投料样本=" + lastPattern)
                            + " 回料次数=" + returns + (lastReturn == null ? "" : " 回料样本=" + lastReturn)
                            + (changed ? "" : " 无变化刻数=" + (tick() - lastChange)));
                }
                lastProgress = progress;
                sampledBatches = batches;
                sampledReturns = returns;
            } catch (RuntimeException | LinkageError e) {
                if (force) note("无法读取 CPU 进度 " + error(e));
            }
        }
    }

    static Session start(IActionSource source, AEKey key, ExactCount amount, boolean craftLess,
                         boolean exact, int branches, int queued) {
        if (source == null || !(source.player().orElse(null) instanceof ServerPlayer player)
                || !(player.containerMenu instanceof CraftConfirmMenu menu)) return null;
        var current = current(menu);
        if (current == null) {
            current = new Session(player, menu);
            var old = LAST.put(player.getUUID(), current);
            if (old != null && !old.log.ended()) old.end("REPLACED", "已有更新的时间规划");
        }
        current.event("QUEUED", "时间规划 revision=" + (++current.revision) + " target=" + key(key)
                + " amount=" + clean(amount.display()) + " route=" + (exact ? "exact" : "native-view")
                + " craftLess=" + craftLess + " branches=" + branches + " queuedJobs=" + queued);
        return current;
    }

    private static Session current(CraftConfirmMenu menu) {
        if (!(menu.getPlayer() instanceof ServerPlayer player)) return null;
        var session = LAST.get(player.getUUID());
        return session != null && session.menu.get() == menu && !session.log.ended() ? session : null;
    }

    public static void note(CraftConfirmMenu menu, String message) {
        var current = current(menu);
        if (current != null) current.note(message);
    }
    public static void failed(CraftConfirmMenu menu, Throwable error) {
        var current = current(menu);
        if (current != null) current.fail(error);
    }
    public static void closed(CraftConfirmMenu menu, boolean back) {
        var current = current(menu);
        if (current != null && !current.assisting && !current.log.in("RUNNING")) {
            if (!menu.isValidMenu()) current.end("INVALID", "确认界面失效或网络断开");
            else current.end("CANCELLED", back ? "玩家返回数量页，取消本次规划" : "确认界面关闭，订单未提交");
        }
    }
    public static void submitting(CraftConfirmMenu menu, ICraftingCPU selected) {
        var current = current(menu);
        if (current == null) return;
        current.event("SUBMIT", "开始合成 autoStart=" + menu.isAutoStart() + " selected="
                + (selected == null ? "自动" : cpuLabel(selected)));
    }
    private static String cpuLabel(ICraftingCPU cpu) {
        try {
            var name = cpu.getName();
            return cpu.getClass().getSimpleName() + " name=" + (name == null ? "-" : clean(name.getString()))
                    + " bytes=" + cpu.getAvailableStorage() + " coProcessors=" + cpu.getCoProcessors();
        } catch (RuntimeException | LinkageError unsupported) { return cpu.getClass().getName(); }
    }
    public static void branch(CraftConfirmMenu menu, AEKey pattern, AEKey output, ExactCount count) {
        var session = current(menu);
        if (session != null) session.note("调整分支样板 " + key(pattern) + " 输出=" + key(output) + " 次数=" + clean(count.display()));
    }
    public static void submitted(CraftConfirmMenu menu, ICraftingSubmitResult result) {
        var session = current(menu);
        if (session == null) return;
        if (result.successful()) {
            if (session.job == null) {
                if (result.link() != null) {
                    session.externalLink = new WeakReference<>(result.link());
                    session.job = result.link().getCraftingID();
                    JOBS.put(session.job, session);
                    session.event("RUNNING", "提交成功 job=" + session.job);
                } else session.end("UNTRACKED", "提交成功，外部 CPU 未提供可跟踪的任务编号");
            }
        } else {
            var detail = result.errorDetail();
            String info = detail instanceof GenericStack item ? key(item.what()) + " × " + item.amount()
                    : detail instanceof UnsuitableCpus ? detail.toString() : "-";
            session.event("REJECTED", "提交失败 error=" + result.errorCode() + " detail=" + clean(info));
        }
    }

    // Stage the simulated steps privately. Only a committed direct settlement publishes them.
    public static final class Settlement {
        private final Session session;
        private final PlannerDelivery pending = new PlannerDelivery();
        private Settlement(Session session) { this.session = session; }
        public void step(Object provider, IPatternDetails pattern, ExactCount count, appeng.api.stacks.KeyCounter inputs) {
            PlannerDelivery.settled(session, pending, provider, pattern, count, inputs);
        }
    }
    public static Settlement settlement(IActionSource source) {
        if (!(source.player().orElse(null) instanceof ServerPlayer player)
                || !(player.containerMenu instanceof CraftConfirmMenu menu)) return null;
        var session = current(menu);
        return session == null ? null : new Settlement(session);
    }
    public static void settled(IActionSource source, ExactCraftingPlan plan, Map<IPatternDetails, ?> providers, Settlement steps) {
        if (!(source.player().orElse(null) instanceof ServerPlayer player)
                || !(player.containerMenu instanceof CraftConfirmMenu menu)) return;
        var session = current(menu);
        if (session == null) return;
        if (steps != null && steps.session == session) session.deliveries = steps.pending;
        try {
            plan.tasks().forEach((pattern, count) -> {
                long copies = count.transferAmount(Long.MAX_VALUE);
                session.routes.record(providers.get(pattern), pattern, copies, copies, "空间阵列直接结算");
                recordDispatch(session, pattern, copies);
            });
        } catch (RuntimeException | LinkageError ignored) {}
    }
    public static void spatial(UUID id, Object provider, IPatternDetails pattern, ExactCount count, appeng.api.stacks.KeyCounter inputs) {
        var session = tracking(id);
        if (session == null) return;
        try {
            long settled = count.transferAmount(Long.MAX_VALUE);
            route(id, provider, pattern, settled, settled, "空间阵列直接结算");
            PlannerDelivery.settled(session, session.deliveries, provider, pattern, count, inputs);
            dispatch(id, pattern, settled);
        } catch (RuntimeException | LinkageError ignored) {}
    }
    public static void instant(CraftConfirmMenu menu, boolean success) {
        var current = current(menu);
        if (current == null) return;
        if (success) current.end("COMPLETED", "空间阵列直接结算完成");
        else current.event("REJECTED", "空间阵列无法直接结算");
    }

    public static void assist(CraftConfirmMenu menu, Map<? extends AEKey,Long> needs, int prerequisites) {
        var current = current(menu);
        if (current == null) return;
        current.assisting = true;
        current.event("MEMORY", "记忆辅助 缺料种类=" + needs.size() + " 前置订单=" + prerequisites);
        needs.entrySet().stream().limit(32).forEach(e -> current.note("记忆补料 " + key(e.getKey()) + " × " + e.getValue()));
    }
    public static void assistanceStopped(ServerPlayer player, Throwable failure) {
        var current = LAST.get(player.getUUID());
        if (current == null || !current.assisting || current.log.ended()) return;
        if (failure == null) current.end("CANCELLED", "记忆辅助中止，终端已关闭或不可用");
        else current.fail(failure);
    }
    public static void resume(ServerPlayer player, CraftConfirmMenu menu) {
        var current = LAST.get(player.getUUID());
        if (current == null || !current.assisting || current.log.ended()) return;
        current.menu = new WeakReference<>(menu);
        current.assisting = false;
        current.event("REPLAN", "记忆辅助完成，重新规划");
    }

    private static UUID linkId(Object logic) {
        var link = logic instanceof CraftingCpuLogic nativeLogic ? nativeLogic.getLastLink()
                : (ICraftingLink) MachineReflection.call(logic, "getLastLink");
        return link == null ? null : link.getCraftingID();
    }
    public static void attached(Object logic, IActionSource source) {
        if (LAST.isEmpty() || source == null || !(source.player().orElse(null) instanceof ServerPlayer player)
                || !(player.containerMenu instanceof CraftConfirmMenu menu)) return;
        var session = current(menu);
        if (session == null || !session.log.in("SUBMIT")) return;
        try {
            var id = linkId(logic);
            if (id == null) return;
            session.job = id;
            session.logic = new WeakReference<>(logic);
            JOBS.put(id, session);
            session.event("RUNNING", "CPU 接单 job=" + id + " logic=" + logic.getClass().getName()
                    + " ledger=" + (ExactCpuJob.get(logic) == null ? "native" : "exact"));
            session.note("实际 CPU " + cpuLabel(ExactCpuJob.cpu(logic)));
            session.observe(true);
        } catch (RuntimeException | LinkageError unsupported) {
            session.note("CPU 接单信息不可用 " + error(unsupported));
        }
    }
    private static String progress(Object logic) {
        var exact = ExactCpuJob.get(logic);
        StringBuilder out = new StringBuilder();
        if (exact != null) {
            out.append("remaining=").append(clean(exact.remaining.display())).append(" tasks=").append(exact.tasks.size())
                    .append(" waiting=").append(exact.waiting.size()).append(" stored=").append(exact.inventory.size())
                    .append(" internal=").append(exact.internalSettlement).append(" dispatchFailed=").append(exact.dispatchFailed)
                    .append(" recovering=").append(exact.recovering);
            if (!exact.tasks.isEmpty()) {
                var entry = exact.tasks.entrySet().iterator().next();
                out.append(" 待投=").append(key(entry.getKey().getPrimaryOutput().what())).append('×')
                        .append(clean(entry.getValue().display()));
            }
            int i = 0;
            for (var entry : exact.waiting.entrySet()) {
                if (++i > 3) break;
                out.append(" 等待=").append(key(entry.getKey())).append('×').append(clean(entry.getValue().display()));
            }
        } else if (logic instanceof CraftingCpuLogic nativeLogic) {
            var job = (ExecutingCraftingJobAccessor) ((CraftingCpuLogicAccessor) nativeLogic).ae2ts$getJob();
            if (job == null) return "CPU 已释放";
            out.append("remaining=").append(job.ae2ts$getRemainingAmount()).append(" tasks=").append(job.ae2ts$getTasks().size())
                    .append(" suspended=").append(nativeLogic.isJobSuspended());
            if (!job.ae2ts$getTasks().isEmpty()) {
                var entry = job.ae2ts$getTasks().entrySet().iterator().next();
                out.append(" 待投=").append(key(entry.getKey().getPrimaryOutput().what())).append('×')
                        .append(((CraftingTaskProgressAccessor) entry.getValue()).ae2ts$getValue());
            }
            int i = 0;
            for (var entry : job.ae2ts$getWaitingFor().list) {
                if (++i > 3) break;
                out.append(" 等待=").append(key(entry.getKey())).append('×').append(entry.getLongValue());
            }
        } else {
            var status = ExactCpuJob.cpu(logic).getJobStatus();
            if (status != null) out.append("progress=").append(status.progress()).append('/').append(status.totalItems());
        }
        return out.toString();
    }
    static Session tracking(UUID id) {
        return id == null || JOBS.isEmpty() ? null : JOBS.get(id);
    }
    public static void route(UUID id, Object provider, IPatternDetails pattern, long requested, long accepted, String reason) {
        if (JOBS.isEmpty() || id == null) return;
        var session = JOBS.get(id);
        if (session == null) return;
        try { session.routes.record(provider, pattern, requested, accepted, reason); }
        catch (RuntimeException | LinkageError ignored) {}
    }
    public static void budget(UUID id, int offered, int used, boolean limited) {
        if (JOBS.isEmpty() || id == null) return;
        var session = JOBS.get(id);
        if (session != null) session.routes.budget(session.tick(), offered, used, limited);
    }
    public static void dispatch(UUID id, IPatternDetails pattern, long copies) {
        if (JOBS.isEmpty() || id == null || copies <= 0) return;
        var session = JOBS.get(id);
        if (session == null) return;
        recordDispatch(session, pattern, copies);
    }
    private static void recordDispatch(Session session, IPatternDetails pattern, long copies) {
        session.batches++;
        session.dispatched += Math.min(Long.MAX_VALUE - session.dispatched, copies);
        if (session.batches <= 12 || (session.batches & 255) == 0) {
            try {
                session.lastPattern = key(pattern.getPrimaryOutput().what());
                if (session.batches <= 12) session.note("投料 输出=" + session.lastPattern + " 份数=" + copies);
            } catch (RuntimeException | LinkageError ignored) { session.lastPattern = "?"; }
        }
    }
    public static void returned(Object logic, AEKey key, long amount) {
        if (JOBS.isEmpty() || amount <= 0) return;
        try {
            var session = JOBS.get(linkId(logic));
            if (session == null) return;
            session.returns++;
            if (session.returns <= 12 || (session.returns & 255) == 0) {
                session.lastReturn = key(key) + "×" + amount;
                if (session.returns <= 12) session.note("CPU 回料 " + session.lastReturn);
            }
        } catch (RuntimeException | LinkageError ignored) {}
    }
    public static void manualCancel(ICraftingCPU cpu) {
        if (JOBS.isEmpty() || cpu == null) return;
        try {
            var session = JOBS.get(linkId(ExactCpuJob.logic(cpu)));
            if (session != null) session.note("玩家在合成状态界面点击取消");
        } catch (RuntimeException | LinkageError ignored) {}
    }
    public static void immediate(UUID job) {
        var session = JOBS.get(job);
        if (session != null) session.note("请求瞬发执行，切换内部结算");
    }
    public static void suspended(Object logic, boolean suspended) {
        if (JOBS.isEmpty()) return;
        try {
            var session = JOBS.get(linkId(logic));
            if (session != null) session.note(suspended ? "CPU 暂停" : "CPU 继续");
        } catch (RuntimeException | LinkageError ignored) {}
    }
    public static UUID finishing(Object logic) {
        if (JOBS.isEmpty()) return null;
        try {
            var id = linkId(logic);
            var session = JOBS.get(id);
            if (session == null) return null;
            session.observe(true);
            return id;
        } catch (RuntimeException | LinkageError ignored) { return null; }
    }
    public static void finished(UUID id, boolean success) {
        if (id == null) return;
        var session = JOBS.get(id);
        if (session != null) session.end(success ? "COMPLETED" : "CANCELLED",
                (success ? "合成完成" : "CPU 任务已取消") + " job=" + id
                        + " 观测投料批次=" + session.batches + " 份数=" + session.dispatched);
    }

    public static String report(ServerPlayer player) {
        var session = LAST.get(player.getUUID());
        if (session == null || session.server != player.serverLevel().getServer()) return "";
        if (!session.log.ended()) session.observe(true);
        return session.log.export(session.tick()) + session.routes.export() + session.deliveries.export();
    }

    @SubscribeEvent public static void monitor(ServerTickEvent.Post event) {
        int tick = event.getServer().getTickCount();
        if (tick % 20 != 0) return;
        // Polling an external link can finish its session and remove it from JOBS.
        if (!JOBS.isEmpty()) for (var session : java.util.List.copyOf(JOBS.values())) session.observe(false);
        if (tick % 1200 != 0) return;
        LAST.entrySet().removeIf(e -> {
            var session = e.getValue();
            if (event.getServer().getPlayerList().getPlayer(e.getKey()) != null) {
                session.lastAccess = tick;
                return false;
            }
            if (tick - session.lastAccess < 12000) return false;
            if (session.job != null) JOBS.remove(session.job, session);
            return true;
        });
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        LAST.clear();
        JOBS.clear();
        CLICK.remove();
    }
}
