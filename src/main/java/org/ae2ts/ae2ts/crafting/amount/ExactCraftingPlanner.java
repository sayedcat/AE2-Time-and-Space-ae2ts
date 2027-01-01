package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import org.ae2ts.ae2ts.compat.draconic.InjectorPatternMatching;
import net.minecraft.world.level.Level;
import java.math.BigInteger;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Transactional exact material planner with seeded, executable cycle witnesses.
 */
public final class ExactCraftingPlanner {
    public interface Source {
        long available(AEKey key);
        List<IPatternDetails> patterns(AEKey key);
        default java.util.Collection<IPatternDetails> allPatterns(){return List.of();}
        boolean canEmit(AEKey key);
        Level level();
        default boolean infinite(AEKey key) { return key instanceof appeng.api.stacks.AEItemKey && available(key) == Long.MAX_VALUE; }
        default boolean isValid(IPatternDetails.IInput input, AEKey key) { return input.isValid(key, level()); }
        default AEKey remaining(IPatternDetails.IInput input, AEKey key) { return input.getRemainingKey(key); }
        default AEKey fuzzyInput(IPatternDetails.IInput input) { return input.getPossibleInputs()[0].what(); }
        default GenericStack[] templates(IPatternDetails.IInput input) { return distinctTemplates(input.getPossibleInputs()); }
    }
    private static GenericStack[] distinctTemplates(GenericStack[] candidates){
        return java.util.Arrays.stream(candidates).distinct().toArray(GenericStack[]::new);
    }
    private final Source source;
    private final boolean timePlanning;
    private int visits;
    private final java.util.ArrayList<Object> address = new java.util.ArrayList<>();
    private final Set<List<Object>> treeNodes = new HashSet<>();
    private long deadline;
    private int maxVisits,maxTreeNodes;
    private final Set<AEKey> solvingCycles=new HashSet<>();
    private final Set<IPatternDetails> bootstrapBlocked=new HashSet<>();
    private Map<AEKey,Integer> cycleComponents;
    private final Map<AEKey,List<List<IPatternDetails>>> ringCache=new java.util.HashMap<>();
    private int ringVisits;
    private boolean acyclicTrial;
    private boolean stockOnly;
    private final Map<AEKey,List<IPatternDetails>> recipeQueries=new java.util.HashMap<>();
    private final java.util.IdentityHashMap<IPatternDetails,Set<AEKey>> patternReferences=new java.util.IdentityHashMap<>();
    private final java.util.IdentityHashMap<IPatternDetails,Boolean> sequentialPatterns=new java.util.IdentityHashMap<>();
    private long acyclicAborts;
    private final Map<AEKey,List<List<IPatternDetails>>> cycleCandidates=new java.util.HashMap<>();
    private record CycleShape(AEKey target,List<IPatternDetails> recipes){}
    private final Map<CycleShape,java.util.Optional<Cycle>> compiledCycles=new java.util.HashMap<>();
    private long cycleCompileHits;
    private int fundedLoops, seedBootstraps, reusableTransitions, pooledSeeds;
    private JointMaterialPlanner jointDiagnostic;
    private String route;

    String diagnostics() {
        return "solver=" + route + " visits=" + visits + " treeNodes=" + treeNodes.size()
                + " recipeQueries=" + recipeQueries.size() + " cycleCandidates=" + cycleCandidates.size()
                + " cycleCacheHits=" + cycleCompileHits + " acyclicAborts=" + acyclicAborts
                + " fundedLoops=" + fundedLoops + " seedBootstraps=" + seedBootstraps
                + " reusableTransitions=" + reusableTransitions + " pooledSeeds=" + pooledSeeds
                + (jointDiagnostic == null ? "" : " " + jointDiagnostic.diagnostics());
    }
    private Map<appeng.api.stacks.AEItemKey,ExactCount> branchCounts=Map.of();
    /** Private control flow for a speculative route only, never a material-plan result. */
    private static final class ProbeMissing extends RuntimeException {
        private ProbeMissing(){super(null,null,false,false);}
    }
    private static final ProbeMissing PROBE_MISSING=new ProbeMissing();
    private List<IPatternDetails> recipes(AEKey key){return recipeQueries.computeIfAbsent(key,k->source.patterns(k).stream().filter(p->!branchCounts.containsKey(p.getDefinition())).toList());}
    private boolean referencesAncestor(IPatternDetails pattern,Set<AEKey> path){
        var keys=patternReferences.computeIfAbsent(pattern,p->{
            var result=new HashSet<AEKey>();for(var out:p.getOutputs())result.add(out.what());
            for(var in:p.getInputs())if(in.getPossibleInputs().length>0)result.add(in.getPossibleInputs()[0].what());
            return Set.copyOf(result);
        });
        for(var key:path)if(keys.contains(key))return true;return false;
    }
    private void recordMissing(State state,AEKey key,ExactCount amount){
        if(amount.isZero())return;
        if(acyclicTrial)throw PROBE_MISSING;
        add(state.missing,key,amount);
    }
    public static final class BudgetExceeded extends IllegalArgumentException {
        public BudgetExceeded(String message){super(message);}
    }
    private static final int MAX_DEPTH = 128;
    private static final int MAX_REUSABLE_TRANSITIONS = 1024;
    private static final int MAX_REUSABLE_PERIOD = 64;

    public ExactCraftingPlanner(Source source) { this(source,false); }
    public ExactCraftingPlanner(Source source, boolean timePlanning) { this.source = source; this.timePlanning = timePlanning; }

    public static ExactCraftingPlan plan(IGrid grid, IActionSource actionSource, Level level,
            AEKey output, ExactCount amount) {
        return prepare(grid,actionSource,level,output,amount).get();
    }
    /** Snapshot network/recipe queries on the server thread; the returned job uses no world access. */
    public static java.util.function.Supplier<ExactCraftingPlan> prepare(IGrid grid,IActionSource actionSource,
            Level level,AEKey output,ExactCount amount) {
        return prepare(grid,actionSource,level,output,amount,false);
    }
    /** Server-thread snapshot with the recursive-time symbolic planner hint. */
    public static java.util.function.Supplier<ExactCraftingPlan> prepare(IGrid grid,IActionSource actionSource,
            Level level,AEKey output,ExactCount amount,boolean timePlanning) {
        var snapshot = snapshot(grid,actionSource,level,output,timePlanning);
        while (!snapshot.step()) { /* synchronous compatibility entry point */ }
        return () -> new ExactCraftingPlanner(snapshot,timePlanning).plan(output,amount);
    }
    /** Incremental server-thread snapshot. Never reuse this inventory across orders. */
    public static Snapshot snapshot(IGrid grid,IActionSource actionSource,Level level,AEKey output) {
        return snapshot(grid,actionSource,level,output,false);
    }
    public static Snapshot snapshot(IGrid grid,IActionSource actionSource,Level level,AEKey output,boolean timePlanning) {
        return new Snapshot(grid,actionSource,level,output,timePlanning);
    }
    public static final class Snapshot implements Source {
        private final appeng.api.storage.MEStorage inventory;
        private final appeng.api.networking.crafting.ICraftingService crafting;
        private final IActionSource actionSource;
        private final Level world;
        private final Map<AEKey,Long> stock = new LinkedHashMap<>();
        private final Map<AEKey,List<IPatternDetails>> recipes = new LinkedHashMap<>();
        private final Set<AEKey> emits = new HashSet<>();
        private PlanningCatalog catalog;
        private final AEKey root;
        private int restarts;
        private final Map<AEKey,AEKey> processingChoices=new LinkedHashMap<>();
        private final boolean jointCatalog;
        private final java.util.IdentityHashMap<IPatternDetails.IInput,Map<AEKey,Boolean>> valid = new java.util.IdentityHashMap<>();
        private final java.util.IdentityHashMap<IPatternDetails.IInput,Map<AEKey,AEKey>> remainders = new java.util.IdentityHashMap<>();
        private final java.util.IdentityHashMap<IPatternDetails.IInput,AEKey> fuzzy = new java.util.IdentityHashMap<>();
        private final java.util.IdentityHashMap<IPatternDetails.IInput,GenericStack[]> templates = new java.util.IdentityHashMap<>();
        private appeng.api.stacks.KeyCounter inputStock;
        private final java.util.ArrayDeque<AEKey> pending = new java.util.ArrayDeque<>();
        private final Set<AEKey> discovered = new HashSet<>();
        private final int maxKeys=org.ae2ts.ae2ts.Config.exactPlannerMaxSnapshotKeys;
        private Snapshot(IGrid grid,IActionSource source,Level level,AEKey output,boolean timePlanning) {
            inventory=grid.getStorageService().getInventory(); crafting=grid.getCraftingService();
            actionSource=source;world=level;jointCatalog=timePlanning;catalog=timePlanning?PlanningCatalog.open(crafting):null;
            root=InjectorPatternMatching.plain(output);enqueue(root);
        }
        private void restart(){
            // A partial index and any already resolved material choices belong to one provider revision.
            if(++restarts>8)throw new BudgetExceeded("Crafting patterns kept changing during time planning");
            catalog=PlanningCatalog.open(crafting);
            pending.clear();discovered.clear();stock.clear();recipes.clear();emits.clear();
            valid.clear();remainders.clear();fuzzy.clear();templates.clear();processingChoices.clear();
            inputStock=null;enqueue(root);
        }
        private void enqueue(AEKey key) {
            if(discovered.add(key)) {
                if(discovered.size()>maxKeys) throw new BudgetExceeded("Exact snapshot resource limit exceeded: "+discovered.size()+" > "+maxKeys+" (exactPlannerMaxSnapshotKeys)");
                pending.add(key);
            }
        }
        public boolean step() {
            if(Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException();
            if(pending.isEmpty())return true;
            if(catalog!=null&&!catalog.current(crafting))restart();
            if(catalog!=null&&!catalog.step(crafting,maxKeys))return false;
            var key=pending.remove();
            stock.put(key,Math.max(0,org.ae2ts.ae2ts.storage.TimeCraftingAccess.call(key,actionSource,()->inventory.extract(key,Long.MAX_VALUE,Actionable.SIMULATE,actionSource))));
            if(crafting.canEmitFor(key)) { emits.add(key); recipes.put(key,List.of()); return pending.isEmpty(); }
            var patterns=jointCatalog?catalog.patterns(key):List.copyOf(crafting.getCraftingFor(key));recipes.put(key,patterns);
            if(jointCatalog)for(var pattern:patterns)for(var out:pattern.getOutputs())enqueue(out.what());
            for(var pattern:patterns) for(var input:pattern.getInputs()) {
                if(templates.containsKey(input))continue; // A byproduct can lead back to the same input.
                var candidates=input.getPossibleInputs();
                if(candidates.length==0) throw new IllegalArgumentException("Pattern has no input candidates");
                if(InjectorPatternMatching.injector(candidates[0].what())) {
                    if(inputStock==null)inputStock=inventory.getAvailableStacks();
                    var expanded=new java.util.ArrayList<GenericStack>(java.util.Arrays.asList(candidates));
                    for(var stored:inputStock)if(stored.getLongValue()>0&&InjectorPatternMatching.same(stored.getKey(),candidates[0].what())
                            &&expanded.stream().noneMatch(s->s.what().equals(stored.getKey())))
                        expanded.add(new GenericStack(stored.getKey(),candidates[0].amount()));
                    candidates=expanded.toArray(GenericStack[]::new);
                }
                // AE's executor searches the fuzzy inventory index and validates every actual key.
                // Snapshot those same candidates so component-aware inputs do not falsely report missing.
                if(inputStock==null)inputStock=inventory.getAvailableStacks();
                var expanded=new LinkedHashSet<GenericStack>(java.util.Arrays.asList(candidates));
                for(var candidate:candidates)for(var stored:inputStock.findFuzzy(candidate.what(),appeng.api.config.FuzzyMode.IGNORE_ALL))
                    if(stored.getLongValue()>0&&input.isValid(stored.getKey(),world))expanded.add(new GenericStack(stored.getKey(),candidate.amount()));
                candidates=expanded.toArray(GenericStack[]::new);
                templates.put(input,candidates);
                var validity=valid.computeIfAbsent(input,k->new LinkedHashMap<>());
                var returns=remainders.computeIfAbsent(input,k->new LinkedHashMap<>());
                for(var candidate:candidates) {
                    enqueue(candidate.what());
                    validity.put(candidate.what(),input.isValid(candidate.what(),world));
                    returns.put(candidate.what(),input.getRemainingKey(candidate.what()));
                }
                var primary=candidates[0];var chosen=InjectorPatternMatching.plain(primary.what());
                // Native processing inputs match a single key, independent of batch multiplier.
                // Cache even a failed fuzzy search for repeated leaves in this snapshot only.
                boolean simple=pattern.getClass()==appeng.crafting.pattern.AEProcessingPattern.class
                        && candidates.length==1&&!InjectorPatternMatching.injector(primary.what());
                var cached=simple?processingChoices.get(chosen):null;
                if(cached!=null)chosen=cached;
                else if(!crafting.canEmitFor(chosen)&&crafting.getCraftingFor(chosen).isEmpty()) {
                    for(var candidate:candidates) if(candidate.amount()==primary.amount()) {
                        var found=crafting.getFuzzyCraftable(candidate.what(),k->input.isValid(k,world));
                        if(found!=null) {chosen=found;break;}
                    }
                    if(simple)processingChoices.put(primary.what(),chosen);
                }
                fuzzy.put(input,chosen);enqueue(chosen);
                if(!validity.containsKey(chosen)){
                    validity.put(chosen,input.isValid(chosen,world));returns.put(chosen,input.getRemainingKey(chosen));
                }
            }
            return pending.isEmpty();
        }
        @Override public long available(AEKey key) { return stock.getOrDefault(key,0L); }
        public int catalogKeys(){return catalog==null?0:catalog.scanned();}
        public int materialKeys(){return stock.size();}
        int restarts(){return restarts;}
        @Override public List<IPatternDetails> patterns(AEKey key) { return recipes.getOrDefault(key,List.of()); }
        @Override public java.util.Collection<IPatternDetails> allPatterns(){var all=new java.util.LinkedHashSet<IPatternDetails>();recipes.values().forEach(all::addAll);return List.copyOf(all);}
        @Override public boolean canEmit(AEKey key) { return emits.contains(key); }
        @Override public Level level() { throw new IllegalStateException("Snapshot cannot access the world"); }
        @Override public boolean isValid(IPatternDetails.IInput input,AEKey key) { return valid.get(input).getOrDefault(key,false); }
        @Override public AEKey remaining(IPatternDetails.IInput input,AEKey key) { return remainders.get(input).get(key); }
        @Override public AEKey fuzzyInput(IPatternDetails.IInput input) { return fuzzy.get(input); }
        @Override public GenericStack[] templates(IPatternDetails.IInput input) { return templates.get(input); }
    }
    public ExactCraftingPlan plan(AEKey output,ExactCount amount,Map<appeng.api.stacks.AEItemKey,ExactCount> branches){
        branchCounts=Map.copyOf(branches);try{return plan(output,amount);}finally{branchCounts=Map.of();}
    }
    public ExactCraftingPlan plan(AEKey output, ExactCount amount) {
        output=InjectorPatternMatching.plain(output);
        if (amount.signum() <= 0) throw new IllegalArgumentException("Order must be positive");
        visits = 0;
        jointDiagnostic = null;
        route = "init";
        maxVisits=org.ae2ts.ae2ts.Config.exactPlannerMaxVisits;
        maxTreeNodes=org.ae2ts.ae2ts.Config.exactPlannerMaxTreeNodes;
        deadline=System.nanoTime()+org.ae2ts.ae2ts.Config.exactPlannerMaxSeconds*1_000_000_000L;
        compactTreeNodes=null;
        address.clear(); treeNodes.clear();solvingCycles.clear();bootstrapBlocked.clear();cycleComponents=null;ringCache.clear();materialSteps.clear();acyclicTrial=false;stockOnly=false;
        recipeQueries.clear();patternReferences.clear();sequentialPatterns.clear();acyclicAborts=0;
        cycleCandidates.clear();compiledCycles.clear();cycleCompileHits=0;
        fundedLoops=seedBootstraps=reusableTransitions=pooledSeeds=0;
        address.add(output); rememberNode();
        var state = new State();
        if(branchCounts.isEmpty()&&timePlanning&&!Boolean.getBoolean("ae2ts.disableJointPlanner")){
            BigInteger expanded=null;try{expanded=amount.toBigInteger(100);}catch(IllegalArgumentException|ArithmeticException unsupported){}
            var jointSource=new Source(){
                public long available(AEKey key){return source.available(key);}
                public List<IPatternDetails> patterns(AEKey key){return recipes(key);}
                public java.util.Collection<IPatternDetails> allPatterns(){return source.allPatterns();}
                public boolean canEmit(AEKey key){return source.canEmit(key);}
                public Level level(){return source.level();}
                public GenericStack[] templates(IPatternDetails.IInput in){return source.templates(in);}
                public boolean isValid(IPatternDetails.IInput in,AEKey key){return source.isValid(in,key);}
                public AEKey remaining(IPatternDetails.IInput in,AEKey key){return source.remaining(in,key);}
            };
            route="joint";
            jointDiagnostic=new JointMaterialPlanner(jointSource,()->visit(0),deadline);
            var joint=expanded==null?null:jointDiagnostic.plan(output,expanded);
            if(joint!=null){
                joint.used().forEach((k,n)->state.used.put(k,ExactCount.of(n)));
                joint.emitted().forEach((k,n)->state.emitted.put(k,ExactCount.of(n)));
                joint.surplus().forEach((k,n)->state.produced.put(k,ExactCount.of(n)));
                joint.tasks().forEach((k,n)->{state.tasks.put(k,ExactCount.of(n));state.operations=state.operations.add(ExactCount.of(n));});
                state.schedule.addAll(joint.schedule());state.cyclic=true;
                add(state.byteAmounts,Math.max(1,output.getAmountPerByte()),amount.multiply(8));
                joint.tasks().forEach((pattern,n)->{
                    for(var input:pattern.getInputs()){
                        var s=source.templates(input)[0];
                        add(state.byteAmounts,Math.max(1,s.what().getAmountPerByte()),ExactCount.of(n).multiply(s.amount()).multiply(input.getMultiplier()).multiply(8));
                    }
                });
                return new ExactCraftingPlan(output,amount,totalBytes(state),state.used,state.missing,state.emitted,state.tasks,state.produced,true,Map.of(),Set.of(),state.schedule);
            }
        }
        // AE ignores existing final-output stock for the complete dependency tree.
        state.available.put(output, ExactCount.ZERO);
        if(!branchCounts.isEmpty()){
            route="explicit-branches";
            // Edited growth branches may borrow real final stock to start. It
            // must be paid back before any new output satisfies the order.
            state.available.put(output,ExactCount.of(source.available(output)));
            // Explicit branch firings share one transactional inventory with the original order.
            // Their entire output remains available to subsequent steps; the root consumes only its request.
            var availablePatterns=new LinkedHashMap<appeng.api.stacks.AEItemKey,IPatternDetails>();
            for(var p:source.allPatterns())availablePatterns.put(p.getDefinition(),p);
            var remainingBranches=new LinkedHashMap<>(branchCounts);
            while(!remainingBranches.isEmpty()){
                boolean progressed=false;
                for(var e:new java.util.ArrayList<>(remainingBranches.entrySet())){
                    var pattern=availablePatterns.get(e.getKey());if(pattern==null)throw new IllegalArgumentException("Edited branch pattern is offline or changed");
                    if(e.getValue().isZero()){remainingBranches.remove(e.getKey());progressed=true;continue;}
                    boolean blocked=false;
                    for(var input:pattern.getInputs())for(var option:source.templates(input))for(var other:remainingBranches.keySet())if(!other.equals(e.getKey())&&!remainingBranches.get(other).isZero()){
                        var producer=availablePatterns.get(other);if(producer!=null&&producer.getOutputs().stream().anyMatch(out->out.what().equals(option.what())))blocked=true;
                    }
                    if(blocked)continue;
                    if(e.getValue().signum()<0)throw new IllegalArgumentException("Negative branch count");
                    if(!e.getValue().isZero())runPattern(state,pattern,e.getValue(),Set.of(pattern.getPrimaryOutput().what()),0);
                    remainingBranches.remove(e.getKey());progressed=true;
                }
                if(!progressed)throw new IllegalArgumentException("Edited branches form a dependency cycle; edit one branch at a time");
            }
            var borrowed=state.used.getOrDefault(output,ExactCount.ZERO)
                    .add(state.missing.getOrDefault(output,ExactCount.ZERO));
            state.available.put(output,ExactCount.ZERO);
            request(state,output,amount.add(borrowed),false,new HashSet<>(),0);
            // The loan was already charged as a recipe input, not a second order.
            add(state.byteAmounts,Math.max(1,output.getAmountPerByte()),borrowed.multiply(-8));
            add(state.produced,output,borrowed);
            state.cyclic=true;
        } else if (timePlanning && tryTimePlan(state, output, amount)) {
            route="deterministic";
            // The fast path has already filled the same exact ledger used by the
            // ordinary planner.  No display or execution quantity is approximated.
        } else {
            route="recursive";
            request(state, output, amount, true, new HashSet<>(), 0);
            if(state.cyclic&&!state.missing.isEmpty())retrySharedSeeds(state,output,amount);
        }
        if(state.produced.values().stream().anyMatch(n->n.signum()<0))
            throw new IllegalArgumentException("Cyclic route could not establish a nonnegative material balance");
        // Repeated seed transitions may scale across the displayed long boundary.
        // Normalize only this display split; the combined demand remains exact.
        for(var key:state.infiniteKeys){
            var total=state.used.getOrDefault(key,ExactCount.ZERO).add(state.infiniteCompletion.getOrDefault(key,ExactCount.ZERO));
            var stored=total.min(ExactCount.of(Long.MAX_VALUE));state.used.put(key,stored);
            var excess=total.subtract(stored);if(excess.isZero())state.infiniteCompletion.remove(key);else state.infiniteCompletion.put(key,excess);
        }
        return new ExactCraftingPlan(output, amount, totalBytes(state), state.used,
                state.missing, state.emitted, state.tasks, state.produced, state.multiplePaths, state.infiniteCompletion,state.infiniteKeys,
                state.cyclic?state.schedule:List.of());
    }
    /**
     * A compact DAG is exact when each recipe has a single output, no
     * substitutes/returns, and no stocked intermediate. Other graphs retain the
     * transactional solver. Path multiplicities preserve AE tree memory without
     * allocating an exponentially expanded tree.
     */
    private ExactCount compactTreeNodes;
    private boolean tryTimePlan(State state, AEKey output, ExactCount amount) {
        var graph = new LinkedHashMap<AEKey,IPatternDetails>();
        var order = new java.util.ArrayList<AEKey>();
        if (!compileDeterministic(output,output,new HashSet<>(),new HashSet<>(),graph,order,0)) return false;
        java.util.Collections.reverse(order);
        var references=new java.util.HashMap<AEKey,BigInteger>();references.put(output,BigInteger.ONE);
        // Count root paths, including sharing inherited through an ancestor.
        // their original visit order must remain in the transactional solver.
        for(var key:order) {
            var pattern=graph.get(key);if(pattern==null)continue;
            var count=references.get(key);
            if(pattern.getPrimaryOutput().amount()!=1&&count.compareTo(BigInteger.ONE)>0)return false;
            for(var input:pattern.getInputs())references.merge(input.getPossibleInputs()[0].what(),count,BigInteger::add);
        }
        var demand = new LinkedHashMap<AEKey,ExactCount>();
        var paths = new LinkedHashMap<AEKey,ExactCount>();
        demand.put(output,amount); paths.put(output,ExactCount.ONE);
        compactTreeNodes=ExactCount.ONE;
        add(state.byteAmounts,Math.max(1,output.getAmountPerByte()),amount.multiply(8));
        for(var key:order) {
            visit(0);
            var requested=demand.getOrDefault(key,ExactCount.ZERO);
            if(requested.isZero()) continue;
            var pattern=graph.get(key);
            if(pattern==null) {
                var remaining=key.equals(output)?requested:takeStored(state,key,requested);
                if(!remaining.isZero()) add(source.canEmit(key)?state.emitted:state.missing,key,remaining);
                continue;
            }
            var multiplicity=paths.get(key);
            long outputAmount=pattern.getPrimaryOutput().amount();
            var times=requested.divideCeiling(outputAmount);
            for(var input:pattern.getInputs()) {
                var template=input.getPossibleInputs()[0];
                var inputAmount=times.multiply(input.getMultiplier()).multiply(template.amount());
                add(demand,template.what(),inputAmount);
                add(paths,template.what(),multiplicity);
                add(state.byteAmounts,Math.max(1,template.what().getAmountPerByte()),inputAmount.multiply(8));
                compactTreeNodes=compactTreeNodes.add(multiplicity);
            }
            add(state.produced,key,times.multiply(outputAmount).subtract(requested));
            add(state.tasks,pattern,times);
            state.operations=state.operations.add(times);
        }
        return true;
    }
    private boolean compileDeterministic(AEKey key,AEKey root,Set<AEKey> path,Set<AEKey> visited,
            Map<AEKey,IPatternDetails> graph,java.util.List<AEKey> order,int depth) {
        visit(depth);
        if(visited.contains(key)) return true;
        if(!path.add(key)) return false;
        var patterns=recipes(key);
        boolean leaf=source.canEmit(key) || (!key.equals(root)&&source.infinite(key)) || patterns.isEmpty();
        if(!leaf) {
            if(patterns.size()!=1 || (!key.equals(root)&&source.available(key)>0)) return false;
            var pattern=patterns.getFirst();
            if(pattern.getOutputs().size()!=1 || !pattern.getPrimaryOutput().what().equals(key)
                    || pattern.getPrimaryOutput().amount()<=0) return false;
            graph.put(key,pattern);
            for(var input:pattern.getInputs()) {
                var possible=source.templates(input);
                if(possible.length!=1 || input.getMultiplier()<=0 || possible[0].amount()<=0
                        || source.remaining(input,possible[0].what())!=null
                        || !source.isValid(input,possible[0].what())
                        || !source.fuzzyInput(input).equals(possible[0].what())) return false;
                if(!compileDeterministic(possible[0].what(),root,path,visited,graph,order,depth+1)) return false;
            }
        }
        path.remove(key);visited.add(key);order.add(key);return true;
    }
    private static final class State {
        final Map<AEKey,ExactCount> pooled=new LinkedHashMap<>();
        final java.util.Set<AEKey> infiniteKeys = new HashSet<>();
        final Map<AEKey,ExactCount> infiniteCompletion = new LinkedHashMap<>();
        final Map<AEKey, ExactCount> available = new LinkedHashMap<>();
        final Map<AEKey, ExactCount> produced = new LinkedHashMap<>();
        final Map<AEKey, ExactCount> used = new LinkedHashMap<>();
        final Map<AEKey, ExactCount> missing = new LinkedHashMap<>();
        final Map<AEKey, ExactCount> emitted = new LinkedHashMap<>();
        final Map<IPatternDetails, ExactCount> tasks = new LinkedHashMap<>();
        final Map<Integer, ExactCount> byteAmounts = new LinkedHashMap<>();
        ExactCount operations = ExactCount.ZERO;
        boolean multiplePaths;
        boolean cyclic;
        final java.util.ArrayList<ExactSchedule.Part> schedule=new java.util.ArrayList<>();
        State() {}
        State(State old) {
            pooled.putAll(old.pooled);
            infiniteKeys.addAll(old.infiniteKeys); infiniteCompletion.putAll(old.infiniteCompletion);
            available.putAll(old.available); produced.putAll(old.produced); used.putAll(old.used);
            missing.putAll(old.missing); emitted.putAll(old.emitted); tasks.putAll(old.tasks);
            byteAmounts.putAll(old.byteAmounts); operations = old.operations; multiplePaths = old.multiplePaths;
            cyclic=old.cyclic;schedule.addAll(old.schedule);
        }
        void apply(State from) {
            replace(pooled,from.pooled);
            infiniteKeys.clear(); infiniteKeys.addAll(from.infiniteKeys); replace(infiniteCompletion,from.infiniteCompletion);
            replace(available, from.available); replace(produced, from.produced); replace(used, from.used);
            replace(missing, from.missing); replace(emitted, from.emitted); replace(tasks, from.tasks);
            replace(byteAmounts, from.byteAmounts); operations = from.operations; multiplePaths = from.multiplePaths;
            cyclic=from.cyclic;schedule.clear();schedule.addAll(from.schedule);
        }
        private static <K> void replace(Map<K, ExactCount> target, Map<K, ExactCount> from) { target.clear(); target.putAll(from); }
    }
    private void visit(int depth) {
        if (Thread.currentThread().isInterrupted()) throw new java.util.concurrent.CancellationException("Exact calculation canceled");
        if(++visits>maxVisits)throw new BudgetExceeded("Exact solver visit limit exceeded: "+visits+" > "+maxVisits+" (exactPlannerMaxVisits)");
        if(depth>MAX_DEPTH)throw new BudgetExceeded("Exact dependency depth limit exceeded: "+depth+" > "+MAX_DEPTH);
        if(System.nanoTime()-deadline>=0)throw new BudgetExceeded("Exact calculation time limit exceeded (exactPlannerMaxSeconds)");
    }
    private void rememberNode(){
        treeNodes.add(List.copyOf(address));
        if(treeNodes.size()>maxTreeNodes)throw new BudgetExceeded("Exact retained tree node limit exceeded: "+treeNodes.size()+" > "+maxTreeNodes+" (exactPlannerMaxTreeNodes)");
    }
    private ExactCount takeStored(State state, AEKey key, ExactCount requested) {
        var remaining = requested;
        var fromCrafting = state.produced.getOrDefault(key, ExactCount.ZERO).min(remaining);
        remaining = remaining.subtract(fromCrafting);
        add(state.produced, key, fromCrafting.multiply(-1));
        if (remaining.isZero()) return remaining;
        if (source.infinite(key) && !key.equals(address.getFirst())) {
            state.infiniteKeys.add(key);
            var total = state.used.getOrDefault(key,ExactCount.ZERO)
                    .add(state.infiniteCompletion.getOrDefault(key,ExactCount.ZERO)).add(remaining);
            var shown = total.min(ExactCount.of(Long.MAX_VALUE));
            state.used.put(key,shown);
            var extra = total.subtract(shown);
            if (extra.isZero()) state.infiniteCompletion.remove(key); else state.infiniteCompletion.put(key,extra);
            return ExactCount.ZERO;
        }
        var available = state.available.computeIfAbsent(key, k -> ExactCount.of(source.available(k)));
        var taken = available.min(remaining);
        // Retain a zero reservation: removing the key would read the network stock again.
        state.available.put(key, available.subtract(taken));
        add(state.used, key, taken);
        return remaining.subtract(taken);
    }
    // A sibling can spend the last seed before a later branch discovers its
    // need to amplify. Pool those consumers once, on a clean transaction. Do
    // not count the growth recipe's own seed as downstream demand.
    private void retrySharedSeeds(State state,AEKey output,ExactCount amount){
        var growth=new HashSet<AEKey>();
        for(var p:state.tasks.keySet()){
            var key=p.getPrimaryOutput().what();
            if(!key.equals(output)&&state.missing.containsKey(key)&&state.used.containsKey(key)
                    &&consumesTarget(p,key)&&java.util.Arrays.stream(p.getInputs()).allMatch(in->source.templates(in).length==1)
                    &&recipeDelta(p).get(key).signum()>0)growth.add(key);
        }
        if(growth.isEmpty())return;
        var retry=new State();retry.available.put(output,ExactCount.ZERO);
        var seen=new HashSet<AEKey>();var shared=new HashSet<AEKey>();
        for(var task:state.tasks.entrySet()){
            visit(0);
            var p=task.getKey();
            for(var input:p.getInputs()){
                var options=source.templates(input);if(options.length!=1)continue;
                var s=options[0];var k=s.what();
                if(!growth.contains(k)||p.getOutputs().stream().anyMatch(o->o.what().equals(k))
                        ||source.remaining(input,k)!=null)continue;
                if(!seen.add(k))shared.add(k);
                add(retry.pooled,k,task.getValue().multiply(input.getMultiplier()).multiply(s.amount()));
            }
        }
        retry.pooled.keySet().retainAll(shared);
        if(retry.pooled.isEmpty())return;
        try{
            request(retry,output,amount,true,new HashSet<>(),0);
            if(fewerMissing(retry,state)&&retry.produced.values().stream().noneMatch(n->n.signum()<0)){
                state.apply(retry);pooledSeeds=shared.size();
            }
        }catch(BudgetExceeded limit){throw limit;}
        catch(IllegalArgumentException | ArithmeticException invalid){ /* keep the original shortage preview */ }
    }
    private void request(State state, AEKey key, ExactCount amount, boolean root, Set<AEKey> path, int depth) {
        visit(depth);
        rememberNode();
        if(!root&&!acyclicTrial&&!stockOnly&&!solvingCycles.contains(key)&&!state.pooled.isEmpty()){
            var total=state.pooled.remove(key);
            if(total!=null&&total.compareTo(amount)>0){
                request(state,key,total,false,path,depth);
                var retained=total.subtract(amount);
                add(state.produced,key,retained);
                add(state.byteAmounts,Math.max(1,key.getAmountPerByte()),retained.multiply(-8));
                return;
            }
        }
        add(state.byteAmounts, Math.max(1, key.getAmountPerByte()), amount.multiply(8));
        if(stockOnly){var missing=root?amount:takeStored(state,key,amount);recordMissing(state,key,missing);return;}
        if(!root){
            var available=state.available.get(key);
            if(available==null)available=ExactCount.of(source.available(key));
            var held=state.produced.getOrDefault(key,ExactCount.ZERO).add(available);
            // A fully funded input is an exact finite withdrawal, not a cycle
            // subproblem. Preserve root semantics: final stock is seed only.
            if(held.compareTo(amount)>=0){takeStored(state,key,amount);return;}
        }
        if(!acyclicTrial&&!solvingCycles.contains(key)){
            if(tryStoredRecipe(state,key,amount,root,path,depth))return;
            boolean cyclic=cycleComponents!=null&&cycleComponents.containsKey(key);
            boolean onlySelf=cyclic&&recipes(key).stream().allMatch(p->consumesTarget(p,key));
            if(cyclic&&!onlySelf&&!path.contains(key)&&tryAcyclicRoute(state,key,amount,root,path,depth))return;
            var cyclePreview=seededCycle(state,key,amount,root,path,depth);
            if(cyclePreview!=null){
                if(onlySelf||equalCounts(cyclePreview.missing,state.missing)||recipes(key).size()==1){
                    state.apply(cyclePreview);return;
                }
                // An incomplete loop is still a valid shortage preview. Compare it
                // with other producers from the very same unspent inventory.
                var alternate=new State(state);
                try{
                    requestOrdinary(alternate,key,amount,root,path,depth);
                    if(equalCounts(alternate.missing,state.missing)||betterCycle(alternate,cyclePreview,state)){
                        state.apply(alternate);return;
                    }
                }catch(BudgetExceeded limit){throw limit;}
                catch(IllegalArgumentException | ArithmeticException invalid){ /* retain the proven loop */ }
                state.apply(cyclePreview);return;
            }
        }
        requestOrdinary(state,key,amount,root,path,depth);
    }
    private boolean consumesTarget(IPatternDetails pattern,AEKey key){
        for(var input:pattern.getInputs()){
            var choices=source.templates(input);
            if(choices.length==1 && choices[0].what().equals(key))return true;
        }
        return false;
    }
    private void requestOrdinary(State state, AEKey key, ExactCount amount, boolean root, Set<AEKey> path, int depth) {
        // The requested final output must actually be crafted, even when it is already stored.
        var remaining = root ? amount : takeStored(state, key, amount);
        if (remaining.isZero()) return;
        if (source.canEmit(key)) { add(state.emitted, key, remaining); return; }
        if (path.contains(key)) {recordMissing(state,key,remaining);return;}
        var nextPath = new HashSet<>(path); nextPath.add(key);
        var patterns = recipes(key).stream().filter(pattern -> !bootstrapBlocked.contains(pattern))
                // Gross output is never a valid divisor for a self-consuming
                // pattern. In particular it cannot bootstrap its own first input.
                .filter(pattern -> !consumesTarget(pattern,key))
                .filter(pattern -> !referencesAncestor(pattern,path)).toList();
        for (var pattern : patterns) for (int i = 0; i < pattern.getInputs().length; i++) {
            address.add(pattern); address.add(i); rememberNode();
            address.removeLast(); address.removeLast();
        }
        if (patterns.isEmpty()) { recordMissing(state,key,remaining); return; }
        state.multiplePaths |= patterns.size() > 1;
        // A deterministic branch needs no speculative copy of the entire ledger.
        // An outer alternative already owns its isolated trial, when present.
        if(patterns.size()==1) {
            var pattern=patterns.getFirst();long count=0;
            for(var out:pattern.getOutputs())if(out.what().equals(key))count=Math.addExact(count,out.amount());
            if(count<=0)throw new IllegalArgumentException("Pattern has no positive requested output");
            runPattern(state,pattern,remaining.divideCeiling(count),nextPath,depth);
            add(state.produced,key,remaining.multiply(-1));return;
        }
        IllegalArgumentException unsupported = null;
        // Preserve pattern priority while sharing the finite stock across alternatives.
        // Each trial is isolated; a failed branch can never reserve real materials.
        for (var pattern : patterns) {
            visit(depth);
            long count = 0;
            for (var output : pattern.getOutputs()) if (output.what().equals(key)) count = Math.addExact(count,output.amount());
            if (count <= 0) { unsupported = new IllegalArgumentException("Pattern has no positive requested output"); continue; }
            var times = remaining.divideCeiling(count);
            try {
                var candidate = trial(state,pattern,times,nextPath,depth);
                if (equalCounts(candidate.missing,state.missing)) {
                    add(candidate.produced,key,remaining.multiply(-1));
                    state.apply(candidate);
                    return;
                }
                // All ordinary stored quantities are long-valued. Binary search a bounded
                // feasible prefix; a full unbounded success was already checked above.
                long low = 0, high = times.min(ExactCount.of(Long.MAX_VALUE)).asLong().orElseThrow();
                State prefix = null;
                while (low < high) {
                    long mid = low + ((high - low) >>> 1) + 1;
                    var probe = trial(state,pattern,ExactCount.of(mid),nextPath,depth);
                    if (equalCounts(probe.missing,state.missing)) { low = mid; prefix = probe; }
                    else high = mid - 1;
                }
                if (low > 0) {
                    if (prefix == null || prefix.tasks.getOrDefault(pattern,ExactCount.ZERO)
                            .subtract(state.tasks.getOrDefault(pattern,ExactCount.ZERO)).compareTo(ExactCount.of(low)) != 0)
                        prefix = trial(state,pattern,ExactCount.of(low),nextPath,depth);
                    var produced = ExactCount.of(low).multiply(count).min(remaining);
                    add(prefix.produced,key,produced.multiply(-1));
                    state.apply(prefix); remaining = remaining.subtract(produced);
                    if (remaining.isZero()) return;
                }
            } catch (ProbeMissing missing) { continue;
            } catch (ArithmeticException invalid) {
                unsupported = new IllegalArgumentException("Invalid pattern amounts",invalid);
            } catch (BudgetExceeded limit) { throw limit;
            } catch (IllegalArgumentException invalid) { unsupported = invalid; }
        }
        // No combination could satisfy the complete request. Show the least-missing
        // remaining branch, retaining every already-feasible alternative allocation.
        if(acyclicTrial)throw PROBE_MISSING;
        State selected = null;
        for (var pattern : patterns) try {
            long count = 0;
            for (var out : pattern.getOutputs()) if (out.what().equals(key)) count = Math.addExact(count,out.amount());
            if (count <= 0) continue;
            var candidate = trial(state,pattern,remaining.divideCeiling(count),nextPath,depth);
            add(candidate.produced,key,remaining.multiply(-1));
            if (selected == null || fewerMissing(candidate,selected)) selected = candidate;
        } catch (BudgetExceeded limit) { throw limit;
        } catch (IllegalArgumentException | ArithmeticException invalid) {
            unsupported = new IllegalArgumentException(invalid.getMessage(),invalid);
        }
        if (selected == null) throw unsupported == null ? new IllegalArgumentException("No usable pattern") : unsupported;
        state.apply(selected);
    }
    private State trial(State state,IPatternDetails pattern,ExactCount times,Set<AEKey> path,int depth) {
        visit(depth);
        var candidate = new State(state);
        runPattern(candidate,pattern,times,path,depth);
        return candidate;
    }
    private record CycleStep(IPatternDetails pattern,long copies){}
    private record Cycle(List<CycleStep> word,Map<AEKey,BigInteger> seed,Map<AEKey,BigInteger> net,Set<AEKey> keys) {}
    private record MaterialStep(Map<AEKey,BigInteger> inputs,Map<AEKey,BigInteger> outputs){}
    private boolean tryAcyclicRoute(State state,AEKey key,ExactCount amount,boolean root,Set<AEKey> path,int depth){
        var trial=new State(state);acyclicTrial=true;
        try{
            request(trial,key,amount,root,path,depth);
            if(!equalCounts(state.missing,trial.missing)||trial.produced.values().stream().anyMatch(n->n.signum()<0))return false;
            // The outer request already accounts the same requested node.
            add(trial.byteAmounts,Math.max(1,key.getAmountPerByte()),amount.multiply(-8));
            state.apply(trial);return true;
        }catch(ProbeMissing unavailable){acyclicAborts++;return false;}
        catch(BudgetExceeded e){throw e;}catch(IllegalArgumentException|ArithmeticException unavailable){return false;}
        finally{acyclicTrial=false;}
    }
    private final java.util.IdentityHashMap<IPatternDetails,MaterialStep> materialSteps=new java.util.IdentityHashMap<>();
    private MaterialStep materialStep(IPatternDetails pattern){
        return materialSteps.computeIfAbsent(pattern,p->{
            var inputs=new LinkedHashMap<AEKey,BigInteger>();var outputs=new LinkedHashMap<AEKey,BigInteger>();
            for(var in:p.getInputs()){
                var candidates=source.templates(in);
                if(candidates.length!=1||!source.isValid(in,candidates[0].what())||candidates[0].amount()<=0||in.getMultiplier()<=0)
                    throw new IllegalArgumentException("Cycle requires an exact valid input allocation");
                var s=candidates[0];inputs.merge(s.what(),BigInteger.valueOf(s.amount()).multiply(BigInteger.valueOf(in.getMultiplier())),BigInteger::add);
                var returned=source.remaining(in,s.what());if(returned!=null)outputs.merge(returned,BigInteger.valueOf(in.getMultiplier()),BigInteger::add);
            }
            for(var s:p.getOutputs()){if(s.amount()<=0)throw new IllegalArgumentException("Invalid cycle output");outputs.merge(s.what(),BigInteger.valueOf(s.amount()),BigInteger::add);}
            return new MaterialStep(Map.copyOf(inputs),Map.copyOf(outputs));
        });
    }
    private Cycle scheduleCycle(Cycle cycle,State state){
        if(cycle.word().size()==1 && cycle.word().getFirst().copies()==1)return cycle;
        var held=new LinkedHashMap<AEKey,BigInteger>();var seed=new LinkedHashMap<AEKey,BigInteger>();
        var net=new LinkedHashMap<AEKey,BigInteger>();var left=new long[cycle.word().size()];
        for(var k:cycle.keys()){
            // The root's stored quantity may seed a cycle even though it is not a new product.
            var available=k.equals(address.getFirst())?ExactCount.of(source.available(k))
                    :state.available.getOrDefault(k,ExactCount.of(source.available(k)));
            var total=available.add(state.produced.getOrDefault(k,ExactCount.ZERO));
            // A firing count is long-valued; larger held quantities need only a bounded
            // projection for scheduling. Exact accounting remains in the State ledger.
            held.put(k,total.min(ExactCount.of(BigInteger.ONE.shiftLeft(128))).toBigInteger(100));
        }
        for(int i=0;i<left.length;i++)left[i]=cycle.word().get(i).copies();
        // Conservation alone cannot order competing withdrawals. Try a private,
        // bounded exact schedule before asking the bootstrap path for more seed.
        if(left.length<=16){
            var witness=new java.util.ArrayList<CycleStep>();
            if(orderSharedCycle(cycle,new LinkedHashMap<>(held),left.clone(),witness,new HashSet<>(),new int[]{512})){
                var prefix=new LinkedHashMap<AEKey,BigInteger>();var required=new LinkedHashMap<AEKey,BigInteger>();
                for(var firing:witness){var step=materialStep(firing.pattern());var n=BigInteger.valueOf(firing.copies());
                    for(var e:step.inputs().entrySet()){prefix.merge(e.getKey(),e.getValue().multiply(n).negate(),BigInteger::add);required.merge(e.getKey(),prefix.get(e.getKey()).negate().max(BigInteger.ZERO),BigInteger::max);}
                    step.outputs().forEach((k,v)->prefix.merge(k,v.multiply(n),BigInteger::add));
                }
                if(!prefix.equals(cycle.net()))throw new IllegalStateException("Shared schedule changed material balance");
                return new Cycle(List.copyOf(witness),required,cycle.net(),cycle.keys());
            }
        }
        var word=new java.util.ArrayList<CycleStep>();int remaining=left.length;
        while(remaining>0){
            visit(0);if(word.size()>=4096)return cycle; // Keep the earlier exact witness as a bounded fallback.
            int selected=-1;long copies=0;BigInteger leastDeficit=null;
            for(int i=0;i<left.length;i++)if(left[i]>0){
                var step=materialStep(cycle.word().get(i).pattern());long runnable=left[i];var deficit=BigInteger.ZERO;
                for(var e:step.inputs().entrySet())if(cycle.keys().contains(e.getKey())){
                    var stock=held.getOrDefault(e.getKey(),BigInteger.ZERO);var n=stock.divide(e.getValue());
                    runnable=Math.min(runnable,n.min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact());
                    deficit=deficit.add(e.getValue().subtract(stock).max(BigInteger.ZERO));
                }
                if(runnable>0){selected=i;copies=runnable;break;}
                if(selected<0||leastDeficit==null||deficit.compareTo(leastDeficit)<0){selected=i;leastDeficit=deficit;copies=0;}
            }
            if(selected<0)return cycle;
            var p=cycle.word().get(selected).pattern();var step=materialStep(p);
            if(copies==0){
                copies=1;
                for(var e:step.inputs().entrySet())if(cycle.keys().contains(e.getKey())){
                    var missing=e.getValue().subtract(held.getOrDefault(e.getKey(),BigInteger.ZERO)).max(BigInteger.ZERO);
                    held.merge(e.getKey(),missing,BigInteger::add);
                }
            }
            var factor=BigInteger.valueOf(copies);
            for(var e:step.inputs().entrySet()){
                net.merge(e.getKey(),e.getValue().multiply(factor).negate(),BigInteger::add);
                seed.merge(e.getKey(),net.get(e.getKey()).negate().max(BigInteger.ZERO),BigInteger::max);
                if(cycle.keys().contains(e.getKey()))held.merge(e.getKey(),e.getValue().multiply(factor).negate(),BigInteger::add);
            }
            for(var e:step.outputs().entrySet()){
                net.merge(e.getKey(),e.getValue().multiply(factor),BigInteger::add);
                if(cycle.keys().contains(e.getKey()))held.merge(e.getKey(),e.getValue().multiply(factor),BigInteger::add);
            }
            word.add(new CycleStep(p,copies));left[selected]-=copies;if(left[selected]==0)remaining--;
        }
        if(!net.equals(cycle.net()))throw new IllegalStateException("Cycle scheduling changed material balance");
        return new Cycle(List.copyOf(word),seed,cycle.net(),cycle.keys());
    }
    private boolean orderSharedCycle(Cycle cycle,Map<AEKey,BigInteger> held,long[] left,
            java.util.ArrayList<CycleStep> word,Set<List<Long>> failed,int[] budget){
        visit(0);if(--budget[0]<0||word.size()>=128)return false;
        var signature=java.util.Arrays.stream(left).boxed().toList();
        if(signature.stream().allMatch(n->n==0))return true;
        // The starting inventory and total firings are fixed for this search;
        // remaining firings uniquely determine the exact internal inventory.
        if(failed.contains(signature))return false;
        for(int i=0;i<left.length;i++)if(left[i]>0){
            var step=materialStep(cycle.word().get(i).pattern());long max=left[i];
            for(var e:step.inputs().entrySet())if(cycle.keys().contains(e.getKey()))
                max=Math.min(max,held.getOrDefault(e.getKey(),BigInteger.ZERO).divide(e.getValue()).min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact());
            if(max==0)continue;
            for(long count:max==1?new long[]{1}:new long[]{max,1}){
                var next=new LinkedHashMap<>(held);var factor=BigInteger.valueOf(count);
                step.inputs().forEach((k,n)->{if(cycle.keys().contains(k))next.merge(k,n.multiply(factor).negate(),BigInteger::add);});
                step.outputs().forEach((k,n)->{if(cycle.keys().contains(k))next.merge(k,n.multiply(factor),BigInteger::add);});
                left[i]-=count;word.add(new CycleStep(cycle.word().get(i).pattern(),count));
                if(orderSharedCycle(cycle,next,left,word,failed,budget))return true;
                word.removeLast();left[i]+=count;
                if(budget[0]<0)return false;
            }
        }
        failed.add(signature);return false;
    }
    /** A stocked direct recipe must not be replaced by a seed-preserving cycle. */
    private boolean tryStoredRecipe(State state,AEKey key,ExactCount amount,boolean root,Set<AEKey> path,int depth){
        if(recipes(key).isEmpty()||source.canEmit(key))return false;
        if(cycleComponents==null)discoverCycles((AEKey)address.getFirst());
        if(!cycleComponents.containsKey(key))return false;
        for(var pattern:recipes(key)){
            if(bootstrapBlocked.contains(pattern))continue;
            // Reusable and self-amplifying inputs need their existing sequential solver.
            if(java.util.Arrays.stream(pattern.getInputs()).anyMatch(in->java.util.Arrays.stream(source.templates(in)).anyMatch(s->
                    source.remaining(in,s.what())!=null||pattern.getOutputs().stream().anyMatch(out->out.what().equals(s.what())))))continue;
            long output=0;for(var out:pattern.getOutputs())if(out.what().equals(key))output=Math.addExact(output,out.amount());
            if(output<=0)continue;
            var trial=new State(state);var need=root?amount:takeStored(trial,key,amount);
            if(need.isZero()){state.apply(trial);return true;}
            var times=need.divideCeiling(output);
            var next=new HashSet<>(path);next.add(key);
            // Reuse the actual substitute allocation and shared finite ledger, but
            // prohibit recursive crafting while testing a stock-only candidate.
            stockOnly=true;
            try{runBatch(trial,pattern,times,next,depth);}finally{stockOnly=false;}
            if(!equalCounts(trial.missing,state.missing))continue;
            add(trial.produced,key,need.multiply(-1));state.apply(trial);return true;
        }
        return false;
    }
    private void discoverCycles(AEKey root){
        var edges=new LinkedHashMap<AEKey,Set<AEKey>>();var reverse=new LinkedHashMap<AEKey,Set<AEKey>>();
        var pending=new java.util.ArrayDeque<AEKey>();pending.add(root);
        while(!pending.isEmpty()){
            visit(0);var k=pending.remove();if(edges.containsKey(k))continue;
            if(edges.size()>=org.ae2ts.ae2ts.Config.exactPlannerMaxSnapshotKeys)throw new BudgetExceeded("Cycle graph resource limit exceeded");
            var deps=new java.util.LinkedHashSet<AEKey>();edges.put(k,deps);
            if(source.canEmit(k))continue;
            for(var p:recipes(k))for(var in:p.getInputs())for(var s:source.templates(in)){
                deps.add(s.what());reverse.computeIfAbsent(s.what(),x->new java.util.LinkedHashSet<>()).add(k);
                if(!edges.containsKey(s.what()))pending.add(s.what());
            }
        }
        // Iterative Kosaraju avoids a Java stack proportional to a large recipe graph.
        var seen=new HashSet<AEKey>();var order=new java.util.ArrayList<AEKey>();
        record Walk(AEKey key,boolean exit){}
        for(var k:edges.keySet()){
            var stack=new java.util.ArrayDeque<Walk>();stack.push(new Walk(k,false));
            while(!stack.isEmpty()){
                visit(0);var w=stack.pop();if(w.exit()){order.add(w.key());continue;}
                if(!seen.add(w.key()))continue;stack.push(new Walk(w.key(),true));
                for(var d:edges.get(w.key()))if(!seen.contains(d))stack.push(new Walk(d,false));
            }
        }
        cycleComponents=new java.util.HashMap<>();seen.clear();int id=0;
        for(int i=order.size()-1;i>=0;i--){
            var k=order.get(i);if(seen.contains(k))continue;
            var component=new java.util.ArrayList<AEKey>();var stack=new java.util.ArrayDeque<AEKey>();stack.push(k);
            while(!stack.isEmpty()){visit(0);var n=stack.pop();if(!seen.add(n))continue;component.add(n);for(var d:reverse.getOrDefault(n,Set.of()))stack.push(d);}
            if(component.size()>1||edges.get(k).contains(k)){for(var n:component)cycleComponents.put(n,id);id++;}
        }
    }
    private void cycleWords(AEKey root,AEKey key,Set<AEKey> seen,List<IPatternDetails> suffix,
            List<List<IPatternDetails>> words,int depth){
        if(++ringVisits>256||suffix.size()>=16)return;
        visit(depth);if(!seen.add(key))return;
        for(var p:recipes(key)){
            boolean exact=true;for(var in:p.getInputs())if(source.templates(in).length!=1)exact=false;
            if(!exact)continue;
            for(var in:p.getInputs()){
                var dependency=source.templates(in)[0].what();
                var next=new java.util.ArrayList<IPatternDetails>();next.add(p);next.addAll(suffix);
                if(dependency.equals(root)){words.add(List.copyOf(next));if(words.size()>=32)return;}
                else if(!seen.contains(dependency)&&java.util.Objects.equals(cycleComponents.get(root),cycleComponents.get(dependency))){
                    cycleWords(root,dependency,new HashSet<>(seen),next,words,depth+1);if(words.size()>=32)return;
                }
            }
        }
    }
    private Map<AEKey,BigInteger> recipeDelta(IPatternDetails p){
        var result=new LinkedHashMap<AEKey,BigInteger>();var step=materialStep(p);
        step.inputs().forEach((k,n)->result.merge(k,n.negate(),BigInteger::add));
        step.outputs().forEach((k,n)->result.merge(k,n,BigInteger::add));
        return result;
    }
    private Cycle compileCycle(AEKey target,List<IPatternDetails> recipes){
        var net=new LinkedHashMap<AEKey,BigInteger>();var seed=new LinkedHashMap<AEKey,BigInteger>();var keys=new java.util.LinkedHashSet<AEKey>();
        recipes.forEach(p->keys.add(p.getPrimaryOutput().what()));
        keys.add(target);
        var changes=recipes.stream().map(this::recipeDelta).toList();var copies=new long[recipes.size()];java.util.Arrays.fill(copies,1);
        // Integer firing counts for the ring: repair internal deficits until the whole
        // ring preserves its seeds and yields a positive requested product.
        boolean balanced=false;
        for(int attempt=0;attempt<256;attempt++){
            visit(0);net.clear();for(int i=0;i<recipes.size();i++){final var n=BigInteger.valueOf(copies[i]);changes.get(i).forEach((k,v)->net.merge(k,v.multiply(n),BigInteger::add));}
            AEKey deficient=null;BigInteger deficit=null;
            for(var k:keys){var d=(k.equals(target)?BigInteger.ONE:BigInteger.ZERO).subtract(net.getOrDefault(k,BigInteger.ZERO));if(d.signum()>0){deficient=k;deficit=d;break;}}
            if(deficient==null){balanced=true;break;}
            int producer=-1;for(int i=0;i<recipes.size();i++)if(changes.get(i).getOrDefault(deficient,BigInteger.ZERO).signum()>0){producer=i;break;}
            if(producer<0)return null;
            var gain=changes.get(producer).get(deficient);var extra=deficit.add(gain).subtract(BigInteger.ONE).divide(gain);
            if(extra.bitLength()>62||copies[producer]>Long.MAX_VALUE-extra.longValue())return null;
            copies[producer]+=extra.longValue();
        }
        if(!balanced)return null;
        // Consume the ring's positive intermediate surplus to make more of the
        // requested product before repeating it; unused internal surplus can
        // otherwise multiply external demand for the same final quantity.
        for(int i=0;i<recipes.size();i++){
            var change=changes.get(i);if(change.getOrDefault(target,BigInteger.ZERO).signum()<=0)continue;
            BigInteger extra=null;
            for(var k:keys){var d=change.getOrDefault(k,BigInteger.ZERO);if(d.signum()<0){var room=net.getOrDefault(k,BigInteger.ZERO).divide(d.negate());extra=extra==null?room:extra.min(room);}}
            if(extra==null||extra.signum()<=0||extra.bitLength()>62||copies[i]>Long.MAX_VALUE-extra.longValue())continue;
            copies[i]+=extra.longValue();final var times=extra;change.forEach((k,v)->net.merge(k,v.multiply(times),BigInteger::add));
        }
        net.clear();var word=new java.util.ArrayList<CycleStep>();
        for(int index=0;index<recipes.size();index++){
            var p=recipes.get(index);long count=copies[index];word.add(new CycleStep(p,count));
            var returned=new LinkedHashMap<AEKey,BigInteger>();
            for(var in:p.getInputs()){
                var s=source.templates(in)[0];if(s.amount()<=0||in.getMultiplier()<=0)return null;
                var n=BigInteger.valueOf(s.amount()).multiply(BigInteger.valueOf(in.getMultiplier())).multiply(BigInteger.valueOf(count));
                net.merge(s.what(),n.negate(),BigInteger::add);
                seed.merge(s.what(),net.get(s.what()).negate().max(BigInteger.ZERO),BigInteger::max);
                var r=source.remaining(in,s.what());if(r!=null)returned.merge(r,BigInteger.valueOf(in.getMultiplier()).multiply(BigInteger.valueOf(count)),BigInteger::add);
            }
            returned.forEach((k,n)->net.merge(k,n,BigInteger::add));
            for(var s:p.getOutputs()){if(s.amount()<=0)return null;net.merge(s.what(),BigInteger.valueOf(s.amount()).multiply(BigInteger.valueOf(count)),BigInteger::add);}
        }
        if(net.getOrDefault(target,BigInteger.ZERO).signum()<=0)return null;
        // Each internal resource must survive a complete ring. Otherwise it is finite fuel,
        // requiring a different ring/route rather than an unbounded amplification claim.
        if(keys.stream().anyMatch(k->net.getOrDefault(k,BigInteger.ZERO).signum()<0))return null;
        return new Cycle(word,seed,net,keys);
    }
    private State seededCycle(State state,AEKey key,ExactCount amount,boolean root,Set<AEKey> path,int depth){
        if(recipes(key).isEmpty()||source.canEmit(key))return null;
        if(cycleComponents==null)discoverCycles((AEKey)address.getFirst());
        boolean reusable=recipes(key).stream().anyMatch(p->java.util.Arrays.stream(p.getInputs()).anyMatch(in->
                source.templates(in).length==1&&(source.remaining(in,source.templates(in)[0].what())!=null
                ||p.getOutputs().stream().anyMatch(out->out.what().equals(source.templates(in)[0].what())))));
        if(!cycleComponents.containsKey(key)&&!reusable)return null;
        var held=state.produced.getOrDefault(key,ExactCount.ZERO).add(state.available.getOrDefault(key,ExactCount.of(source.available(key))));
        if(!root&&held.compareTo(amount)>=0)return null;
        var rotated=cycleCandidates.get(key);
        if(rotated==null){rotated=compileCycleCandidates(key,reusable);cycleCandidates.put(key,rotated);}
        if(rotated.isEmpty())return null;
        State best=null;
        var amplifiers=new java.util.ArrayList<Cycle>();
        var evaluated=new HashSet<Cycle>();
        for(var word:rotated){
            if(word.stream().anyMatch(bootstrapBlocked::contains))continue;
            Cycle cycle;
            try{
                var shape=new CycleShape(key,word);var cached=compiledCycles.get(shape);
                if(cached!=null){cycleCompileHits++;cycle=cached.orElse(null);}
                else {cycle=compileCycle(key,word);if(compiledCycles.size()<4096)compiledCycles.put(shape,java.util.Optional.ofNullable(cycle));}
                if(cycle==null)continue;cycle=scheduleCycle(cycle,state);
                // Rotated rings can schedule to the exact same witness for this
                // inventory. Evaluate that identical transaction only once.
                if(!evaluated.add(cycle))continue;
            }
            catch(BudgetExceeded e){throw e;}catch(IllegalArgumentException|ArithmeticException invalid){continue;}
            if(!java.util.Collections.disjoint(cycle.keys(),solvingCycles))continue;
            if(cycle.word().size()==1&&cycle.keys().size()==1&&cycle.seed().getOrDefault(key,BigInteger.ZERO).signum()>0)
                amplifiers.add(cycle);
            var trial=new State(state);trial.cyclic|=cycleComponents.containsKey(key)||word.size()>1;
            trial.multiplePaths|=recipes(key).size()>1;
            var guards=new HashSet<>(path);guards.addAll(cycle.keys());
            var oldSolving=new HashSet<>(solvingCycles);solvingCycles.addAll(cycle.keys());
            try{
                // Reserve the whole startup prefix separately. A bootstrap for a
                // second key must not be able to spend the first key's seed.
                if(root)trial.available.put(key,ExactCount.of(source.available(key)));
                var reserved=new LinkedHashMap<AEKey,ExactCount>();
                for(var seed:cycle.seed().entrySet())if(cycle.keys().contains(seed.getKey())&&seed.getValue().signum()>0){
                    var n=ExactCount.of(seed.getValue());
                    acquireSeed(trial,seed.getKey(),n,guards,word,depth);
                    reserved.put(seed.getKey(),n);
                }
                var need=amount;
                if(!root){
                    var extra=amount.subtract(reserved.getOrDefault(key,ExactCount.ZERO)).max(ExactCount.ZERO);
                    need=takeStored(trial,key,extra);
                    add(reserved,key,extra.subtract(need));
                }else{
                    // Remaining final-output stock is never ordinary supply.
                    trial.available.put(key,ExactCount.ZERO);
                }
                var rounds=need.signum()>0?divideCeiling(need,cycle.net().get(key)):ExactCount.ONE;
                fundLoop(trial,cycle,rounds,reserved,guards,depth);
                add(trial.produced,key,amount.multiply(-1));
                if(trial.produced.values().stream().anyMatch(n->n.signum()<0))throw new IllegalArgumentException("Cycle seed balance invalid");
                boolean feasible=equalCounts(trial.missing,state.missing);
                // This candidate already has a paid, executable integer witness. Other
                // rotations are optional cost alternatives, not required for correctness.
                // Exploring all of them recursively multiplies shared-cycle searches.
                if(feasible)return trial;
                if(best==null||betterCycle(trial,best,state))best=trial;
            }catch(BudgetExceeded e){throw e;}catch(IllegalArgumentException|ArithmeticException invalid){/* other rings/routes remain transactional */}
            finally{solvingCycles.clear();solvingCycles.addAll(oldSolving);}
        }
        if(best!=null&&amplifiers.size()>1)try{
            var mixed=combineStockedAmplifiers(state,key,amount,root,path,depth,held,amplifiers);
            if(mixed!=null&&betterCycle(mixed,best,state))return mixed;
        }catch(BudgetExceeded limit){throw limit;}
        catch(IllegalArgumentException | ArithmeticException invalid){ /* independent previews remain usable */ }
        return best;
    }
    /** Different fuels can fund different stretches of the same growth chain.
     * Draw finite supplies in priority order, reusing the previous output.
     * Any remaining shortage is evaluated against the unspent fuel only. */
    private State combineStockedAmplifiers(State state,AEKey key,ExactCount amount,boolean root,Set<AEKey> path,
                                           int depth,ExactCount held,List<Cycle> amplifiers){
        var trial=new State(state);
        trial.multiplePaths=true;trial.cyclic=true;
        if(root)trial.available.put(key,ExactCount.of(source.available(key)));
        var guards=new HashSet<>(path);guards.add(key);
        var need=root?amount:amount.subtract(held);
        for(var cycle:amplifiers){
            visit(depth);
            var growth=cycle.net().get(key);
            var rounds=divideCeiling(need,growth);
            for(var entry:cycle.seed().entrySet()){
                var k=entry.getKey();
                var stored=trial.available.computeIfAbsent(k,x->ExactCount.of(source.available(x)));
                var room=stored.add(trial.produced.getOrDefault(k,ExactCount.ZERO)).subtract(ExactCount.of(entry.getValue()));
                if(room.signum()<0){rounds=ExactCount.ZERO;break;}
                var net=cycle.net().get(k);
                if(net.signum()<0)rounds=rounds.min(divideFloor(room,net.negate()).add(1));
            }
            if(rounds.isZero())continue;
            var seed=ExactCount.of(cycle.seed().get(key));
            if(!takeStored(trial,key,seed).isZero())return null;
            var reserved=new LinkedHashMap<AEKey,ExactCount>();reserved.put(key,seed);
            fundLoop(trial,cycle,rounds,reserved,guards,depth);
            need=need.subtract(rounds.multiply(growth));
            if(need.signum()<=0){
                if(root)trial.available.put(key,ExactCount.ZERO);
                if(!takeStored(trial,key,amount).isZero()||!equalCounts(trial.missing,state.missing))return null;
                return trial;
            }
        }
        if(trial.operations.compareTo(state.operations)==0)return null;
        State best=null;
        if(!solvingCycles.add(key))return null;
        try{
            for(var cycle:amplifiers){
                var candidate=new State(trial);
                var seed=ExactCount.of(cycle.seed().get(key));
                if(!takeStored(candidate,key,seed).isZero())continue;
                var reserved=new LinkedHashMap<AEKey,ExactCount>();reserved.put(key,seed);
                fundLoop(candidate,cycle,divideCeiling(need,cycle.net().get(key)),reserved,guards,depth);
                if(root)candidate.available.put(key,ExactCount.ZERO);
                if(!takeStored(candidate,key,amount).isZero())continue;
                if(equalCounts(candidate.missing,state.missing))return candidate;
                if(best==null||betterCycle(candidate,best,state))best=candidate;
            }
        }finally{solvingCycles.remove(key);}
        return best;
    }
    private void acquireSeed(State state,AEKey key,ExactCount amount,Set<AEKey> guards,
                             List<IPatternDetails> word,int depth){
        var deficit=takeStored(state,key,amount);
        if(deficit.isZero())return;
        // Only a different, funded producer can supply the startup deficit.
        // Never substitute its missing ingredients for a missing physical seed.
        if(source.canEmit(key)||recipes(key).stream().anyMatch(p->!word.contains(p)
                &&!bootstrapBlocked.contains(p)&&!consumesTarget(p,key))){
            var path=new HashSet<>(guards);path.remove(key);
            var blocked=new HashSet<>(bootstrapBlocked);bootstrapBlocked.addAll(word);
            var bootstrap=new State(state);
            try{
                request(bootstrap,key,deficit,false,path,depth+1);
                if(equalCounts(bootstrap.missing,state.missing)){
                    add(bootstrap.byteAmounts,Math.max(1,key.getAmountPerByte()),deficit.multiply(-8));
                    state.apply(bootstrap);seedBootstraps++;return;
                }
            }finally{bootstrapBlocked.clear();bootstrapBlocked.addAll(blocked);}
        }
        recordMissing(state,key,deficit);
    }

    /**
     * For a fixed firing order the worst prefix deficit across N rounds is
     * seed + (N-1)*max(0,-net). Buy that amount once, then apply the exact
     * balance. No first-round side effects or upstream batch rounding repeat.
     */
    private void fundLoop(State state,Cycle cycle,ExactCount rounds,Map<AEKey,ExactCount> reserved,
                          Set<AEKey> guards,int depth){
        visit(depth);
        // Finish consumables before reserving reusable tools. A tool may also
        // be needed and returned by a supplier of one of the consumables.
        for(boolean consumable:new boolean[]{true,false})for(var entry:cycle.seed().entrySet()){
            var k=entry.getKey();
            if(cycle.keys().contains(k))continue;
            var change=cycle.net().get(k);
            if((change.signum()<0)!=consumable)continue;
            var required=ExactCount.of(entry.getValue());
            if(consumable)required=required.add(rounds.subtract(1).multiply(change.negate()));
            if(required.isZero())continue;
            // request() already draws produced surplus. Subtracting that surplus
            // first would count the same partial batch twice.
            request(state,k,required,false,guards,depth+1);
            add(state.byteAmounts,Math.max(1,k.getAmountPerByte()),required.multiply(-8));
            reserved.put(k,required);
        }
        for(var e:cycle.net().entrySet()){
            var remainder=reserved.getOrDefault(e.getKey(),ExactCount.ZERO).add(rounds.multiply(e.getValue()));
            if(remainder.signum()<0)throw new IllegalArgumentException("Unfunded cycle prefix");
            add(state.produced,e.getKey(),remainder);
        }
        var body=new java.util.ArrayList<ExactSchedule.Part>();
        for(var step:cycle.word()){
            var p=step.pattern();
            var times=rounds.multiply(step.copies());
            for(int i=0;i<p.getInputs().length;i++){
                address.add(p);address.add(i);
                try{rememberNode();}finally{address.removeLast();address.removeLast();}
                var input=p.getInputs()[i];var s=source.templates(input)[0];
                var units=times.multiply(input.getMultiplier());
                add(state.byteAmounts,Math.max(1,s.what().getAmountPerByte()),units.multiply(s.amount()).multiply(8));
                var returned=source.remaining(input,s.what());
                if(returned!=null)add(state.byteAmounts,Math.max(1,returned.getAmountPerByte()),units.multiply(8));
            }
            add(state.tasks,p,times);state.operations=state.operations.add(times);
            body.add(ExactSchedule.step(p,ExactCount.of(step.copies())));
        }
        if(rounds.compareTo(ExactCount.ONE)==0)state.schedule.addAll(body);
        else state.schedule.add(ExactSchedule.repeat(body,rounds));
        fundedLoops++;
    }
    private List<List<IPatternDetails>> compileCycleCandidates(AEKey key,boolean reusable){
        var words=new java.util.ArrayList<List<IPatternDetails>>();
        var longRing=deterministicRing(key);
        if(!longRing.isEmpty())words.add(longRing);
        // A reusable catalyst/byproduct is a one-recipe ring even when the primary
        // product is not itself part of a dependency SCC.
        if(reusable)for(var p:recipes(key))if(java.util.Arrays.stream(p.getInputs()).allMatch(in->source.templates(in).length==1)
                &&java.util.Arrays.stream(p.getInputs()).anyMatch(in->source.remaining(in,source.templates(in)[0].what())!=null
                ||p.getOutputs().stream().anyMatch(out->out.what().equals(source.templates(in)[0].what())))){
            if(!words.contains(List.of(p)))words.add(List.of(p));
        }
        if(cycleComponents.containsKey(key)){
            var rings=ringCache.get(key);
            if(rings==null){var discovered=new java.util.ArrayList<List<IPatternDetails>>();ringVisits=0;cycleWords(key,key,new HashSet<>(),List.of(),discovered,0);rings=List.copyOf(discovered);ringCache.put(key,rings);}
            for(var ring:rings)if(!words.contains(ring))words.add(ring);
        }
        if(words.isEmpty())return List.of();
        // Close shared-resource dependencies generically. Keep producer alternatives
        // as independent candidate groups rather than selecting the first producer.
        var expanded=new java.util.ArrayList<List<IPatternDetails>>(words);
        for(int candidate=0;candidate<expanded.size()&&candidate<64;candidate++){
            var combined=expanded.get(candidate);
            if(combined.size()<16){
                var internal=new HashSet<AEKey>();combined.forEach(p->internal.add(p.getPrimaryOutput().what()));
                for(int i=0;i<combined.size()&&expanded.size()<64;i++)for(var in:combined.get(i).getInputs()){
                    var candidates=source.templates(in);if(candidates.length!=1||internal.contains(candidates[0].what()))continue;
                    for(var producer:recipes(candidates[0].what())){
                        if(combined.contains(producer)||java.util.Arrays.stream(producer.getInputs()).anyMatch(x->source.templates(x).length!=1))continue;
                        if(java.util.Arrays.stream(producer.getInputs()).anyMatch(x->internal.contains(source.templates(x)[0].what()))){
                            var joined=new java.util.ArrayList<>(combined);joined.add(i,producer);
                            if(!expanded.contains(joined)&&expanded.size()<64)expanded.add(List.copyOf(joined));
                        }
                    }
                }
            }
        }
        words=expanded;
        var rotated=new java.util.ArrayList<List<IPatternDetails>>();
        for(var word:words)for(int start=0;start<word.size();start++){
            var ring=new java.util.ArrayList<IPatternDetails>(word.subList(start,word.size()));ring.addAll(word.subList(0,start));
            if(!rotated.contains(ring))rotated.add(List.copyOf(ring));
        }
        return List.copyOf(rotated);
    }
    private List<IPatternDetails> deterministicRing(AEKey root){
        if(cycleComponents==null||!cycleComponents.containsKey(root))return List.of();
        var seen=new HashSet<AEKey>();var word=new java.util.ArrayList<IPatternDetails>();var key=root;
        while(seen.add(key)&&word.size()<MAX_DEPTH){
            visit(0);var candidates=recipes(key);
            if(candidates.size()!=1)return List.of();var recipe=candidates.getFirst();
            AEKey next=null;
            for(var input:recipe.getInputs()){
                var possible=source.templates(input);if(possible.length!=1)return List.of();var dep=possible[0].what();
                if(java.util.Objects.equals(cycleComponents.get(root),cycleComponents.get(dep))){if(next!=null&&!next.equals(dep))return List.of();next=dep;}
            }
            if(next==null)return List.of();word.add(recipe);
            if(next.equals(root)){java.util.Collections.reverse(word);return List.copyOf(word);}
            key=next;
        }
        return List.of();
    }
    private static boolean betterCycle(State candidate,State best,State before){
        if(!equalCounts(candidate.missing,best.missing))return fewerMissing(candidate,best);
        int work=candidate.operations.compareTo(best.operations);if(work!=0)return work<0;
        // Resource kinds have incomparable physical units: prefer fewer distinct
        // withdrawals, rather than summing fluid millibuckets with item counts.
        return delta(before.used,candidate.used).size()<delta(before.used,best.used).size();
    }
    private static ExactCount divideCeiling(ExactCount n,BigInteger divisor){
        if(divisor.bitLength()<63)return n.divideCeiling(divisor.longValueExact());
        var v=n.toBigInteger(ExactCount.MAX_COMPONENT_DIGITS);return ExactCount.of(v.add(divisor).subtract(BigInteger.ONE).divide(divisor));
    }
    private static <K> boolean equalCounts(Map<K,ExactCount> a,Map<K,ExactCount> b) {
        return a.size() == b.size() && a.entrySet().stream().allMatch(e -> b.containsKey(e.getKey())
                && e.getValue().compareTo(b.get(e.getKey())) == 0);
    }
    private void runPattern(State state, IPatternDetails pattern, ExactCount times, Set<AEKey> path, int depth) {
        boolean sequential = sequentialPatterns.computeIfAbsent(pattern,p->{
            for(var in:p.getInputs())for(var template:source.templates(in))
                if(source.remaining(in,template.what())!=null||p.getOutputs().stream().anyMatch(out->out.what().equals(template.what())))return true;
            return false;
        });
        if (!sequential) { runBatch(state,pattern,times,path,depth);return; }
        if(runFixedLoop(state,pattern,times,path,depth))return;
        if(java.util.Arrays.stream(pattern.getInputs()).allMatch(input ->
                java.util.Arrays.stream(source.templates(input)).anyMatch(template -> source.infinite(template.what())))) { runBatch(state, pattern, times, path, depth); return; }
        if(timePlanning && !state.cyclic && runStableReusable(state,pattern,times,path,depth))return;
        // Duplicate ingredient matches are one exact choice. Genuine alternative
        // seed transitions still require a state-dependent cycle allocation.
        for(var input:pattern.getInputs())if(source.templates(input).length!=1)
            throw new IllegalArgumentException("Reusable recipes with substitute inputs need an exact cycle solver");
        // Simulate the seed and transient exactly. Only a proven monotone, repeatable
        // inventory transition may be accelerated; no small-plan proportional estimate.
        var left = times;
        var history=new java.util.ArrayList<State>();
        var firings=new java.util.ArrayList<ExactCount>();
        history.add(new State(state));
        firings.add(ExactCount.ZERO);
        for (int step = 0; left.signum() > 0; step++) {
            if (step >= MAX_REUSABLE_TRANSITIONS) throw new IllegalArgumentException("Reusable recipe did not reach a stable material cycle after " + MAX_REUSABLE_TRANSITIONS + " transitions: " + pattern.getPrimaryOutput().what());
            reusableTransitions++;
            visit(depth);
            var before = new State(state);
            runBatch(state, pattern, ExactCount.ONE, path, depth);
            left = left.subtract(1);
            if (left.isZero()) break;
            var after = new State(state);
            history.add(after);
            firings.add(times.subtract(left));
            // Only the last two candidate periods are needed, even for a long transient.
            if(history.size()>2*MAX_REUSABLE_PERIOD+1){history.removeFirst();firings.removeFirst();}
            boolean repeated=false;
            int end=history.size()-1;
            // Upstream batch rounding produces periodic transitions (for example,
            // four 256-unit withdrawals from a 1024-unit batch), not constant steps.
            for(int period=2;period<=end/2&&period<=MAX_REUSABLE_PERIOD;period++){
                boolean same=true;
                for(int i=period-1;i>=0&&same;i--)same=sameDelta(history.get(end-2*period+i),history.get(end-2*period+i+1),history.get(end-period+i),history.get(end-period+i+1));
                if(!same)continue;
                var start=history.get(end-period);var count=firings.get(end).subtract(firings.get(end-period));
                if(count.compareTo(firings.get(end-period).subtract(firings.get(end-2*period)))!=0)continue;
                var rounds=divideFloor(left,count.toBigInteger(ExactCount.MAX_COMPONENT_DIGITS));
                rounds=periodLimit(history,end-period,end,rounds);
                if(rounds.signum()<=0)continue;
                scaleDelta(state,start,after,rounds);left=left.subtract(rounds.multiply(count.toBigInteger(ExactCount.MAX_COMPONENT_DIGITS)));
                history.clear();history.add(new State(state));firings.clear();firings.add(times.subtract(left));repeated=true;break;
            }
            if(repeated)continue;
            var probe = new State(state);
            runBatch(probe, pattern, ExactCount.ONE, path, depth);
            if (!sameDelta(before, after, after, probe)) continue;
            var repeat = repeatLimit(before, after, left);
            if (repeat.signum() <= 0) continue;
            scaleDelta(state, before, after, repeat);
            left = left.subtract(repeat);
            history.set(history.size()-1,new State(state));firings.set(firings.size()-1,times.subtract(left));
        }
    }
    // For fixed branch counts the caller has already chosen the number of
    // firings. Aggregate their upstream work even if intermediate batch sizes
    // have no short common period. Substitutions still need dynamic allocation.
    private boolean runFixedLoop(State state,IPatternDetails pattern,ExactCount times,Set<AEKey> path,int depth){
        for(var input:pattern.getInputs()){
            var choices=source.templates(input);
            if(choices.length!=1||!choices[0].what().equals(source.fuzzyInput(input))
                    ||!source.isValid(input,choices[0].what()))return false;
        }
        var step=materialStep(pattern);
        var key=pattern.getPrimaryOutput().what();
        var net=recipeDelta(pattern);
        boolean growth=step.inputs().containsKey(key)&&net.get(key).signum()>0;
        var cycle=new Cycle(List.of(new CycleStep(pattern,1)),step.inputs(),net,growth?Set.of(key):Set.of());
        var reserved=new LinkedHashMap<AEKey,ExactCount>();
        boolean added=growth&&solvingCycles.add(key);
        try{
            if(growth){
                var seed=ExactCount.of(step.inputs().get(key));
                acquireSeed(state,key,seed,path,List.of(pattern),depth);
                reserved.put(key,seed);
                state.cyclic=true;
            }
            fundLoop(state,cycle,times,reserved,path,depth);
            return true;
        }finally{if(added)solvingCycles.remove(key);}
    }
    private static ExactCount periodLimit(List<State> history,int start,int end,ExactCount requested){
        var limit=requested;var first=history.get(start);var last=history.get(end);
        for(boolean produced:new boolean[]{false,true}){
            var a=produced?first.produced:first.available;var b=produced?last.produced:last.available;
            for(var change:delta(a,b).entrySet())if(change.getValue().signum()<0){
                // Preserve every prefix, including a temporary withdrawal repaid
                // later in the period, before applying another integer repeat.
                var minimum=a.getOrDefault(change.getKey(),ExactCount.ZERO);
                for(int i=start+1;i<=end;i++)minimum=minimum.min((produced?history.get(i).produced:history.get(i).available).getOrDefault(change.getKey(),ExactCount.ZERO));
                var consumption=change.getValue().multiply(-1).toBigInteger(ExactCount.MAX_COMPONENT_DIGITS);
                limit=limit.min(divideFloor(minimum,consumption));
            }
        }
        return limit;
    }
    private boolean runStableReusable(State state,IPatternDetails pattern,ExactCount times,Set<AEKey> path,int depth) {
        for(var input:pattern.getInputs()) {
            var candidates=source.templates(input);if(candidates.length!=1)return false;
            var key=candidates[0].what();var returned=source.remaining(input,key);
            if(pattern.getOutputs().stream().anyMatch(out->out.what().equals(key)))return false;
            if(returned!=null && (!returned.equals(key)||candidates[0].amount()!=1||input.getMultiplier()!=1
                    ||!recipes(key).isEmpty()))return false;
        }
        // A lower recipe may need the same tool: acquire it after its consumable
        // dependency has completed, then return it immediately for later levels.
        // Reject orderings where this would change the seed bootstrap semantics.
        boolean seenReusable=false;
        for(var input:pattern.getInputs()) {
            if(source.remaining(input,source.templates(input)[0].what())!=null)seenReusable=true;
            else if(seenReusable)return false;
        }
        var returned=new LinkedHashMap<AEKey,ExactCount>();
        for(int i=0;i<pattern.getInputs().length;i++) {
            var input=pattern.getInputs()[i];var key=input.getPossibleInputs()[0].what();
            boolean reusable=source.remaining(input,key)!=null;
            address.add(pattern);address.add(i);
            try {requestInput(state,input,reusable?ExactCount.ONE:times,returned,path,depth+1);}
            finally {address.removeLast();address.removeLast();}
            if(reusable) add(state.byteAmounts,Math.max(1,key.getAmountPerByte()),times.subtract(1).multiply(16));
        }
        returned.forEach((key,n)->add(state.produced,key,n));
        for(var out:pattern.getOutputs())add(state.produced,out.what(),times.multiply(out.amount()));
        add(state.tasks,pattern,times);state.operations=state.operations.add(times);state.schedule.add(ExactSchedule.step(pattern,times));return true;
    }
    private void runBatch(State state, IPatternDetails pattern, ExactCount times, Set<AEKey> path, int depth) {
        var returns = new LinkedHashMap<AEKey, ExactCount>();
        for (int i = 0; i < pattern.getInputs().length; i++) {
            var input = pattern.getInputs()[i];
            if (input.getMultiplier() <= 0 || input.getPossibleInputs().length == 0)
                throw new IllegalArgumentException("Invalid pattern input");
            address.add(pattern); address.add(i);
            try { requestInput(state, input, times, returns, path, depth + 1); }
            finally { address.removeLast(); address.removeLast(); }
        }
        returns.forEach((key,n) -> add(state.produced,key,n));
        for (var output : pattern.getOutputs()) {
            if (output.amount() <= 0) throw new IllegalArgumentException("Invalid pattern output");
            add(state.produced, output.what(), times.multiply(output.amount()));
        }
        add(state.tasks,pattern,times);
        state.operations = state.operations.add(times);
        state.schedule.add(ExactSchedule.step(pattern,times));
    }
    private static boolean sameDelta(State a, State b, State c, State d) {
        return equalDelta(a.available,b.available,c.available,d.available)
                && equalDelta(a.produced,b.produced,c.produced,d.produced)
                && equalDelta(a.used,b.used,c.used,d.used)
                && equalDelta(a.infiniteCompletion,b.infiniteCompletion,c.infiniteCompletion,d.infiniteCompletion)
                && equalDelta(a.missing,b.missing,c.missing,d.missing)
                && equalDelta(a.emitted,b.emitted,c.emitted,d.emitted)
                && equalDelta(a.tasks,b.tasks,c.tasks,d.tasks)
                && equalDelta(a.byteAmounts,b.byteAmounts,c.byteAmounts,d.byteAmounts)
                && b.operations.subtract(a.operations).compareTo(d.operations.subtract(c.operations)) == 0;
    }
    private static <K> Map<K,ExactCount> delta(Map<K,ExactCount> a,Map<K,ExactCount> b) {
        var result = new LinkedHashMap<K,ExactCount>();
        a.forEach((key,n) -> add(result,key,n.multiply(-1)));
        b.forEach((key,n) -> add(result,key,n));
        return result;
    }
    private static <K> boolean equalDelta(Map<K,ExactCount> a,Map<K,ExactCount> b,Map<K,ExactCount> c,Map<K,ExactCount> d) {
        // Compare the union directly: period probes must not allocate four temporary ledgers.
        for(var key:b.keySet())if(!equalDeltaAt(a,b,c,d,key))return false;
        for(var key:a.keySet())if(!b.containsKey(key)&&!equalDeltaAt(a,b,c,d,key))return false;
        for(var key:d.keySet())if(!a.containsKey(key)&&!b.containsKey(key)&&!equalDeltaAt(a,b,c,d,key))return false;
        for(var key:c.keySet())if(!a.containsKey(key)&&!b.containsKey(key)&&!d.containsKey(key)&&!equalDeltaAt(a,b,c,d,key))return false;
        return true;
    }
    private static <K> boolean equalDeltaAt(Map<K,ExactCount> a,Map<K,ExactCount> b,Map<K,ExactCount> c,Map<K,ExactCount> d,K key){
        return b.getOrDefault(key,ExactCount.ZERO).subtract(a.getOrDefault(key,ExactCount.ZERO)).compareTo(
                d.getOrDefault(key,ExactCount.ZERO).subtract(c.getOrDefault(key,ExactCount.ZERO)))==0;
    }
    private static ExactCount repeatLimit(State before,State after,ExactCount requested) {
        var limit = requested;
        // Never advance past a depleted seed or stored substitute. A transition at
        // that boundary must be simulated again to discover the next recipe path.
        for (var change : delta(before.available,after.available).entrySet()) if (change.getValue().signum() < 0) {
            long consumed = change.getValue().multiply(-1).asLong().orElseThrow();
            limit = limit.min(after.available.get(change.getKey()).divideFloor(consumed));
        }
        // A crafted batch is finite stock too. Repeating the proven transition is
        // safe until its remaining surplus reaches zero, where we simulate again.
        for (var change : delta(before.produced,after.produced).entrySet()) if (change.getValue().signum() < 0) {
            var consumed=change.getValue().multiply(-1).toBigInteger(ExactCount.MAX_COMPONENT_DIGITS);
            limit=limit.min(divideFloor(after.produced.getOrDefault(change.getKey(),ExactCount.ZERO),consumed));
        }
        return limit;
    }
    private static ExactCount divideFloor(ExactCount n,BigInteger divisor){
        if(divisor.bitLength()<63)return n.divideFloor(divisor.longValueExact());
        return ExactCount.of(n.toBigInteger(ExactCount.MAX_COMPONENT_DIGITS).divide(divisor));
    }
    private static void scaleDelta(State state,State before,State after,ExactCount times) {
        var body=List.copyOf(after.schedule.subList(before.schedule.size(),after.schedule.size()));
        if(!body.isEmpty())state.schedule.add(ExactSchedule.repeat(body,times));
        applyDelta(state.available,before.available,after.available,times,true);
        applyDelta(state.produced,before.produced,after.produced,times,false);
        applyDelta(state.used,before.used,after.used,times,false);
        applyDelta(state.infiniteCompletion,before.infiniteCompletion,after.infiniteCompletion,times,false);
        applyDelta(state.missing,before.missing,after.missing,times,false);
        applyDelta(state.emitted,before.emitted,after.emitted,times,false);
        applyDelta(state.tasks,before.tasks,after.tasks,times,false);
        applyDelta(state.byteAmounts,before.byteAmounts,after.byteAmounts,times,false);
        state.operations = state.operations.add(times.multiply(after.operations.subtract(before.operations).toBigInteger(20000)));
    }
    private static <K> void applyDelta(Map<K,ExactCount> target,Map<K,ExactCount> before,Map<K,ExactCount> after,
            ExactCount times,boolean retainZero) {
        delta(before,after).forEach((key,n) -> {
            var value = target.getOrDefault(key,ExactCount.ZERO).add(times.multiply(n.toBigInteger(20000)));
            if (value.isZero() && !retainZero) target.remove(key); else target.put(key,value);
        });
    }
    private void requestInput(State state, IPatternDetails.IInput input, ExactCount times,
            Map<AEKey, ExactCount> returned, Set<AEKey> path, int depth) {
        var remaining = times.multiply(input.getMultiplier());
        var possible = source.templates(input);
        // AE accounts the primary input's full requested stack before checking stored substitutes.
        rememberNode();
        add(state.byteAmounts, Math.max(1, possible[0].what().getAmountPerByte()), remaining.multiply(possible[0].amount()).multiply(8));
        if(!stockOnly&&possible.length==1&&cycleComponents!=null&&cycleComponents.containsKey(possible[0].what())
                &&!solvingCycles.contains(possible[0].what())){
            var template=possible[0];var n=remaining.multiply(template.amount());
            request(state,template.what(),n,false,path,depth);
            add(state.byteAmounts,Math.max(1,template.what().getAmountPerByte()),n.multiply(-8));
            var r=source.remaining(input,template.what());if(r!=null){add(returned,r,remaining);add(state.byteAmounts,Math.max(1,r.getAmountPerByte()),remaining.multiply(8));}
            return;
        }
        // Stored substitutes can have different units (e.g. a fluid and its filled bucket).
        for (var template : possible) {
            if (template.amount() <= 0) throw new IllegalArgumentException("Invalid input amount");
            if (!source.isValid(input, template.what())) continue;
            var available = state.produced.getOrDefault(template.what(), ExactCount.ZERO).add(
                    state.available.computeIfAbsent(template.what(), k -> ExactCount.of(source.available(k))));
            var units = source.infinite(template.what()) && !template.what().equals(address.getFirst()) ? remaining
                    : available.divideFloor(template.amount()).min(remaining);
            if (units.signum() <= 0) continue;
            var missing = takeStored(state, template.what(), units.multiply(template.amount()));
            if (!missing.isZero()) throw new IllegalStateException("Stored input reservation changed");
            var remainderKey = source.remaining(input,template.what());
            if (remainderKey != null) {
                add(returned, remainderKey, units);
                add(state.byteAmounts, Math.max(1,remainderKey.getAmountPerByte()),units.multiply(8));
            }
            remaining = remaining.subtract(units);
            if (remaining.isZero()) return;
        }
        var primary = new GenericStack(source.fuzzyInput(input),possible[0].amount());
        // The input node was counted above; request handles only the remaining crafting dependency.
        var primaryAmount = remaining.multiply(primary.amount());
        request(state, primary.what(), primaryAmount, false, path, depth);
        add(state.byteAmounts, Math.max(1, primary.what().getAmountPerByte()), primaryAmount.multiply(-8));
        var remainderKey = source.remaining(input,primary.what());
        if (remainderKey != null) {
            add(returned, remainderKey, remaining);
            add(state.byteAmounts, Math.max(1,remainderKey.getAmountPerByte()),remaining.multiply(8));
        }
    }
    private static boolean fewerMissing(State candidate, State best) {
        if (candidate.missing.size() != best.missing.size()) return candidate.missing.size() < best.missing.size();
        var a = ExactCount.ZERO; var b = ExactCount.ZERO;
        for (var n : candidate.missing.values()) a = a.add(n);
        for (var n : best.missing.values()) b = b.add(n);
        return a.compareTo(b) < 0;
    }
    private ExactCount totalBytes(State state) {
        var whole = state.operations.add(compactTreeNodes==null?ExactCount.of(treeNodes.size()*8L):compactTreeNodes.multiply(8));
        BigInteger numerator = BigInteger.ZERO, denominator = BigInteger.ONE;
        for (var entry : state.byteAmounts.entrySet()) {
            long divisor = entry.getKey();
            whole = whole.add(entry.getValue().divideFloor(divisor));
            var nextDenominator = BigInteger.valueOf(divisor);
            numerator = numerator.multiply(nextDenominator).add(BigInteger.valueOf(entry.getValue().remainder(divisor)).multiply(denominator));
            denominator = denominator.multiply(nextDenominator);
            var gcd = numerator.gcd(denominator);
            numerator = numerator.divide(gcd); denominator = denominator.divide(gcd);
        }
        return whole.add(numerator.add(denominator).subtract(BigInteger.ONE).divide(denominator).longValueExact());
    }
    private static <K> void add(Map<K, ExactCount> map, K key, ExactCount delta) {
        var value = map.getOrDefault(key, ExactCount.ZERO).add(delta);
        if (value.isZero()) map.remove(key); else map.put(key, value);
    }
}
