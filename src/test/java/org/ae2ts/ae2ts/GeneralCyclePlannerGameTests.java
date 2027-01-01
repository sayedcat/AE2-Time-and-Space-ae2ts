package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class GeneralCyclePlannerGameTests {
    @GameTest(template="empty",timeoutTicks=3000) public static void realTimeSnapshotFindsSecondaryProducerAndJointRing(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(2,1,1));
        h.runAtTickTime(30,()->{
            var keys=new ArrayList<AEKey>();for(int i=0;i<32;i++)keys.add(k(53000+i));var raw=k(54000);var sibling=k(54001);var fuel=k(54002);
            var rs=new ArrayList<IPatternDetails>();for(int i=0;i<32;i++)rs.add(p(h,List.of(s(keys.get(i),1),s(fuel,1)),List.of(s(keys.get((i+1)%32),i==31?2:1))));
            rs.add(p(h,List.of(s(raw,1)),List.of(s(sibling,1),s(fuel,320))));
            var grid=host.getMainNode().getGrid();var action=appeng.api.networking.security.IActionSource.ofMachine(host);
            h.assertTrue(TimePlanning.available(grid),"Online AE2TS CPU required for async planning");
            var backing=new KeyCounter();backing.add(keys.get(0),1);backing.add(raw,1);
            var storage=new appeng.api.storage.MEStorage(){
                public long insert(AEKey key,long amount,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){if(mode==appeng.api.config.Actionable.MODULATE)backing.add(key,amount);return amount;}
                public long extract(AEKey key,long amount,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){long n=Math.min(amount,backing.get(key));if(mode==appeng.api.config.Actionable.MODULATE)backing.remove(key,n);return n;}
                public void getAvailableStacks(KeyCounter out){for(var e:backing)out.add(e.getKey(),e.getLongValue());}
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Joint fixture");}
            };
            grid.getStorageService().addGlobalStorageProvider(out->out.mount(storage,0));
            grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return rs;}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails pattern,KeyCounter[] in){return false;}
            });
            var normal=ExactCraftingPlanner.snapshot(grid,action,h.getLevel(),fuel,false);while(!normal.step()){}
            h.assertTrue(normal.patterns(fuel).isEmpty(),"Ordinary snapshot keeps primary producer lookup");
            var future=TimePlanning.submitExact(grid,action,h.getLevel(),keys.get(0),ExactCount.of(10),true);
            awaitJointSnapshot(h,future,raw,sibling);
        });
    }
    private static void awaitJointSnapshot(GameTestHelper h,java.util.concurrent.Future<ExactCraftingPlan> future,AEKey raw,AEKey sibling){
        h.runAfterDelay(1,()->{
            if(!future.isDone()){try{Thread.sleep(2);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new RuntimeException(e);}awaitJointSnapshot(h,future,raw,sibling);return;}
            try{var result=future.get();replay(h,result);h.assertTrue(result.used().get(raw).asLong().orElseThrow()==1,"Secondary producer inputs paid once");h.assertTrue(result.surplus().get(sibling).asLong().orElseThrow()==1,"Primary sibling preserved as surplus");}
            catch(Exception e){throw new RuntimeException(e);}h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=500) public static void jointLargeRingUsesOnlyFiniteSeedAndDeclaredExternalSupply(GameTestHelper h){
        var keys=new ArrayList<AEKey>();for(int i=0;i<32;i++)keys.add(k(51000+i));var fuel=k(52000);
        var rs=new ArrayList<IPatternDetails>();for(int i=0;i<32;i++)rs.add(p(h,List.of(s(keys.get(i),1),s(fuel,1)),List.of(s(keys.get((i+1)%32),i==31?2:1))));
        for(boolean external:List.of(false,true)){
            var source=new ExactCraftingPlanner.Source(){
                public long available(AEKey key){return key.equals(keys.get(0))?1:key.equals(fuel)&&!external?320:0;}
                public List<IPatternDetails> patterns(AEKey key){return rs.stream().filter(p->p.getPrimaryOutput().what().equals(key)).toList();}
                public Collection<IPatternDetails> allPatterns(){return rs;}
                public boolean canEmit(AEKey key){return external&&key.equals(fuel);}
                public boolean infinite(AEKey key){return false;}
                public net.minecraft.world.level.Level level(){return h.getLevel();}
            };
            var result=new ExactCraftingPlanner(source,true).plan(keys.get(0),ExactCount.of(10));
            h.assertTrue(!result.simulation()&&!result.schedule().isEmpty(),"Joint ring has an integer execution witness");
            var stock=new HashMap<AEKey,java.math.BigInteger>();result.used().forEach((k,n)->stock.put(k,n.toBigInteger(100)));result.emitted().forEach((k,n)->stock.merge(k,n.toBigInteger(100),java.math.BigInteger::add));
            for(var part:result.schedule()){h.assertTrue(part.pattern()!=null,"Joint witness batches");var n=part.count().toBigInteger(100);for(var input:part.pattern().getInputs()){var s=input.getPossibleInputs()[0];var need=n.multiply(java.math.BigInteger.valueOf(s.amount()));h.assertTrue(stock.getOrDefault(s.what(),java.math.BigInteger.ZERO).compareTo(need)>=0,"Each batch has finite paid inputs");stock.merge(s.what(),need.negate(),java.math.BigInteger::add);}for(var s:part.pattern().getOutputs())stock.merge(s.what(),n.multiply(java.math.BigInteger.valueOf(s.amount())),java.math.BigInteger::add);}
            h.assertTrue(result.emitted().isEmpty()!=external,"Only declared supply emits");h.assertTrue(stock.get(keys.get(0)).longValueExact()==11,"Ten new products and original seed");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void jointPlanningOnlyRunsInTimeMode(GameTestHelper h)throws Exception{
        var a=k(49001);var b=k(49002);var recipe=p(h,List.of(s(a,1)),List.of(s(b,1)));
        var source=new ExactCraftingPlanner.Source(){
            public long available(AEKey key){return key.equals(a)?1:0;}
            public List<IPatternDetails> patterns(AEKey key){return key.equals(b)?List.of(recipe):List.of();}
            public Collection<IPatternDetails> allPatterns(){throw new AssertionError("Ordinary mode must not enter joint catalog");}
            public boolean canEmit(AEKey key){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
        replay(h,new ExactCraftingPlanner(source,false).plan(b,ExactCount.ONE));
        h.succeed();
    }
    @GameTest(template="empty") public static void sharedSeedSchedulerBacktracksGreedyWithdrawal(GameTestHelper h)throws Exception{
        var a=k(41001);var b=k(41002);var c=k(41003);
        var convert=p(h,List.of(s(a,1)),List.of(s(b,1)));var split=p(h,List.of(s(a,1)),List.of(s(c,1)));var grow=p(h,List.of(s(b,1),s(c,1)),List.of(s(a,4)));
        var source=new ExactCraftingPlanner.Source(){public long available(AEKey key){return key.equals(a)?2:0;}public List<IPatternDetails> patterns(AEKey key){return List.of();}public boolean canEmit(AEKey key){return false;}public net.minecraft.world.level.Level level(){return h.getLevel();}};
        var planner=new ExactCraftingPlanner(source,true);var address=ExactCraftingPlanner.class.getDeclaredField("address");address.setAccessible(true);((List<Object>)address.get(planner)).add(b);
        var deadline=ExactCraftingPlanner.class.getDeclaredField("deadline");deadline.setAccessible(true);deadline.setLong(planner,System.nanoTime()+5_000_000_000L);
        var visits=ExactCraftingPlanner.class.getDeclaredField("maxVisits");visits.setAccessible(true);visits.setInt(planner,100000);
        var stepType=Class.forName(ExactCraftingPlanner.class.getName()+"$CycleStep");var step=stepType.getDeclaredConstructors()[0];step.setAccessible(true);
        var cycleType=Class.forName(ExactCraftingPlanner.class.getName()+"$Cycle");var constructor=cycleType.getDeclaredConstructors()[0];constructor.setAccessible(true);
        var cycle=constructor.newInstance(List.of(step.newInstance(convert,3L),step.newInstance(split,1L),step.newInstance(grow,1L)),Map.of(a,java.math.BigInteger.valueOf(4)),Map.of(a,java.math.BigInteger.ZERO,b,java.math.BigInteger.valueOf(2),c,java.math.BigInteger.ZERO),Set.of(a,b,c));
        var stateType=Class.forName(ExactCraftingPlanner.class.getName()+"$State");var stateConstructor=stateType.getDeclaredConstructor();stateConstructor.setAccessible(true);
        var schedule=ExactCraftingPlanner.class.getDeclaredMethod("scheduleCycle",cycleType,stateType);schedule.setAccessible(true);var result=schedule.invoke(planner,cycle,stateConstructor.newInstance());
        var wordMethod=cycleType.getDeclaredMethod("word");wordMethod.setAccessible(true);var patternMethod=stepType.getDeclaredMethod("pattern");patternMethod.setAccessible(true);var countMethod=stepType.getDeclaredMethod("copies");countMethod.setAccessible(true);
        var stock=new HashMap<AEKey,Long>();stock.put(a,2L);long total=0;
        for(var firing:(List<?>)wordMethod.invoke(result)){var recipe=(IPatternDetails)patternMethod.invoke(firing);long count=(long)countMethod.invoke(firing);total+=count;for(long n=0;n<count;n++){for(var input:recipe.getInputs()){var in=input.getPossibleInputs()[0];h.assertTrue(stock.getOrDefault(in.what(),0L)>=in.amount(),"Two real shared seeds suffice without invented stock");stock.merge(in.what(),-in.amount(),Long::sum);}for(var out:recipe.getOutputs())stock.merge(out.what(),out.amount(),Long::sum);}}
        h.assertTrue(total==5&&stock.get(a)==2&&stock.get(b)==2&&stock.get(c)==0,"Backtracked schedule preserves exact firing counts and final balance");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=1000) public static void longDeterministicRingsHaveExecutableWitnesses(GameTestHelper h){
        for(int size:new int[]{17,32,64}){
            var keys=new ArrayList<AEKey>();for(int i=0;i<size;i++)keys.add(k(30000+size*100+i));var fuel=k(39000+size);var recipes=new ArrayList<IPatternDetails>();
            for(int i=0;i<size;i++)recipes.add(p(h,List.of(s(keys.get(i),1),s(fuel,1)),List.of(s(keys.get((i+1)%size),i==size-1?2:1))));
            for(boolean time:List.of(false,true))replay(h,plan(h,recipes,Map.of(keys.get(size/2),1L,fuel,100000L),keys.get(0),20,time));
            h.assertTrue(plan(h,recipes,Map.of(fuel,100000L),keys.get(0),20,true).simulation(),"Long ring still needs real seed: "+size);
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=1000) public static void fiveStageAmplificationWithSharedExternalBranches(GameTestHelper h){
        var a=k(28001);var b=k(28002);var c=k(28003);var d=k(28004);var e=k(28005);var x=k(28006);var y=k(28007);var z=k(28008);
        var recipes=List.of(p(h,List.of(s(a,1),s(x,1)),List.of(s(b,4))),p(h,List.of(s(b,1),s(z,10)),List.of(s(c,2))),
                p(h,List.of(s(c,1)),List.of(s(d,64))),p(h,List.of(s(d,4)),List.of(s(e,4))),p(h,List.of(s(e,4),s(y,1)),List.of(s(a,4))));
        for(boolean time:List.of(false,true))for(int seed=0;seed<5;seed++){
            var stock=new HashMap<AEKey,Long>();stock.put(List.of(a,b,c,d,e).get(seed),seed>=3?4L:1L);stock.put(x,10000L);stock.put(y,10000L);stock.put(z,100000L);
            var plan=plan(h,recipes,stock,a,128,time);replay(h,plan);
        }
        var absent=plan(h,recipes,Map.of(x,10000L,y,10000L,z,100000L),a,128,true);h.assertTrue(absent.simulation(),"No spontaneous material seed in a large gain ring");h.succeed();
    }
    private static AEKey k(int id){var s=new ItemStack(Items.STONE);s.set(DataComponents.DAMAGE,id);return AEItemKey.of(s);}
    private static GenericStack s(AEKey k,long n){return new GenericStack(k,n);}
    private static IPatternDetails p(GameTestHelper h,List<GenericStack> in,List<GenericStack> out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,out),h.getLevel());}
    private static ExactCraftingPlan plan(GameTestHelper h,List<IPatternDetails> recipes,Map<AEKey,Long> stock,AEKey target,long n,boolean time){
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey key){return stock.getOrDefault(key,0L);}
            public List<IPatternDetails> patterns(AEKey key){return recipes.stream().filter(p->p.getPrimaryOutput().what().equals(key)).toList();}
            public boolean canEmit(AEKey key){return false;}
            public boolean infinite(AEKey key){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        },time).plan(target,ExactCount.of(n));
    }
    private static void replay(GameTestHelper h,ExactCraftingPlan plan){
        h.assertTrue(!plan.simulation(),"Executable complete plan: "+plan.missing().entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList());
        var stock=new HashMap<AEKey,Long>();plan.used().forEach((k,n)->stock.put(k,n.asLong().orElseThrow()));
        var schedule=plan.schedule();if(schedule.isEmpty())schedule=plan.tasks().entrySet().stream().map(e->ExactSchedule.step(e.getKey(),e.getValue())).toList();
        var cursor=new ExactSchedule.Cursor(schedule);var counts=new HashMap<IPatternDetails,Long>();int steps=0;
        while(cursor.pattern()!=null){h.assertTrue(++steps<20000,"Replay bound");var p=cursor.pattern();
            for(var in:p.getInputs()){var s=in.getPossibleInputs()[0];long amount=s.amount()*in.getMultiplier();long available=stock.getOrDefault(s.what(),0L);h.assertTrue(available>=amount,"No negative intermediate prefix");stock.put(s.what(),available-amount);}
            for(var out:p.getOutputs())stock.merge(out.what(),out.amount(),Long::sum);
            counts.merge(p,1L,Long::sum);cursor.dispatched();
        }
        plan.tasks().forEach((p,n)->h.assertTrue(counts.getOrDefault(p,0L)==n.asLong().orElseThrow(),"Witness matches task quantities"));
        stock.merge(plan.output(),-plan.amount().asLong().orElseThrow(),Long::sum);
        var keys=new HashSet<>(stock.keySet());keys.addAll(plan.surplus().keySet());
        for(var key:keys)h.assertTrue(stock.getOrDefault(key,0L)==plan.surplus().getOrDefault(key,ExactCount.ZERO).asLong().orElseThrow(),"Independent conservation");
    }
    @GameTest(template="empty",timeoutTicks=1000) public static void generatedRingsAcrossIdentitiesAndScales(GameTestHelper h){
        int cases=0;
        for(int length:new int[]{2,3,5})for(int scale:new int[]{1,3,11})for(boolean time:List.of(false,true)){
            var keys=new ArrayList<AEKey>();for(int i=0;i<length;i++)keys.add(k(10000+length*1000+scale*20+i));var fuel=k(19000+scale);
            var recipes=new ArrayList<IPatternDetails>();
            for(int i=0;i<length;i++)recipes.add(p(h,List.of(s(keys.get(i),scale),s(fuel,1)),List.of(s(keys.get((i+1)%length),i==length-1?scale*2:scale))));
            for(int seed=0;seed<length;seed++){
                var ordered=new ArrayList<>(recipes);Collections.rotate(ordered,seed);
                replay(h,plan(h,ordered,Map.of(keys.get(seed),(long)scale,fuel,1000L),keys.get(0),scale*20L,time));cases++;
            }
        }System.out.println("GENERAL_CYCLE_GENERATED cases="+cases);h.succeed();
    }
    @GameTest(template="empty") public static void interleavingReducesBootstrapForAnyIdentity(GameTestHelper h){
        var a=k(21001);var b=k(21002);var c=k(21003);var fuel=k(21004);
        // A->B in large batches; B+C produce more A; A also makes C.
        // Whole-recipe grouping requires much more stock than an alternating prefix.
        var convert=p(h,List.of(s(a,8),s(fuel,1)),List.of(s(b,8)));
        var split=p(h,List.of(s(a,1)),List.of(s(c,1)));
        var grow=p(h,List.of(s(b,2),s(c,2),s(fuel,1)),List.of(s(a,8)));
        for(boolean time:List.of(false,true))for(var order:List.of(List.of(convert,split,grow),List.of(grow,convert,split),List.of(split,grow,convert))){
            replay(h,plan(h,order,Map.of(a,10L,fuel,1000L),b,100,time));
            var empty=plan(h,order,Map.of(fuel,1000L),b,100,time);h.assertTrue(empty.simulation(),"No free seed for an empty cyclic component");
        }h.succeed();
    }
    @GameTest(template="empty") public static void feasibleProducerAlternativeBeatsMissingSharedBranch(GameTestHelper h){
        var a=k(22001);var b=k(22002);var c=k(22003);var fuel=k(22004);var rare=k(22005);
        var bad=p(h,List.of(s(a,2),s(rare,1)),List.of(s(b,4)));
        var good=p(h,List.of(s(a,2),s(fuel,1)),List.of(s(b,4)));
        var split=p(h,List.of(s(a,1)),List.of(s(c,1)));
        var grow=p(h,List.of(s(b,1),s(c,1)),List.of(s(a,4)));
        for(boolean time:List.of(false,true)){
            var plan=plan(h,List.of(bad,split,grow,good),Map.of(a,3L,fuel,1000L),c,60,time);
            replay(h,plan);h.assertTrue(!plan.tasks().containsKey(bad),"Missing producer does not suppress feasible producer");
        }h.succeed();
    }
    @GameTest(template="empty") public static void ordinaryCraftedRoutePrecedesRecycling(GameTestHelper h){
        var a=k(23001);var b=k(23002);var raw=k(23003);var fuel=k(23004);
        var first=p(h,List.of(s(a,1),s(fuel,1)),List.of(s(b,2)));
        var second=p(h,List.of(s(b,1)),List.of(s(a,1)));
        var external=p(h,List.of(s(raw,1)),List.of(s(a,2)));
        for(boolean time:List.of(false,true)){
            var result=plan(h,List.of(first,second,external),Map.of(raw,5L,fuel,10L),b,20,time);
            h.assertTrue(!result.simulation()&&!result.tasks().containsKey(second),"Craftable acyclic seed route works without recycling or invented fuel");
        }h.succeed();
    }
    @GameTest(template="empty") public static void stockedSubstitutesShareFiniteInventory(GameTestHelper h){
        var a=k(24001);var substitute=k(24002);var target=k(24003);
        IPatternDetails.IInput input=new IPatternDetails.IInput(){
            public GenericStack[] getPossibleInputs(){return new GenericStack[]{s(a,1),s(substitute,1)};}
            public long getMultiplier(){return 1;}
            public boolean isValid(AEKey key,net.minecraft.world.level.Level level){return key.equals(a)||key.equals(substitute);}
            public AEKey getRemainingKey(AEKey key){return null;}
        };
        IPatternDetails recipe=new IPatternDetails(){
            public AEItemKey getDefinition(){return AEItemKey.of(Items.PAPER);}
            public IInput[] getInputs(){return new IInput[]{input,input};}
            public List<GenericStack> getOutputs(){return List.of(s(target,1));}
        };
        var back=p(h,List.of(s(target,1)),List.of(s(a,1)));
        for(boolean time:List.of(false,true)){
            var plan=plan(h,List.of(recipe,back),Map.of(substitute,6L),target,3,time);
            h.assertTrue(!plan.simulation()&&plan.used().get(substitute).asLong().orElseThrow()==6&&plan.tasks().size()==1,"Stored substitute allocation is generic and two slots reserve the stock once");
            var missing=plan(h,List.of(recipe,back),Map.of(substitute,5L),target,3,time);
            h.assertTrue(missing.simulation(),"A shared substitute cannot be reserved twice");
        }h.succeed();
    }
    @GameTest(template="empty") public static void failedProbePreservesAlternativesAndQueriesResetPerOrder(GameTestHelper h)throws Exception{
        var a=k(25001);var target=k(25002);var raw=k(25003);var missing=k(25004);
        var bad=p(h,List.of(s(missing,1),s(a,1)),List.of(s(target,1)));
        var good=p(h,List.of(s(a,1)),List.of(s(target,1)));
        var back=p(h,List.of(s(target,1)),List.of(s(a,1)));
        var bootstrap=p(h,List.of(s(raw,1)),List.of(s(a,1)));
        var stock=new HashMap<AEKey,Long>();stock.put(raw,3L);var queries=new HashMap<AEKey,Integer>();
        var planner=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey key){return stock.getOrDefault(key,0L);}
            public List<IPatternDetails> patterns(AEKey key){queries.merge(key,1,Integer::sum);return List.of(bad,good,back,bootstrap).stream().filter(p->p.getPrimaryOutput().what().equals(key)).toList();}
            public boolean canEmit(AEKey key){return false;}
            public boolean infinite(AEKey key){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        });
        var complete=planner.plan(target,ExactCount.of(3));
        h.assertTrue(!complete.simulation()&&!complete.tasks().containsKey(bad),"A failed probe cannot suppress the feasible alternative or reserve stock");
        h.assertTrue(queries.values().stream().allMatch(n->n==1),"Recipe topology fetched at most once per resource per order");
        queries.clear();stock.clear();var absent=planner.plan(target,ExactCount.of(3));
        h.assertTrue(absent.simulation(),"Next order rereads changed inventory, never reuses a successful material plan");
        var aborts=ExactCraftingPlanner.class.getDeclaredField("acyclicAborts");aborts.setAccessible(true);
        h.assertTrue(aborts.getLong(planner)>0,"Speculative missing dependency exits early");
        h.assertTrue(queries.values().stream().allMatch(n->n==1),"Topology cache resets for a new order");h.succeed();
    }
}
