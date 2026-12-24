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
    public static int state(Future<?> future){return future instanceof Job<?> job&&job.timePlanning?(job.usingFallback?3:job.running==null?1:2):0;}
    public static boolean available(IGrid grid){
        if(grid==null)return false;
        if(org.ae2ts.ae2ts.block.TimeArrayCraftingCpu.presentOn(grid))return true;
        for(var cpu:grid.getCraftingService().getCpus())
            if(cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge bridge&&bridge.ae2ts$getHost()!=null
                    &&bridge.ae2ts$getHost().node()!=null&&bridge.ae2ts$getHost().node().isActive())return true;
        return false;
    }
    public static boolean bypass() { return BYPASS.get(); }
    public static PlanCycleGraph relationships(Future<?> future,ExactCraftingPlan plan){
        return future instanceof Job<?> job&&job.relationships!=null?job.relationships:PlanCycleGraph.from(plan);
    }
    public static Future<ICraftingPlan> submit(IGrid grid,IActionSource source,Level level,AEKey key,long amount,CalculationStrategy strategy,
            Supplier<Future<ICraftingPlan>> original) {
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
        return enqueue(grid,source,level,key,amount,plan->plan,null,false,timePlanning,branches);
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
        if(JOBS.size()>=16) return CompletableFuture.failedFuture(new RejectedExecutionException("Time planning queue is full"));
        var job=new Job<T>(level.getServer(),ExactCraftingPlanner.snapshot(grid,source,level,key,timePlanning),key,amount,convert,fallback,craftLess,timePlanning);
        job.branches=java.util.Map.copyOf(branches);
        JOBS.add(job);return job;
    }
    private static final class CapacityExceeded extends IllegalArgumentException {
        CapacityExceeded(Throwable cause){super("Time plan exceeds the native CPU quantity or memory interface",cause);}
    }
    private static final class Job<T> extends CompletableFuture<T> {
        java.util.Map<appeng.api.stacks.AEItemKey,ExactCount> branches=java.util.Map.of();
        final MinecraftServer server;
        final ExactCraftingPlanner.Snapshot snapshot;
        final AEKey key;final ExactCount amount;
        final java.util.function.Function<ExactCraftingPlan,T> convert;
        final Supplier<Future<T>> fallback;
        final boolean craftLess;
        final boolean timePlanning;
        volatile Future<T> running;
        volatile PlanCycleGraph relationships;
        boolean usingFallback;
        long snapshotFinished;
        final long started=System.nanoTime();
        Job(MinecraftServer server,ExactCraftingPlanner.Snapshot snapshot,AEKey key,ExactCount amount,
                java.util.function.Function<ExactCraftingPlan,T> convert,Supplier<Future<T>> fallback,boolean craftLess,boolean timePlanning) {
            this.server=server;this.snapshot=snapshot;this.key=key;this.amount=amount;this.convert=convert;this.fallback=fallback;this.craftLess=craftLess;this.timePlanning=timePlanning;
        }
        @Override public boolean cancel(boolean interrupt) {
            if(running!=null)running.cancel(interrupt);
            return super.cancel(interrupt);
        }
        void step() {
            try {
                if(running==null) {
                    if(snapshot.step()){
                        snapshotFinished=System.nanoTime();
                        running=ExactOrderJobs.submit(()-> {
                        var planner=new ExactCraftingPlanner(snapshot,timePlanning);
                        var plan=planner.plan(key,amount,branches);
                        if(craftLess&&plan.simulation()) {
                            long low=0,high=amount.asLong().orElseThrow();
                            ExactCraftingPlan best=null;
                            while(low<high) {
                                long mid=low+((high-low)>>>1)+1;
                                var probe=planner.plan(key,ExactCount.of(mid));
                                if(probe.simulation())high=mid-1;else{low=mid;best=probe;}
                            }
                            if(best!=null)plan=best;
                        }
                        relationships=PlanCycleGraph.from(plan,snapshot::patterns);
                        return convert.apply(plan);
                        });
                    }
                    if(isCancelled()&&running!=null)running.cancel(true);
                } else if(running.isDone()) {
                    complete(running.get());
                    org.slf4j.LoggerFactory.getLogger("AE2TS/TimePlanning").info("Time plan completed: output={}, amount={}, elapsedMs={}, snapshotMs={}, calculationMs={}, catalogKeys={}, materialKeys={}, compatibility={}",key,amount.display(),(System.nanoTime()-started)/1_000_000,(snapshotFinished-started)/1_000_000,(System.nanoTime()-snapshotFinished)/1_000_000,snapshot.catalogKeys(),snapshot.materialKeys(),usingFallback);
                }
            } catch(Exception failure) {
                var cause=failure instanceof ExecutionException&&failure.getCause()!=null?failure.getCause():failure;
                if(fallback!=null&&!usingFallback&&!isCancelled()&&!(cause instanceof CapacityExceeded)
                        &&!(cause instanceof ExactCraftingPlanner.BudgetExceeded)
                        &&!(cause instanceof RejectedExecutionException)&&!(cause instanceof CancellationException)) {
                    usingFallback=true;
                    org.slf4j.LoggerFactory.getLogger("AE2TS/TimePlanning").warn("Time plan compatibility fallback: output={}, reason={}",key,cause.toString());
                    try { BYPASS.set(true);running=fallback.get(); }
                    catch(Exception failed){completeExceptionally(failed);}
                    finally {BYPASS.remove();}
                } else completeExceptionally(cause);
            }
        }
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        long deadline=System.nanoTime()+2_000_000;
        int remaining=1024;
        while(!JOBS.isEmpty()&&remaining-->0&&System.nanoTime()<deadline) {
            var job=JOBS.remove();
            if(job.server!=event.getServer()){job.cancel(true);continue;}
            if(!job.isDone())job.step();
            if(!job.isDone())JOBS.add(job);
        }
    }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) {
        JOBS.forEach(job->job.cancel(true));JOBS.clear();
    }
}
