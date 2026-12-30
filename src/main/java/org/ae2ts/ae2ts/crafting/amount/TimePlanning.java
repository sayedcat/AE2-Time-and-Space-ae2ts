package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.ae2ts.ae2ts.Ae2ts;

import java.util.ArrayDeque;
import java.util.concurrent.*;
import java.util.function.Supplier;

@EventBusSubscriber(modid=Ae2ts.MOD_ID)
public final class TimePlanning {
    private static final ArrayDeque<Job<?>> JOBS=new ArrayDeque<>();
    private static final ThreadLocal<Boolean> BYPASS=ThreadLocal.withInitial(()->false);
    private TimePlanning() {}
    public static int state(Future<?> future){return future instanceof Job<?> job&&job.timePlanning&&!job.lostCpu?(job.usingFallback?3:job.running==null?1:2):0;}
    /** Only registered, online AE2TS clusters on this grid qualify. Busy CPUs still count. */
    public static boolean available(IGrid grid) {
        if (grid == null) return false;
        for (var cpu : grid.getCraftingService().getCpus()) {
            if (cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster cluster
                    && org.ae2ts.ae2ts.crafting.CpuDispatchCapacity.isAe2tsCpu(cpu)
                    && !cluster.isDestroyed() && cluster.isActive() && cluster.getGrid() == grid) return true;
        }
        return false;
    }
    public static boolean bypass() { return BYPASS.get(); }
    public static PlanCycleGraph relationships(Future<?> future,ExactCraftingPlan plan){
        return future instanceof Job<?> job&&job.relationships!=null?job.relationships:PlanCycleGraph.from(plan);
    }
    public static Future<ICraftingPlan> submit(IGrid grid,IActionSource source,Level level,AEKey key,long amount,CalculationStrategy strategy,
            Supplier<Future<ICraftingPlan>> original) {
        if (!available(grid)) return original.get();
        return enqueue(grid,source,level,key,ExactCount.of(amount),
                plan->{
                    try{return new TimePlan(ExactPlanBridge.nativeView(plan),plan);}
                    catch(IllegalArgumentException overflow){throw new CapacityExceeded(overflow);}
                },original,strategy==CalculationStrategy.CRAFT_LESS,true);
    }
    public static Future<ExactCraftingPlan> submitExact(IGrid grid,IActionSource source,Level level,AEKey key,
            ExactCount amount) {
        return submitExact(grid,source,level,key,amount,true);
    }
    public static Future<ExactCraftingPlan> submitExact(IGrid grid,IActionSource source,Level level,AEKey key,
            ExactCount amount,boolean timePlanning){return submitExact(grid,source,level,key,amount,timePlanning,java.util.Map.of());}
    public static Future<ExactCraftingPlan> submitExact(IGrid grid,IActionSource source,Level level,AEKey key,ExactCount amount,boolean timePlanning,
            java.util.Map<appeng.api.stacks.AEItemKey,ExactCount> branches){
        if (!timePlanning || !available(grid))
            return CompletableFuture.failedFuture(new IllegalStateException("No online AE2TS CPU on this network"));
        return enqueue(grid,source,level,key,amount,plan->plan,null,false,true,branches);
    }
    private static <T> Future<T> enqueue(IGrid grid,IActionSource source,Level level,AEKey key,ExactCount amount,
            java.util.function.Function<ExactCraftingPlan,T> convert,Supplier<Future<T>> fallback,boolean craftLess,boolean timePlanning) {
        return enqueue(grid,source,level,key,amount,convert,fallback,craftLess,timePlanning,java.util.Map.of());
    }
    private static <T> Future<T> enqueue(IGrid grid,IActionSource source,Level level,AEKey key,ExactCount amount,
            java.util.function.Function<ExactCraftingPlan,T> convert,Supplier<Future<T>> fallback,boolean craftLess,boolean timePlanning,
            java.util.Map<appeng.api.stacks.AEItemKey,ExactCount> branches){
        if(level.getServer()==null||!level.getServer().isSameThread())
            throw new IllegalStateException("Time planning must start on the server thread");
        if(JOBS.size()>=16) JOBS.removeIf(Job::isDone);
        var trace=PlannerDebug.start(source,key,amount,craftLess,fallback==null,branches.size(),JOBS.size());
        if(JOBS.size()>=16) {
            var error=new RejectedExecutionException("Time planning queue is full");
            if(trace!=null)trace.fail(error);
            return CompletableFuture.failedFuture(error);
        }
        ExactCraftingPlanner.Snapshot snapshot;
        try { snapshot=ExactCraftingPlanner.snapshot(grid,source,level,key,timePlanning); }
        catch(RuntimeException error){if(trace!=null)trace.fail(error);throw error;}
        var job=new Job<T>(grid,level.getServer(),snapshot,key,amount,convert,fallback,craftLess,timePlanning);
        job.trace=trace;
        if(trace!=null)trace.event("SNAPSHOT","采集样板与库存快照");
        job.branches=java.util.Map.copyOf(branches);
        JOBS.add(job);return job;
    }
    private static final class CapacityExceeded extends IllegalArgumentException {
        CapacityExceeded(Throwable cause){super("Time plan exceeds the native CPU quantity or memory interface",cause);}
    }
    private static final class Job<T> extends CompletableFuture<T> {
        java.util.Map<appeng.api.stacks.AEItemKey,ExactCount> branches=java.util.Map.of();
        final IGrid grid;
        final MinecraftServer server;
        final ExactCraftingPlanner.Snapshot snapshot;
        final AEKey key;final ExactCount amount;
        final java.util.function.Function<ExactCraftingPlan,T> convert;
        final Supplier<Future<T>> fallback;
        final boolean craftLess;
        final boolean timePlanning;
        volatile Future<T> running;
        volatile PlanCycleGraph relationships;
        boolean usingFallback,lostCpu;
        long snapshotFinished;
        int lastSnapshotNote;
        PlannerDebug.Session trace;
        ExactCraftingPlan diagnosticPlan;
        String diagnostic, details;
        long workerStarted,workerFinished;
        final long started=System.nanoTime();
        Job(IGrid grid,MinecraftServer server,ExactCraftingPlanner.Snapshot snapshot,AEKey key,ExactCount amount,
                java.util.function.Function<ExactCraftingPlan,T> convert,Supplier<Future<T>> fallback,boolean craftLess,boolean timePlanning) {
            this.grid=grid;this.server=server;this.snapshot=snapshot;this.key=key;this.amount=amount;this.convert=convert;this.fallback=fallback;this.craftLess=craftLess;this.timePlanning=timePlanning;
            lastSnapshotNote=server.getTickCount();
        }
        @Override public boolean cancel(boolean interrupt) {
            if(running!=null)running.cancel(interrupt);
            return super.cancel(interrupt);
        }
        // The CPU can disappear between queuing, the server snapshot and the async result.
        // Recheck on the server at these two boundaries, never from the worker.
        private boolean cpuStillAvailable() {
            if (usingFallback || available(grid)) return true;
            lostCpu=true;
            if(trace!=null)trace.note("本模组 CPU 已离线，重新检查规划路径");
            if (fallback==null) completeExceptionally(new IllegalStateException("AE2TS CPU disconnected"));
            else startFallback();
            return false;
        }
        private void startFallback() {
            usingFallback=true;
            if(trace!=null)trace.event("FALLBACK","转交 AE2 原生规划");
            try { BYPASS.set(true);running=fallback.get(); }
            catch(Exception failed){completeExceptionally(failed);}
            finally {BYPASS.remove();}
        }
        void step() {
            try {
                if(running==null) {
                    if(snapshot.step()){
                        if(!cpuStillAvailable())return;
                        snapshotFinished=System.nanoTime();
                        if(trace!=null)trace.event("SOLVING","快照完成 snapshotMs="+(snapshotFinished-started)/1_000_000
                                +" catalogKeys="+snapshot.catalogKeys()+" materialKeys="+snapshot.materialKeys()+" restarts="+snapshot.restarts());
                        int revision=trace==null?0:trace.revision;
                        running=ExactOrderJobs.submit(()->calculate(revision));
                    } else if(trace!=null && server.getTickCount()-lastSnapshotNote>=40) {
                        lastSnapshotNote=server.getTickCount();
                        trace.note("采集中 catalogKeys="+snapshot.catalogKeys()+" materialKeys="+snapshot.materialKeys()
                                +" restarts="+snapshot.restarts());
                    }
                    if(isCancelled()&&running!=null)running.cancel(true);
                } else if(running.isDone()) {
                    if(!cpuStillAvailable())return;
                    var value=running.get();
                    if(trace!=null) {
                        if(!usingFallback&&diagnosticPlan!=null) {
                            trace.note("队列等待 queueMs="+(workerStarted-snapshotFinished)/1_000_000
                                    +" workerMs="+(workerFinished-workerStarted)/1_000_000
                                    +" totalMs="+(System.nanoTime()-started)/1_000_000);
                            trace.result(diagnosticPlan,diagnostic,details);
                            diagnosticPlan=null;
                            details=null;
                        } else if(value instanceof ICraftingPlan nativePlan) {
                            trace.event("PREVIEW","兼容规划结果 simulation="+nativePlan.simulation()
                                    +" bytes="+nativePlan.bytes()+" tasks="+nativePlan.patternTimes().size());
                        }
                    }
                    complete(value);
                    if(lostCpu)return;
                    org.slf4j.LoggerFactory.getLogger("AE2TS/TimePlanning").info("Time plan completed: output={}, amount={}, elapsedMs={}, snapshotMs={}, calculationMs={}, catalogKeys={}, materialKeys={}, compatibility={}",key,amount.display(),(System.nanoTime()-started)/1_000_000,(snapshotFinished-started)/1_000_000,(System.nanoTime()-snapshotFinished)/1_000_000,snapshot.catalogKeys(),snapshot.materialKeys(),usingFallback);
                }
            } catch(Exception failure) {
                var cause=failure instanceof ExecutionException&&failure.getCause()!=null?failure.getCause():failure;
                if(trace!=null) {
                    trace.note("规划失败 "+PlannerTrace.error(cause)+" catalogKeys="+snapshot.catalogKeys()
                            +" materialKeys="+snapshot.materialKeys()+" restarts="+snapshot.restarts());
                    if(diagnostic!=null)trace.note(diagnostic);
                }
                if(fallback!=null&&!usingFallback&&!isCancelled()&&!(cause instanceof CapacityExceeded)
                        &&!(cause instanceof ExactCraftingPlanner.BudgetExceeded)
                        &&!(cause instanceof RejectedExecutionException)&&!(cause instanceof CancellationException)) {
                    org.slf4j.LoggerFactory.getLogger("AE2TS/TimePlanning").warn("Time plan compatibility fallback: output={}, reason={}",key,cause.toString());
                    startFallback();
                } else completeExceptionally(cause);
            }
        }
        private T calculate(int revision) {
            workerStarted=System.nanoTime();
            var planner=new ExactCraftingPlanner(snapshot,timePlanning);
            try {
                var plan=planner.plan(key,amount,branches);
                if(revision>0)diagnostic=planner.diagnostics();
                if(craftLess&&plan.simulation()) {
                    long low=0,high=amount.asLong().orElseThrow();
                    ExactCraftingPlan best=null;
                    int probes=0;
                    while(low<high) {
                        long mid=low+((high-low)>>>1)+1;
                        var probe=planner.plan(key,ExactCount.of(mid));
                        probes++;
                        if(probe.simulation())high=mid-1;else{low=mid;best=probe;}
                    }
                    if(best!=null)plan=best;
                    if(revision>0)diagnostic+=" craftLessProbes="+probes+" craftLessResult="+plan.amount().display();
                }
                relationships=PlanCycleGraph.from(plan,snapshot::patterns);
                var value=convert.apply(plan);
                if(revision>0){
                    diagnosticPlan=plan;
                    details=PlannerTrace.describe(plan,snapshot,revision);
                }
                return value;
            } finally {
                workerFinished=System.nanoTime();
                if(revision>0&&diagnostic==null)diagnostic=planner.diagnostics();
            }
        }
        @Override public boolean completeExceptionally(Throwable failure) {
            if(trace!=null&&!isDone())trace.fail(failure);
            return super.completeExceptionally(failure);
        }
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        long deadline=System.nanoTime()+2_000_000;
        int remaining=1024;
        // Stop after a full rotation with only background work left.
        int waiting=0;
        while(waiting<JOBS.size()&&remaining-->0&&System.nanoTime()<deadline) {
            var job=JOBS.remove();
            if(job.server!=event.getServer()){job.cancel(true);continue;}
            if(job.isDone())continue;
            job.step();
            if(!job.isDone()){
                JOBS.add(job);
                waiting=job.running==null?0:waiting+1;
            }
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        JOBS.forEach(job->job.cancel(true));JOBS.clear();
    }
}
