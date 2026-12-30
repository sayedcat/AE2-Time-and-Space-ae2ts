package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.inv.ListCraftingInventory;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.me.service.CraftingService;
import org.ae2ts.ae2ts.mixin.*;

/** Runs on the server thread. Every mutation is confined to the selected CPU and proven owned chambers. */
public final class ImmediateExecution {
    public static final int PRODUCT_INTERVAL_TICKS = 3;
    private static final Map<Object, Claim> CLAIMS = new WeakHashMap<>();
    private static final Map<Object, Schedule> SCHEDULES = new WeakHashMap<>();
    private static final Map<Object, net.minecraft.nbt.CompoundTag> RESTORED = new WeakHashMap<>();
    private ImmediateExecution() {}

    private record Work(IPatternDetails pattern, KeyCounter inputs, KeyCounter outputs, long maximumOperations) {}
    private record Claim(UUID job, PatternProviderLogic provider, List<Work> work) {}
    private static final class Schedule {
        final UUID job;
        final List<AEKey> order;
        final List<ImmediateMachine> machines;
        final ListCraftingInventory completed = new ListCraftingInventory(key -> {});
        final java.util.Set<AEKey> notified = new java.util.HashSet<>();
        UUID requester;
        long nextTick;
        int cursor;
        Schedule(UUID job, List<AEKey> order, List<ImmediateMachine> machines, List<IPatternDetails> patterns) {
            this.job = job; this.order = order; this.machines = machines;
        }
    }
    public record Snapshot(ImmediateMachine machine, KeyCounter inputs, KeyCounter outputs,List<PaidImmediateWork.Before> paid) {
        public Snapshot(ImmediateMachine machine,KeyCounter inputs,KeyCounter outputs){this(machine,inputs,outputs,List.of());}
    }

    public static List<Snapshot> beforePush(ICraftingProvider provider) {
        var result = new ArrayList<Snapshot>();
        try {
            for (var machine : machines(provider))
                result.add(new Snapshot(machine, machine.inputContents(), machine.outputContents()));
        } catch (RuntimeException unsupported) {
            // An unknown addon version or chamber layout is ineligible; normal crafting is unaffected.
        }
        try {
            var paid=PaidImmediateWork.before(provider);
            if(!paid.isEmpty())result.add(new Snapshot(null,new KeyCounter(),new KeyCounter(),paid));
        } catch (RuntimeException | LinkageError unsupported) {
            org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Unable to inspect native immediate machine", unsupported);
        }
        return result;
    }

    public static void afterPush(CraftingCpuLogic logic, IPatternDetails pattern, KeyCounter[] inputs,
            List<Snapshot> snapshots) {
        var job = job(logic);
        if (job != null) afterBatch(job.ae2ts$getLink().getCraftingID(), pattern, inputs, 1, snapshots);
    }

    public static void afterBatch(UUID id, IPatternDetails pattern, KeyCounter[] inputs, long operations,
            List<Snapshot> snapshots) {
        org.ae2ts.ae2ts.crafting.amount.PlannerDebug.dispatch(id,pattern,operations);
        for(var snapshot:snapshots)if(!snapshot.paid.isEmpty())try {
            PaidImmediateWork.accepted(id,snapshot.paid);
        } catch (RuntimeException | LinkageError unsupported) {
            PaidImmediateWork.forget(snapshot.paid);
            org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Unable to witness native immediate handoff", unsupported);
        }
        try { trackAfterPush(id, pattern, inputs, operations, snapshots); }
        catch (RuntimeException unsupported) {
            for (var snapshot : snapshots) if(snapshot.machine!=null)CLAIMS.remove(snapshot.machine.chamber);
            org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Unable to track immediate batch", unsupported);
        }
    }

    private static void trackAfterPush(UUID id, IPatternDetails pattern, KeyCounter[] inputs, long operations,
            List<Snapshot> snapshots) {
        var delivered = new KeyCounter();
        for (var part : inputs) delivered.addAll(part);
        var candidates = new java.util.IdentityHashMap<Object, Claim>();
        long total = 0;
        for (var snapshot : snapshots) {
            if(snapshot.machine==null)continue;
            var machine = ImmediateMachine.find(snapshot.machine.block).stream()
                    .filter(candidate -> candidate.chamber == snapshot.machine.chamber).findFirst().orElse(snapshot.machine);
            machine.overflow = snapshot.machine.overflow;
            machine.provider = snapshot.machine.provider;
            var after = machine.inputContents();
            var afterOutputs = machine.outputContents();
            var added = copy(after);
            for (var entry : snapshot.inputs) added.remove(entry.getKey(), entry.getLongValue());
            added.removeZeros();
            long pushed = proportional(added, delivered);
            // Overloaded providers collect finished output immediately before refilling a chamber.
            // This removes owned work; it does not make the remaining inputs belong to another job.
            boolean outputCollected = onlyRemoved(snapshot.outputs, afterOutputs);
            if (pushed == 0 && same(snapshot.inputs, after) && outputCollected) {
                // A target can return output yet reject a refill, while another target accepts it.
                // Keep its existing claim and let the next completion check validate the remainder.
                var old = CLAIMS.get(machine.chamber);
                if (old != null) {
                    var retained = remaining(snapshot.inputs, afterOutputs, old);
                    if (retained == null) CLAIMS.remove(machine.chamber);
                    else candidates.put(machine.chamber, retainedClaim(old, retained));
                }
                continue;
            }
            if (pushed <= 0 || pushed > operations || !outputCollected) {
                if (!same(snapshot.inputs, after) || !same(snapshot.outputs, afterOutputs)) CLAIMS.remove(machine.chamber);
                continue;
            }
            total = Math.addExact(total, pushed);
            Claim old = CLAIMS.get(machine.chamber);
            boolean empty = snapshot.inputs.isEmpty() && afterOutputs.isEmpty();
            var previous = old == null ? null : remaining(snapshot.inputs, snapshot.outputs, old);
            var retained = previous == null ? null : remaining(snapshot.inputs, afterOutputs, old);
            var provider = machine.provider;
            if (empty || old != null && old.job.equals(id) && old.provider == provider && retained != null) {
                var work = new ArrayList<Work>(empty ? List.of() : retainedClaim(old, retained).work);
                var ownedInputs=copy(delivered);var ownedOutputs=new KeyCounter();
                for(var output:pattern.getOutputs())ownedOutputs.add(output.what(),output.amount());
                long copies=pushed;
                // A scaled processor pattern may already be partly pressed when clicked.
                // Record atomic recipes so 127 inputs plus one real output still prove 128 copies.
                if(machine.recipeKind.equals("ae2:inscriber")
                        && ImmediateRecipeCheck.matches(machine,pattern,machine.block.getLevel())) {
                    long divisor=0;
                    for(var entry:ownedInputs)divisor=gcd(divisor,entry.getLongValue());
                    for(var entry:ownedOutputs)divisor=gcd(divisor,entry.getLongValue());
                    if(divisor>1){
                        copies=Math.multiplyExact(copies,divisor);
                        for(var entry:ownedInputs)entry.setValue(entry.getLongValue()/divisor);
                        for(var entry:ownedOutputs)entry.setValue(entry.getLongValue()/divisor);
                    }
                }
                int existing = -1;
                for (int i = 0; i < work.size(); i++)
                    if (work.get(i).pattern.equals(pattern) && same(work.get(i).inputs, ownedInputs)) { existing = i; break; }
                if (existing < 0) work.add(new Work(pattern, ownedInputs, ownedOutputs, copies));
                else {
                    var prior = work.get(existing);
                    work.set(existing, new Work(pattern, prior.inputs, prior.outputs, Math.addExact(prior.maximumOperations, copies)));
                }
                var next = new Claim(id, provider, List.copyOf(work));
                // Distinct recipes can share ingredients. Accept the ledger only when every physical
                // item has exactly one provable allocation to these recipes of the same selected job.
                if (remaining(after, afterOutputs, next) != null) candidates.put(machine.chamber, next);
                else CLAIMS.remove(machine.chamber);
            } else {
                // A shared chamber must remain ambiguous until it is empty again.
                CLAIMS.remove(machine.chamber);
            }
        }
        // A split delivery may populate several chambers, but never more copies than the CPU dispatched.
        if (total <= operations) {
            CLAIMS.putAll(candidates);
            // Track actual dispatches after the click as well, including replacement machines.
            for (var schedule : SCHEDULES.values()) if (schedule.job.equals(id))
                for (var snapshot : snapshots) if (snapshot.machine!=null&&candidates.containsKey(snapshot.machine.chamber)
                        && schedule.machines.stream().noneMatch(m -> m.chamber == snapshot.machine.chamber))
                    schedule.machines.add(snapshot.machine);
        }
        else for (var snapshot : snapshots) if(snapshot.machine!=null)CLAIMS.remove(snapshot.machine.chamber);
    }

    private static long gcd(long a,long b) { while(b!=0){long next=a%b;a=b;b=next;}return a; }

    /** Capture the click-time row-major order once; later status sorting must not reorder this job. */
    public static void start(CraftingCpuLogic logic, List<AEKey> preferredOrder) {
        start(new ImmediateCpu(logic), preferredOrder);
    }

    public static void start(CraftingCpuLogic logic, List<AEKey> preferredOrder, UUID requester) {
        start(new ImmediateCpu(logic), preferredOrder, requester);
    }

    static void start(ImmediateCpu logic, List<AEKey> preferredOrder) {
        start(logic, preferredOrder, null);
    }

    static void start(ImmediateCpu logic, List<AEKey> preferredOrder, UUID requester) {
        if (!(logic.cpu instanceof appeng.api.networking.crafting.ICraftingCPU cpu)||!ImmediateExecutionAccess.allowed(cpu))return;
        if (logic.job() == null || logic.grid() == null || logic.link() == null) return;
        var id = logic.link().getCraftingID();
        var old = SCHEDULES.get(logic.logic);
        if (old != null && old.job.equals(id)) return;
        var keys = new java.util.LinkedHashSet<AEKey>();
        var all = new KeyCounter();
        MachineReflection.call(logic.logic,"getAllItems",all);
        var fallback = new ArrayList<AEKey>(all.keySet());
        fallback.sort(Comparator.<AEKey>comparingLong(key -> {
                    long waiting=logic.waiting(key),pending=logic.pending(key);
                    return waiting>Long.MAX_VALUE-pending?Long.MAX_VALUE:waiting+pending;
                })
                .thenComparingLong(logic::stored).reversed().thenComparing(key -> key.getId().toString()));
        // Client entries only supply ordering. Materials, counts and recipe authority stay server-side.
        // A displayed row may finish between the click and packet delivery. Keep its
        // position: this list controls presentation only, never materials or task admission.
        for (var key : preferredOrder) if(key!=null&&keys.size()<ImmediateExecutionNetwork.MAX_ORDER_KEYS) keys.add(key);
        keys.addAll(fallback);
        var patterns = new ArrayList<>(logic.exact()!=null ? logic.exact().tasks.keySet() : logic.tasks(logic.job()).keySet());
        var providers = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<ICraftingProvider,Boolean>());
        var service = (CraftingService)logic.grid().getCraftingService();
        for (var pattern : patterns) for (var provider : service.getProviders(pattern)) providers.add(provider);
        // Fully dispatched patterns no longer occur in tasks, but can still have an owned chamber.
        for (var node : logic.grid().getNodes())
            if (node.getOwner() instanceof appeng.helpers.patternprovider.PatternProviderLogicHost host) providers.add(host.getLogic());
        var chambers = new ArrayList<ImmediateMachine>();
        var seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object,Boolean>());
        for (var provider : providers) try {
            for (var machine : machines(provider)) if (seen.add(machine.chamber)) chambers.add(machine);
        } catch (RuntimeException unsupported) {
            org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Unsupported immediate execution route",unsupported);
        }
        var schedule = new Schedule(id,new ArrayList<>(keys),chambers,patterns);
        org.ae2ts.ae2ts.crafting.amount.PlannerDebug.immediate(id);
        schedule.requester = requester;
        var saved = RESTORED.remove(logic.logic);
        if (saved != null && saved.hasUUID("job") && id.equals(saved.getUUID("job"))) {
            var restoredOrder = new java.util.LinkedHashSet<AEKey>();
            for (var entry : saved.getList("order",net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                var key = AEKey.fromTagGeneric(logic.level().registryAccess(),(net.minecraft.nbt.CompoundTag)entry);
                if (key != null) restoredOrder.add(key);
            }
            restoredOrder.addAll(keys); schedule.order.clear(); schedule.order.addAll(restoredOrder);
            schedule.completed.readFromNBT(saved.getList("completed",net.minecraft.nbt.Tag.TAG_COMPOUND),logic.level().registryAccess());
            if (saved.hasUUID("requester")) schedule.requester = saved.getUUID("requester");
            for (var entry : saved.getList("notified",net.minecraft.nbt.Tag.TAG_COMPOUND)) {
                var key = AEKey.fromTagGeneric(logic.level().registryAccess(),(net.minecraft.nbt.CompoundTag)entry);
                if (key != null) schedule.notified.add(key);
            }
            schedule.cursor = Math.clamp(saved.getInt("cursor"),0,Math.max(0,schedule.order.size()-1));
            schedule.nextTick = logic.level().getGameTime() + Math.clamp(saved.getInt("delay"),0,PRODUCT_INTERVAL_TICKS);
        }
        SCHEDULES.put(logic.logic,schedule);
        InternalCpuSettlement.start(logic,schedule.order);
    }

    /** Advance one productive row at a time; blocked rows never impose a presentation delay. */
    public static void tick(CraftingCpuLogic logic) { tick(new ImmediateCpu(logic)); }

    static void tick(ImmediateCpu logic) {
        if (!(logic.cpu instanceof appeng.api.networking.crafting.ICraftingCPU cpu)
                || !ImmediateExecutionAccess.allowed(cpu) || logic.job()==null || logic.grid()==null
                || !logic.active() || logic.link()==null || logic.link().isCanceled()
                || (boolean)MachineReflection.call(logic.logic,"isJobSuspended")) return;
        start(logic,List.of());
        InternalCpuSettlement.tick(logic);
    }

    /** Reclaim only whole, uniquely attributed recipes; unrelated inventory is never touched. */
    static void recallChambers(ImmediateCpu logic) {
        var schedule=SCHEDULES.get(logic.logic);var exact=logic.exact();
        if(schedule==null||exact==null)return;
        for(var cached:List.copyOf(schedule.machines)) {
            var claim=CLAIMS.get(cached.chamber);
            if(claim==null||!claim.job.equals(schedule.job))continue;
            // Recall is a custody transfer through the original live provider route.
            // A removed/replaced machine, disconnected provider or rotated output is not proof of ownership.
            if(cached.provider==null||claim.provider!=cached.provider)continue;
            var providerHost=((PatternProviderLogicAccessor)cached.provider).ae2ts$getHost();
            var providerBlock=providerHost.getBlockEntity();
            if(providerBlock.isRemoved()||providerHost.getGrid()!=logic.grid()||cached.block.isRemoved()
                    ||!logic.grid().getActiveMachines(providerHost.getClass()).contains(providerHost)
                    ||cached.block.getLevel()!=logic.level()
                    ||!logic.level().hasChunkAt(cached.block.getBlockPos())
                    ||logic.level().getBlockEntity(cached.block.getBlockPos())!=cached.block)continue;
            boolean reachable=false;
            for(var current:machines(cached.provider))if(current.chamber==cached.chamber&&current.block==cached.block){reachable=true;break;}
            if(!reachable)continue;
            var machine=ImmediateMachine.find(cached.block).stream().filter(m->m.chamber==cached.chamber).findFirst().orElse(null);
            if(machine==null||PaidImmediateWork.nativeOnly(machine.block))continue;
            machine.provider=cached.provider;machine.overflow=cached.overflow;
            var input=machine.inputContents();var output=machine.outputContents();
            var in=decompose(input,claim.work.stream().map(Work::inputs).toList());
            var out=decompose(output,claim.work.stream().map(Work::outputs).toList());
            if(in==null||out==null)continue;
            // Unverified final work must remain physically dispatched; recalling it
            // and using the encoded equation would bypass the final-step audit.
            boolean unverifiedFinal=false;
            for(int i=0;i<in.length;i++)if(in[i]>0&&ServerInstantRecipes.finalStep(exact,claim.work.get(i).pattern)
                    &&ServerInstantRecipes.match(logic.level(),claim.work.get(i).pattern).kind()!=ServerInstantRecipes.Kind.INTERNAL){unverifiedFinal=true;break;}
            if(unverifiedFinal)continue;
            boolean valid=true;var expected=new KeyCounter();
            for(int i=0;i<in.length;i++){
                if(in[i]+out[i]<0||in[i]>claim.work.get(i).maximumOperations-out[i]){valid=false;break;}
                for(var e:claim.work.get(i).outputs)expected.add(e.getKey(),Math.multiplyExact(e.getLongValue(),in[i]+out[i]));
            }
            for(var e:expected)if(exact.waiting.getOrDefault(e.getKey(),org.ae2ts.ae2ts.crafting.amount.ExactCount.ZERO)
                    .compareTo(org.ae2ts.ae2ts.crafting.amount.ExactCount.of(e.getLongValue()))<0)valid=false;
            if(!valid)continue;
            var inventory=new java.util.LinkedHashMap<>(exact.inventory);
            var waiting=new java.util.LinkedHashMap<>(exact.waiting);
            var tasks=new java.util.LinkedHashMap<>(exact.tasks);
            for(var e:input)org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(inventory,e.getKey(),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(e.getLongValue()));
            for(var e:expected)org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(waiting,e.getKey(),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(-e.getLongValue()));
            // The physical witness already advanced. Validate then settle the recovered
            // equation inside the CPU without advancing that witness a second time.
            for(int i=0;i<in.length;i++)if(in[i]>0){
                var consumed=claim.work.get(i).inputs;var products=claim.work.get(i).outputs;
                var changedKeys=new java.util.LinkedHashSet<>(consumed.keySet());changedKeys.addAll(products.keySet());
                for(var key:changedKeys)org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(inventory,key,
                        org.ae2ts.ae2ts.crafting.amount.ExactCount.of(in[i]).multiply(products.get(key)-consumed.get(key)));
            }
            if(!valid)continue;
            // Inventory callbacks may reject or alter an extraction. Commit the CPU ledger
            // only after the physical machine has verifiably relinquished every owned stack.
            try{machine.clearWork();}catch(RuntimeException failedRecall){
                org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Immediate recall rolled back",failedRecall);continue;
            }
            CLAIMS.remove(machine.chamber);
            exact.inventory.clear();exact.inventory.putAll(inventory);exact.waiting.clear();exact.waiting.putAll(waiting);exact.tasks.clear();exact.tasks.putAll(tasks);
            if(!exact.ordered())exact.remaining=exact.remaining.subtract(org.ae2ts.ae2ts.crafting.amount.ExactCount.of(expected.get(exact.output)-output.get(exact.output)).min(exact.remaining));
            for(var e:output){
                org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(exact.inventory,e.getKey(),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(e.getLongValue()));
                if(!exact.ordered()&&e.getKey().equals(exact.output))exact.remaining=exact.remaining.subtract(org.ae2ts.ae2ts.crafting.amount.ExactCount.of(e.getLongValue()).min(exact.remaining));
            }
            exact.revision++;logic.dirty();
        }
    }
    public static void save(CraftingCpuLogic logic, net.minecraft.nbt.CompoundTag data, net.minecraft.core.HolderLookup.Provider registries) {
        save(new ImmediateCpu(logic),data,registries);
    }
    static void save(ImmediateCpu logic, net.minecraft.nbt.CompoundTag data, net.minecraft.core.HolderLookup.Provider registries) {
        var schedule = SCHEDULES.get(logic.logic);
        if (schedule == null) {
            var restored = RESTORED.get(logic.logic);
            if (restored != null) data.put("Ae2tsImmediateQueue",restored.copy());
            return;
        }
        var saved = new net.minecraft.nbt.CompoundTag(); saved.putUUID("job",schedule.job);
        saved.put("completed",schedule.completed.writeToNBT(registries));
        var order = new net.minecraft.nbt.ListTag();
        for (var key : schedule.order) order.add(key.toTagGeneric(registries));
        saved.put("order",order); saved.putInt("cursor",schedule.cursor);
        if (schedule.requester != null) saved.putUUID("requester",schedule.requester);
        var notified = new net.minecraft.nbt.ListTag();
        for (var key : schedule.notified) notified.add(key.toTagGeneric(registries));
        saved.put("notified",notified);
        saved.putInt("delay",(int)Math.clamp(schedule.nextTick - logic.level().getGameTime(),0,PRODUCT_INTERVAL_TICKS));
        data.put("Ae2tsImmediateQueue",saved);
    }

    public static void load(Object logic, net.minecraft.nbt.CompoundTag data) {
        SCHEDULES.remove(logic); RESTORED.remove(logic);
        if (data.contains("Ae2tsImmediateQueue")) RESTORED.put(logic,data.getCompound("Ae2tsImmediateQueue").copy());
    }

    public static void finish(CraftingCpuLogic logic) { finish(new ImmediateCpu(logic)); }
    static void finish(ImmediateCpu logic) {
        InternalCpuSettlement.finish(logic);
        var schedule = SCHEDULES.remove(logic.logic);
        var restored = RESTORED.remove(logic.logic);
        if (schedule != null) for (var output : schedule.completed.list)
            logic.inventory().insert(output.getKey(),output.getLongValue(),Actionable.MODULATE);
        if (schedule == null && restored != null) {
            var completed = new ListCraftingInventory(key -> {});
            completed.readFromNBT(restored.getList("completed",net.minecraft.nbt.Tag.TAG_COMPOUND),logic.level().registryAccess());
            for (var output : completed.list) logic.inventory().insert(output.getKey(),output.getLongValue(),Actionable.MODULATE);
        }
    }

    static void clear() { CLAIMS.clear(); SCHEDULES.clear(); RESTORED.clear(); InternalCpuSettlement.clear(); }

    public static boolean holdExact(Object logic,IPatternDetails pattern) {
        var cpu=org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.cpu(logic);
        if(logic instanceof ImmediateExecutionBridge bridge ? !bridge.ae2ts$isImmediateExecutionRequested() : !OptionalImmediateCpus.isRequested(((appeng.api.networking.crafting.ICraftingLink)MachineReflection.call(logic,"getLastLink")).getCraftingID()))return false;
        return holdDispatch(logic instanceof CraftingCpuLogic original ? new ImmediateCpu(original) : new ImmediateCpu(cpu,logic),pattern);
    }

    public static boolean holdDispatch(CraftingCpuLogic logic, IPatternDetails pattern) {
        if (!((ImmediateExecutionBridge) logic).ae2ts$isImmediateExecutionRequested()) return false;
        return holdDispatch(new ImmediateCpu(logic), pattern);
    }

    static boolean holdDispatch(ImmediateCpu logic, IPatternDetails pattern) {
        if (!(logic.cpu instanceof appeng.api.networking.crafting.ICraftingCPU cpu)||!ImmediateExecutionAccess.allowed(cpu))return false;
        boolean requested=logic.logic instanceof ImmediateExecutionBridge bridge
                ?bridge.ae2ts$isImmediateExecutionRequested()
                :OptionalImmediateCpus.isRequested(logic.link()==null?null:logic.link().getCraftingID());
        if(!requested)return false;
        return true;
    }

    public static UUID batchJobId(Object view) { return (UUID) MachineReflection.call(view, "craftingId"); }

    public static boolean holdBatch(UUID id, ICraftingProvider provider, IPatternDetails pattern) {
        if (!(provider instanceof PatternProviderLogic)) return false;
        var host = ((PatternProviderLogicAccessor) provider).ae2ts$getHost();
        var grid = host.getGrid();
        if (grid == null) return false;
        for (var cpu : grid.getCraftingService().getCpus()) {
            if (cpu instanceof appeng.me.cluster.implementations.CraftingCPUCluster cluster) {
                var logic = cluster.craftingLogic;
                if (logic.getLastLink() != null && id.equals(logic.getLastLink().getCraftingID())) return holdDispatch(logic, pattern);
            }
        }
        // A requested optional CPU has no controlled refill lane here. Hold every
        // batch push until its instant request is over, including unsupported recipes.
        return OptionalImmediateCpus.isRequested(id);
    }

    private static Claim retainedClaim(Claim old, long[] counts) {
        var work = new ArrayList<Work>();
        for (int i = 0; i < counts.length; i++) if (counts[i] > 0) {
            var previous = old.work.get(i);
            work.add(new Work(previous.pattern, previous.inputs, previous.outputs, counts[i]));
        }
        return new Claim(old.job, old.provider, List.copyOf(work));
    }

    private static long[] remaining(KeyCounter inputs, KeyCounter outputs, Claim claim) {
        var inputRecipes = new ArrayList<KeyCounter>();
        var outputRecipes = new ArrayList<KeyCounter>();
        for (var work : claim.work) {
            inputRecipes.add(work.inputs);
            outputRecipes.add(work.outputs);
        }
        long[] in = decompose(inputs, inputRecipes), out = decompose(outputs, outputRecipes);
        if (in == null || out == null) return null;
        for (int i = 0; i < in.length; i++) {
            in[i] = Math.addExact(in[i], out[i]);
            if (in[i] > claim.work.get(i).maximumOperations) return null;
        }
        return in;
    }

    /** Solve only uniquely attributable whole recipe copies; never guess how shared ingredients are split. */
    private static long[] decompose(KeyCounter actual, List<KeyCounter> recipes) {
        var rest = copy(actual);
        long[] counts = new long[recipes.size()];
        var solved = new boolean[recipes.size()];
        for (int left = recipes.size(); left > 0; left--) {
            int chosen = -1; long count = -1;
            for (int i = 0; i < recipes.size() && chosen < 0; i++) {
                if (solved[i]) continue;
                for (var ingredient : recipes.get(i)) {
                    long needed = ingredient.getLongValue(), have = rest.get(ingredient.getKey());
                    if (needed <= 0 || have < 0) return null;
                    if (have == 0) { chosen = i; count = 0; break; }
                    boolean unique = true;
                    for (int j = 0; j < recipes.size(); j++)
                        if (j != i && !solved[j] && recipes.get(j).get(ingredient.getKey()) != 0) { unique = false; break; }
                    if (unique) {
                        if (have % needed != 0) return null;
                        chosen = i; count = have / needed; break;
                    }
                }
            }
            if (chosen < 0) return null;
            for (var ingredient : recipes.get(chosen)) {
                long consumed = Math.multiplyExact(ingredient.getLongValue(), count);
                if (consumed < 0 || rest.get(ingredient.getKey()) < consumed) return null;
                rest.remove(ingredient.getKey(), consumed);
            }
            counts[chosen] = count; solved[chosen] = true;
        }
        rest.removeZeros();
        return rest.isEmpty() ? counts : null;
    }

    private static long proportional(KeyCounter actual, KeyCounter perOperation) {
        long count = -1;
        if (actual.isEmpty()) return 0;
        for (var entry : perOperation) {
            long value = actual.get(entry.getKey());
            if (entry.getLongValue() <= 0 || value % entry.getLongValue() != 0) return -1;
            long next = value / entry.getLongValue();
            if (count != -1 && count != next) return -1;
            count = next;
        }
        return count >= 0 && same(actual, scaled(perOperation, count)) ? count : -1;
    }

    private static void deliver(ImmediateCpu logic, KeyCounter produced) {
        GenericStack finalOutput = logic.finalOutput();
        var entries = new ArrayList<>(produced.keySet());
        // The final product may finish and clear the job; deliver every byproduct/intermediate first.
        if (finalOutput != null) entries.sort(Comparator.comparing(key -> key.equals(finalOutput.what())));
        for (var key : entries) {
            long amount = produced.get(key);
            long accepted = logic.insert(key, amount);
            if (accepted < amount) {
                long leftover=amount-accepted;
                if(logic.exact()!=null && !logic.exact().recovering){
                    var source=(appeng.api.networking.security.IActionSource)MachineReflection.call(logic.cpu,"getSrc");
                    long returned=logic.grid().getStorageService().getInventory().insert(key,leftover,Actionable.MODULATE,source);
                    if(returned<leftover)org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.add(logic.exact().inventory,key,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(leftover-returned));
                } else logic.inventory().insert(key,leftover,Actionable.MODULATE);
            }
        }
        logic.dirty();
        logic.storeIfFinished();
    }

    /** Processing-pattern declarations are not recipe authority. Unknown routes fail closed. */
    public static boolean validInternalProcessing(appeng.api.networking.IGrid grid,IPatternDetails pattern){
        if(grid==null)return false;
        for(var provider:((CraftingService)grid.getCraftingService()).getProviders(pattern)){
            try{
                for(var machine:machines(provider))
                    if(ImmediateRecipeCheck.matches(machine,pattern,machine.block.getLevel()))return true;
            }catch(RuntimeException|LinkageError unsupported){
                org.slf4j.LoggerFactory.getLogger(ImmediateExecution.class).debug("Internal instant recipe could not be verified",unsupported);
            }
        }
        return false;
    }
    private static List<ImmediateMachine> machines(ICraftingProvider provider) {
        var result = new ArrayList<ImmediateMachine>();
        if (!(provider instanceof PatternProviderLogic patternProvider)) return result;
        var seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<Object, Boolean>());
        for (var target : ImmediateRoutes.targets(provider)) {
            var chambers = ImmediateMachine.find(target.block());
            for (var machine : chambers) if (seen.add(machine.chamber)) {
                machine.provider = patternProvider;
                // A partial target delivery cannot be split between independent processing threads.
                if (chambers.size() == 1) machine.overflow = ImmediateWirelessOverflow.find(patternProvider,machine.block);
                result.add(machine);
            }
        }
        // A mode/marker change affects future dispatch only. Previously attributed remote work
        // must remain reachable when the selected CPU requests immediate execution afterwards.
        if (provider instanceof org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic conjugate
                && conjugate.getGrid() != null) {
            for (var node : conjugate.getGrid().getNodes()) {
                if (!(node.getOwner() instanceof net.minecraft.world.level.block.entity.BlockEntity block)
                        || block.isRemoved()) continue;
                var chambers = ImmediateMachine.find(block);
                for (var machine : chambers) {
                    var claim = CLAIMS.get(machine.chamber);
                    if (claim != null && claim.provider == patternProvider && seen.add(machine.chamber)) {
                        machine.provider = patternProvider;
                        if (chambers.size() == 1) machine.overflow = ImmediateWirelessOverflow.find(patternProvider, block);
                        result.add(machine);
                    }
                }
            }
        }
        return result;
    }

    private static ExecutingCraftingJobAccessor job(CraftingCpuLogic logic) {
        return (ExecutingCraftingJobAccessor) ((CraftingCpuLogicAccessor) logic).ae2ts$getJob();
    }

    public static KeyCounter[] copyInputs(KeyCounter[] inputs) {
        var result = new KeyCounter[inputs.length];
        for (int i = 0; i < inputs.length; i++) result[i] = copy(inputs[i]);
        return result;
    }
    private static KeyCounter copy(KeyCounter value) { var result = new KeyCounter(); result.addAll(value); return result; }
    private static KeyCounter scaled(KeyCounter value, long count) {
        var result = new KeyCounter();
        for (var entry : value) result.add(entry.getKey(), Math.multiplyExact(entry.getLongValue(), count));
        result.removeZeros(); return result;
    }
    private static boolean same(KeyCounter a, KeyCounter b) {
        for (var entry : a) if (b.get(entry.getKey()) != entry.getLongValue()) return false;
        for (var entry : b) if (a.get(entry.getKey()) != entry.getLongValue()) return false;
        return true;
    }

    private static boolean onlyRemoved(KeyCounter before, KeyCounter after) {
        for (var entry : after)
            if (entry.getLongValue() < 0 || entry.getLongValue() > before.get(entry.getKey())) return false;
        return true;
    }
}
