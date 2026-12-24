package org.ae2ts.ae2ts;

import java.util.*;
import java.util.concurrent.*;
import java.nio.file.*;
import com.google.gson.*;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

/** Virtual 1.12 material identities; never registers old items or changes recipes/worlds. */
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TdsSnapshotGameTests {
    private record Identity(String id,int meta,String nbt){}
    private record Pattern(AEItemKey definition,IInput[] inputs,List<GenericStack> outputs) implements IPatternDetails {
        public AEItemKey getDefinition(){return definition;}
        public IInput[] getInputs(){return inputs;}
        public List<GenericStack> getOutputs(){return outputs;}
    }
    private record Input(GenericStack[] possible) implements IPatternDetails.IInput {
        public GenericStack[] getPossibleInputs(){return possible;}
        public long getMultiplier(){return 1;}
        public boolean isValid(AEKey key,net.minecraft.world.level.Level level){return Arrays.stream(possible).anyMatch(s->s.what().equals(key));}
        public AEKey getRemainingKey(AEKey key){return null;}
    }
    private static final class Fixture implements ExactCraftingPlanner.Source {
        Trace trace;
        final LinkedHashMap<Identity,AEItemKey> keys=new LinkedHashMap<>();
        final Map<AEKey,Long> stock=new LinkedHashMap<>();
        final Map<AEKey,List<IPatternDetails>> recipes=new LinkedHashMap<>();
        final List<IPatternDetails> patterns=new ArrayList<>();
        final AEKey root;final long count;
        Fixture(JsonObject data){
            for(var row:data.getAsJsonArray("stock")){var o=row.getAsJsonObject();stock.merge(key(o),o.get("count").getAsLong(),Math::addExact);}
            int index=0;
            for(var row:data.getAsJsonArray("patterns")){
                var o=row.getAsJsonObject();var inputs=new ArrayList<IPatternDetails.IInput>();
                if(o.has("substitutes")&&o.has("rawSlots")){
                    int slot=0;var substitutions=o.getAsJsonObject("substitutes");
                    for(var cell:o.getAsJsonArray("rawSlots")){
                        if(!cell.isJsonNull()){
                            var candidates=new LinkedHashMap<AEKey,GenericStack>();var primary=stack(cell.getAsJsonObject());candidates.put(primary.what(),primary);
                            var a=substitutions.getAsJsonArray(Integer.toString(slot));if(a!=null)for(var v:a){var s=stack(v.getAsJsonObject());candidates.putIfAbsent(s.what(),s);}
                            inputs.add(new Input(candidates.values().toArray(GenericStack[]::new)));
                        }slot++;
                    }
                }else for(var v:o.getAsJsonArray("inputs"))inputs.add(new Input(new GenericStack[]{stack(v.getAsJsonObject())}));
                var outputs=new ArrayList<GenericStack>();for(var v:o.getAsJsonArray("outputs"))outputs.add(stack(v.getAsJsonObject()));
                // The export only supplies total returned stacks, not their owning input slots.
                // Represent them explicitly as end-of-operation byproducts, never guess a remainder mapping.
                if(o.has("returns"))for(var v:o.getAsJsonArray("returns"))outputs.add(stack(v.getAsJsonObject()));
                var definition=new ItemStack(Items.PAPER);definition.set(DataComponents.DAMAGE,index++);
                var p=new Pattern(AEItemKey.of(definition),inputs.toArray(IPatternDetails.IInput[]::new),List.copyOf(outputs));
                patterns.add(p);recipes.computeIfAbsent(p.getPrimaryOutput().what(),k->new ArrayList<>()).add(p);
            }
            root=key(data.getAsJsonObject("root"));count=data.getAsJsonObject("root").get("count").getAsLong();
        }
        AEItemKey key(JsonObject o){var identity=new Identity(o.get("id").getAsString(),o.has("meta")?o.get("meta").getAsInt():0,o.has("nbt")?o.get("nbt").getAsString():"");return keys.computeIfAbsent(identity,k->{var s=new ItemStack(Items.STONE);s.set(DataComponents.DAMAGE,keys.size()+1);return AEItemKey.of(s);});}
        GenericStack stack(JsonObject o){return new GenericStack(key(o),o.get("count").getAsLong());}
        public long available(AEKey key){if(trace!=null)trace.observe("stock",key);return stock.getOrDefault(key,0L);}
        public List<IPatternDetails> patterns(AEKey key){if(trace!=null)trace.observe("patterns",key);return recipes.getOrDefault(key,List.of());}
        public Collection<IPatternDetails> allPatterns(){return patterns;}
        public boolean canEmit(AEKey key){return Boolean.getBoolean("ae2ts.tdsExternalLeaves")&&patterns.stream().noneMatch(p->p.getOutputs().stream().anyMatch(s->s.what().equals(key)));}
        public boolean isValid(IPatternDetails.IInput input,AEKey key){return input.isValid(key,null);}
        public boolean infinite(AEKey key){return false;} // A long-max export does not prove creative/infinite storage.
        public net.minecraft.world.level.Level level(){throw new AssertionError("Virtual patterns must not query world");}
        String label(AEKey key){return keys.entrySet().stream().filter(e->e.getValue().equals(key)).findFirst().map(e->e.getKey().toString()).orElse(key.toString());}
    }
    /** Test-only observation: no changes to production planner, budget or material semantics. */
    private static final class Trace implements AutoCloseable {
        final Fixture fixture;final ExactCraftingPlanner planner;
        final Map<AEKey,Long> patternQueries=new HashMap<>(),stockQueries=new HashMap<>();
        final ConcurrentHashMap<String,Long> stackSamples=new ConcurrentHashMap<>();
        final List<JsonObject> checkpoints=new ArrayList<>();
        final long started=System.nanoTime();long nextCheckpoint=started;long queries;
        final ScheduledExecutorService sampler;final Thread worker;
        final java.lang.reflect.Field address,visits,tree,acyclic,solving;
        Trace(Fixture fixture,ExactCraftingPlanner planner){
            this.fixture=fixture;this.planner=planner;worker=Thread.currentThread();
            try{address=field("address");visits=field("visits");tree=field("treeNodes");acyclic=field("acyclicTrial");solving=field("solvingCycles");}catch(Exception e){throw new RuntimeException(e);}
            sampler=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"TDS diagnostic sampler");t.setDaemon(true);return t;});
            sampler.scheduleAtFixedRate(()->{
                var stack=worker.getStackTrace();
                for(var frame:stack)if(frame.getClassName().startsWith("org.ae2ts.ae2ts.crafting.amount."))
                    stackSamples.merge(frame.getClassName()+"."+frame.getMethodName()+":"+frame.getLineNumber(),1L,Long::sum);
            },10,10,TimeUnit.MILLISECONDS);
        }
        java.lang.reflect.Field field(String name)throws Exception{var f=ExactCraftingPlanner.class.getDeclaredField(name);f.setAccessible(true);return f;}
        void observe(String query,AEKey key){
            (query.equals("patterns")?patternQueries:stockQueries).merge(key,1L,Long::sum);queries++;
            var now=System.nanoTime();if(now<nextCheckpoint)return;nextCheckpoint=now+500_000_000L;
            try{
                var row=new JsonObject();row.addProperty("elapsedMs",(now-started)/1000000);row.addProperty("query",query);row.addProperty("key",fixture.label(key));
                row.addProperty("visits",visits.getInt(planner));row.addProperty("treeNodes",((Set<?>)tree.get(planner)).size());row.addProperty("acyclicTrial",acyclic.getBoolean(planner));
                var path=new JsonArray();for(var element:(List<?>)address.get(planner)){
                    if(element instanceof IPatternDetails p){var step=new JsonObject();step.addProperty("patternIndex",fixture.patterns.indexOf(p));step.addProperty("output",fixture.label(p.getPrimaryOutput().what()));path.add(step);}
                    else if(element instanceof Integer slot)path.add("slot="+slot);
                    else if(element instanceof AEKey k)path.add(fixture.label(k));
                }row.add("dependencyPath",path);
                var seeds=new JsonArray();for(var k:(Set<?>)solving.get(planner))seeds.add(fixture.label((AEKey)k));row.add("solvingCycleKeys",seeds);
                checkpoints.add(row);
            }catch(Exception e){throw new RuntimeException(e);}
        }
        JsonObject report(){
            var out=new JsonObject();out.addProperty("sourceQueries",queries);
            out.add("topPatternQueries",topKeys(patternQueries));out.add("topStockQueries",topKeys(stockQueries));
            var sampled=new JsonArray();stackSamples.entrySet().stream().sorted(Map.Entry.<String,Long>comparingByValue().reversed()).limit(25).forEach(e->{var row=new JsonObject();row.addProperty("frame",e.getKey());row.addProperty("samples",e.getValue());sampled.add(row);});out.add("sampledFrames",sampled);
            out.add("checkpoints",new Gson().toJsonTree(checkpoints));
            try{out.addProperty("finalVisits",visits.getInt(planner));out.addProperty("retainedTreeNodes",((Set<?>)tree.get(planner)).size());out.addProperty("acyclicEarlyAborts",field("acyclicAborts").getLong(planner));out.addProperty("cycleCompileHits",field("cycleCompileHits").getLong(planner));}catch(Exception e){throw new RuntimeException(e);}return out;
        }
        JsonArray topKeys(Map<AEKey,Long> map){var out=new JsonArray();map.entrySet().stream().sorted(Map.Entry.<AEKey,Long>comparingByValue().reversed()).limit(20).forEach(e->{var row=new JsonObject();row.addProperty("key",fixture.label(e.getKey()));row.addProperty("queries",e.getValue());var producers=new JsonArray();for(var p:fixture.recipes.getOrDefault(e.getKey(),List.of()))producers.add(fixture.patterns.indexOf(p));row.add("producerIndices",producers);out.add(row);});return out;}
        public void close(){sampler.shutdownNow();}
    }
    private static JsonObject run(Fixture f,boolean time,int seconds){
        return run(f,time,seconds,f.root,f.count);
    }
    private static JsonObject run(Fixture f,boolean time,int seconds,AEKey target,long count){
        var result=new JsonObject();result.addProperty("target",f.label(target));result.addProperty("amount",count);result.addProperty("timePlanning",time);result.addProperty("workerBudgetSeconds",seconds);long start=System.nanoTime();
        int old=Config.exactPlannerMaxSeconds;Config.exactPlannerMaxSeconds=seconds;
        var planner=new ExactCraftingPlanner(f,time);var trace=new Trace(f,planner);f.trace=trace;
        try{
            var plan=planner.plan(target,ExactCount.of(count));
            result.addProperty("planningElapsedMs",(System.nanoTime()-start)/1000000);
            result.addProperty("status",plan.simulation()?"missing_materials":"complete");result.addProperty("tasks",plan.tasks().size());result.addProperty("bytes",plan.bytes().display());result.addProperty("missingKeys",plan.missing().size());
            if(!plan.simulation()&&Boolean.getBoolean("ae2ts.jointPlannerExperiment")){
                var held=new HashMap<AEKey,java.math.BigInteger>();plan.used().forEach((k,n)->held.merge(k,n.toBigInteger(100),java.math.BigInteger::add));plan.emitted().forEach((k,n)->held.merge(k,n.toBigInteger(100),java.math.BigInteger::add));
                var fired=new HashMap<IPatternDetails,java.math.BigInteger>();
                for(var part:plan.schedule()){
                    if(part.pattern()==null)throw new AssertionError("TDS witness expected batched steps");var n=part.count().toBigInteger(100);var p=part.pattern();
                    for(var in:p.getInputs()){if(in.getPossibleInputs().length!=1)throw new AssertionError("Ambiguous TDS witness input");var s=in.getPossibleInputs()[0];var q=n.multiply(java.math.BigInteger.valueOf(s.amount())).multiply(java.math.BigInteger.valueOf(in.getMultiplier()));var previous=held.getOrDefault(s.what(),java.math.BigInteger.ZERO);if(previous.compareTo(q)<0)throw new AssertionError("Negative TDS prefix: "+f.label(s.what()));held.put(s.what(),previous.subtract(q));}
                    for(var s:p.getOutputs())held.merge(s.what(),n.multiply(java.math.BigInteger.valueOf(s.amount())),java.math.BigInteger::add);fired.merge(p,n,java.math.BigInteger::add);
                }
                plan.tasks().forEach((p,n)->{if(!n.toBigInteger(100).equals(fired.get(p)))throw new AssertionError("TDS task count mismatch");});
                held.merge(plan.output(),plan.amount().toBigInteger(100).negate(),java.math.BigInteger::add);
                var all=new HashSet<>(held.keySet());all.addAll(plan.surplus().keySet());for(var k:all)if(!held.getOrDefault(k,java.math.BigInteger.ZERO).equals(plan.surplus().getOrDefault(k,ExactCount.ZERO).toBigInteger(100)))throw new AssertionError("TDS final surplus mismatch");
                result.addProperty("integerPrefixReplay","passed");result.addProperty("scheduleSegments",plan.schedule().size());
                var external=new JsonArray();plan.emitted().forEach((k,n)->{var row=new JsonObject();row.addProperty("key",f.label(k));row.addProperty("count",n.display());external.add(row);});result.add("conditionalExternalSupply",external);
            }
            var missing=new JsonArray();for(var e:plan.missing().entrySet()){var row=new JsonObject();row.addProperty("key",f.label(e.getKey()));row.addProperty("count",e.getValue().display());missing.add(row);}result.add("missing",missing);
            // Independent conservation audit of every resource in the returned plan.
            var balance=new HashMap<AEKey,ExactCount>();plan.used().forEach((k,n)->{if(n.compareTo(ExactCount.of(f.available(k)))>0)throw new AssertionError("Over-reserved stock");balance.merge(k,n,ExactCount::add);});
            plan.emitted().forEach((k,n)->balance.merge(k,n,ExactCount::add));
            for(var task:plan.tasks().entrySet()){
                for(var in:task.getKey().getInputs()){if(in.getPossibleInputs().length>1){result.addProperty("conservationAudit","not evaluated: substitute allocation absent from public plan");return result;}var s=in.getPossibleInputs()[0];balance.merge(s.what(),task.getValue().multiply(-s.amount()),ExactCount::add);}
                for(var s:task.getKey().getOutputs())balance.merge(s.what(),task.getValue().multiply(s.amount()),ExactCount::add);
            }
            plan.missing().forEach((k,n)->balance.merge(k,n,ExactCount::add));balance.merge(plan.output(),plan.amount().multiply(-1),ExactCount::add);plan.surplus().forEach((k,n)->balance.merge(k,n.multiply(-1),ExactCount::add));
            if(balance.values().stream().anyMatch(n->!n.isZero()))throw new AssertionError("Material balance mismatch");result.addProperty("conservationAudit","passed");
        }catch(RuntimeException e){result.addProperty("status","rejected");result.addProperty("exception",e.getClass().getName());result.addProperty("reason",e.getMessage());var stack=new JsonArray();for(var frame:e.getStackTrace())stack.add(frame.toString());result.add("failureStack",stack);}
        finally{f.trace=null;trace.close();result.addProperty("elapsedMs",(System.nanoTime()-start)/1000000);result.add("diagnostics",trace.report());Config.exactPlannerMaxSeconds=old;
            if(Boolean.getBoolean("ae2ts.jointPlannerExperiment"))try{
                var field=ExactCraftingPlanner.class.getDeclaredField("jointDiagnostic");field.setAccessible(true);var joint=field.get(planner);
                if(joint!=null){var cf=joint.getClass().getDeclaredField("diagnosticCounts");cf.setAccessible(true);var ns=(java.math.BigInteger[])cf.get(joint);var rf=joint.getClass().getDeclaredField("recipes");rf.setAccessible(true);var rs=(List<?>)rf.get(joint);
                    if(ns!=null){var rows=new JsonArray();for(int j=0;j<ns.length;j++){var method=rs.get(j).getClass().getDeclaredMethod("pattern");method.setAccessible(true);var p=(IPatternDetails)method.invoke(rs.get(j));var row=new JsonObject();row.addProperty("patternIndex",f.patterns.indexOf(p));row.addProperty("count",ns[j]);rows.add(row);}Files.writeString(Path.of("joint-java-candidate.json"),new GsonBuilder().setPrettyPrinting().create().toJson(rows));}
                }
            }catch(Exception e){throw new AssertionError("Joint diagnostic export",e);}
        }
        return result;
    }
    @GameTest(template="empty",timeoutTicks=60000)
    public static void actualTdsSnapshotOnCurrentExactPlanner(GameTestHelper h)throws Exception{
        var data=JsonParser.parseString(Files.readString(Path.of("plansnapshot_tds.json"))).getAsJsonObject();
        var f=new Fixture(data);var report=new JsonObject();report.addProperty("patterns",f.patterns.size());report.addProperty("stockKeys",f.stock.size());report.addProperty("identities",f.keys.size());report.addProperty("infiniteStockInference",false);report.addProperty("identity","id+meta+literal NBT; no cross-version semantic normalization");report.addProperty("returns","explicit byproducts; input-slot remainder mapping not exported");
        var executor=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"TDS snapshot test");t.setDaemon(true);return t;});var future=executor.submit(()->{var results=new JsonArray();
            if(Boolean.getBoolean("ae2ts.tdsFocused")){
                for(int index:new int[]{5218,3800,1459,3371}){
                    var p=f.patterns.get(index);var row=run(f,true,15,p.getPrimaryOutput().what(),1);row.addProperty("targetPatternIndex",index);results.add(row);System.out.println("TDS_FOCUSED_STATUS index="+index+" "+row.get("status"));
                }
            }else if(Boolean.getBoolean("ae2ts.tdsTimeOnly")){
                for(int repeat=0;repeat<3;repeat++){
                    var row=run(new Fixture(data),true,15);results.add(row);
                    if(!"complete".equals(row.get("status").getAsString())||!row.has("integerPrefixReplay"))throw new AssertionError("Time-only TDS did not complete: "+row);
                }
            }else{results.add(run(f,false,15));System.out.println("TDS_ORDINARY_STATUS "+results.get(0).getAsJsonObject().get("status"));results.add(run(f,true,15));results.add(run(f,true,45));}return results;});
        poll(h,future,executor,report);
    }
    private static void poll(GameTestHelper h,Future<JsonArray> future,ExecutorService executor,JsonObject report){h.runAfterDelay(1,()->{
        if(!future.isDone()){try{Thread.sleep(5);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}poll(h,future,executor,report);return;}
        try{report.add("results",future.get());Files.writeString(Path.of(Boolean.getBoolean("ae2ts.tdsFocused")?"tds-focused-results.json":"tds-planner-results.json"),new GsonBuilder().setPrettyPrinting().create().toJson(report));System.out.println("TDS_DIAGNOSTIC_COMPLETE runs="+report.getAsJsonArray("results").size());h.succeed();}
        catch(Exception e){throw new RuntimeException(e);}finally{executor.shutdownNow();}
    });}
}
