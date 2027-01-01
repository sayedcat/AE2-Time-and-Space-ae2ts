package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class PlannerGrowthGameTests {
    private static final AEKey ALLOY = AEItemKey.of(Items.GOLD_INGOT);
    private static final AEKey IRON = AEItemKey.of(Items.IRON_INGOT);
    private static final AEKey DUST = AEItemKey.of(Items.REDSTONE);
    private static final AEKey ORE = AEItemKey.of(Items.RAW_IRON);
    private static final AEKey RAW = AEItemKey.of(Items.COAL);
    private static final AEKey STARTER = AEItemKey.of(Items.QUARTZ);
    private static final AEKey PRODUCT = AEItemKey.of(Items.DIAMOND);

    private static GenericStack s(AEKey key, long n) { return new GenericStack(key, n); }
    private static IPatternDetails recipe(GameTestHelper h, GenericStack out, GenericStack... in) {
        return PatternDetailsHelper.decodePattern(
                PatternDetailsHelper.encodeProcessingPattern(List.of(in), List.of(out)), h.getLevel());
    }
    private static ExactCraftingPlanner solver(GameTestHelper h, List<IPatternDetails> recipes,
                                               Map<AEKey, Long> stock, boolean time) {
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source() {
            public long available(AEKey key) { return stock.getOrDefault(key, 0L); }
            public List<IPatternDetails> patterns(AEKey key) {
                return recipes.stream().filter(p -> p.getPrimaryOutput().what().equals(key)).toList();
            }
            public Collection<IPatternDetails> allPatterns() { return recipes; }
            public boolean canEmit(AEKey key) { return false; }
            public Level level() { return h.getLevel(); }
        }, time);
    }
    private static <K> long n(Map<K, ExactCount> map, K key) {
        return map.getOrDefault(key, ExactCount.ZERO).asLong().orElseThrow();
    }

    // Replay independently, including the exact proposed top-up for a shortage preview.
    private static void replay(GameTestHelper h, ExactCraftingPlan plan) {
        Map<AEKey,Long> held = new HashMap<>();
        for (var pool : List.of(plan.used(), plan.missing()))
            pool.forEach((k, v) -> held.merge(k, v.asLong().orElseThrow(), Math::addExact));
        var left = new HashMap<IPatternDetails,Long>();
        plan.tasks().forEach((k, v) -> left.put(k, v.asLong().orElseThrow()));
        var cursor = new ExactSchedule.Cursor(plan.schedule());
        for (int i = 0; cursor.pattern() != null; i++) {
            var p = cursor.pattern();
            h.assertTrue(i < 20000 && left.merge(p, -1L, Long::sum) >= 0, "Bounded, declared operations");
            for (var in : p.getInputs()) {
                var v = in.getPossibleInputs()[0];
                long count = Math.multiplyExact(v.amount(), in.getMultiplier());
                h.assertTrue(held.merge(v.what(), -count, Long::sum) >= 0, "Unfunded prefix " + v.what());
            }
            for (var out : p.getOutputs()) held.merge(out.what(), out.amount(), Math::addExact);
            cursor.dispatched();
        }
        h.assertTrue(left.values().stream().allMatch(v -> v == 0), "All operations scheduled");
        held.merge(plan.output(), -plan.amount().asLong().orElseThrow(), Long::sum);
        plan.surplus().forEach((k, v) -> held.merge(k, -v.asLong().orElseThrow(), Long::sum));
        h.assertTrue(held.values().stream().allMatch(v -> v == 0), "Exact conservation " + held);
    }

    @GameTest(template="empty", timeoutTicks=500)
    public static void fixedGrowthExceedsLegacyTransitionLimit(GameTestHelper h) {
        var keys=List.of(IRON,DUST,RAW,STARTER,PRODUCT);
        int[] sizes={2,3,5,7,11};
        var recipes=new ArrayList<IPatternDetails>();
        var inputs=new ArrayList<GenericStack>();
        for(int i=0;i<sizes.length;i++){
            recipes.add(recipe(h,s(keys.get(i),256L*sizes[i]),s(ORE,1)));
            inputs.add(s(keys.get(i),256));
        }
        inputs.add(s(ALLOY,64));
        var grow=recipe(h,s(ALLOY,1024),inputs.toArray(GenericStack[]::new));
        recipes.add(grow);
        var planner=solver(h,recipes,Map.of(ALLOY,64L,ORE,10000L),true);
        int rounds=2048;
        long start=System.nanoTime();
        var plan=planner.plan(ALLOY,ExactCount.of(960L*rounds),Map.of(grow.getDefinition(),ExactCount.of(rounds)));
        System.out.println("GROWTH_LONG_PERIOD us="+(System.nanoTime()-start)/1000+" "+planner.diagnostics());
        h.assertTrue(!plan.simulation() && plan.schedule().size()==6 && n(plan.used(),ALLOY)==64,
                "A 2310-step upstream period does not require simulation");
        for(int i=0;i<sizes.length;i++)h.assertTrue(n(plan.tasks(),recipes.get(i))==(rounds+sizes[i]-1)/sizes[i],
                "Each supply batch rounds independently");
        replay(h,plan);
        h.succeed();
    }

    @GameTest(template="empty", timeoutTicks=500)
    public static void fixedFusionBranchKeepsPhysicalSeed(GameTestHelper h) {
        var grow = recipe(h, s(ALLOY,1024), s(IRON,256), s(DUST,256), s(ALLOY,64));
        var iron = recipe(h, s(IRON,613), s(ORE,1));
        var dust = recipe(h, s(DUST,977), s(RAW,1));
        var stock = new HashMap<>(Map.of(ALLOY,64L, ORE,1_000_000_000L, RAW,1_000_000_000L));
        var planner = solver(h,List.of(grow,iron,dust),stock,true);
        for(long rounds:new long[]{2048,1_000_000_000L}){
            var start=System.nanoTime();
            var plan=planner.plan(ALLOY,ExactCount.of(rounds*960),Map.of(grow.getDefinition(),ExactCount.of(rounds)));
            System.out.println("GROWTH_FIXED rounds="+rounds+" us="+(System.nanoTime()-start)/1000+" "+planner.diagnostics());
            h.assertTrue(!plan.simulation() && n(plan.used(),ALLOY)==64 && n(plan.surplus(),ALLOY)==64,
                    "Startup stock cannot count as new production");
            h.assertTrue(n(plan.tasks(),grow)==rounds && plan.schedule().size()==3,"Only two upstream batches and a loop");
            h.assertTrue(n(plan.used(),ORE)==(rounds*256+612)/613 && n(plan.used(),RAW)==(rounds*256+976)/977,
                    "Exact large batch costs");
            var automatic=planner.plan(ALLOY,ExactCount.of(rounds*960));
            h.assertTrue(plan.bytes().compareTo(automatic.bytes())==0,"No double memory charge for the startup loan");
            if(rounds==2048)replay(h,plan);
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void bootstrapDeficitsAndCompetingAmplifiers(GameTestHelper h) {
        var grow = recipe(h, s(ALLOY,1024), s(IRON,256), s(ALLOY,64));
        var other = recipe(h, s(ALLOY,1024), s(DUST,256), s(ALLOY,64));
        var starter = recipe(h, s(ALLOY,1), s(STARTER,1));
        var stock = new HashMap<AEKey,Long>();
        for(boolean time:List.of(false,true)){
            var planner=solver(h,List.of(other,grow,starter),stock,time);
            for(long held:new long[]{0,1,63,64,500})for(boolean bootstrap:List.of(false,true)){
                stock.clear();stock.put(ALLOY,held);stock.put(IRON,2560L);
                long deficit=Math.max(0,64-held);
                if(bootstrap)stock.put(STARTER,deficit);
                var plan=planner.plan(ALLOY,ExactCount.of(9600));
                h.assertTrue(n(plan.tasks(),grow)==10 && !plan.tasks().containsKey(other),"No seed stolen by other growth");
                h.assertTrue(n(plan.tasks(),starter)==(bootstrap?deficit:0),"Craft only the deficit, once");
                h.assertTrue(n(plan.used(),ALLOY)==Math.min(64,held) && n(plan.surplus(),ALLOY)==64,"One physical seed");
                h.assertTrue(n(plan.missing(),ALLOY)==(bootstrap?0:deficit),"Report missing startup, not gross product");
                replay(h,plan);
            }
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void twoLoopsShareUpstreamRemainderExactlyOnce(GameTestHelper h) {
        var upstream=recipe(h,s(IRON,1000),s(ORE,1));
        var first=recipe(h,s(ALLOY,2),s(ALLOY,1),s(IRON,700));
        var second=recipe(h,s(DUST,2),s(DUST,1),s(IRON,400));
        var finish=recipe(h,s(PRODUCT,1),s(ALLOY,2),s(DUST,7));
        for(boolean time:List.of(false,true))for(long ore:new long[]{3,4}){
            var plan=solver(h,List.of(finish,first,second,upstream),Map.of(ALLOY,1L,DUST,1L,ORE,ore),time)
                    .plan(PRODUCT,ExactCount.ONE);
            h.assertTrue(n(plan.tasks(),first)==1 && n(plan.tasks(),second)==6,"Use both physical seeds");
            h.assertTrue(n(plan.tasks(),upstream)==4 && n(plan.surplus(),IRON)==900,"3100 iron consumes four batches");
            h.assertTrue(n(plan.missing(),ORE)==4-ore,"One ore cannot be spent twice");
            replay(h,plan);
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=500)
    public static void nestedGrowthHasIndependentSeedsAndNetRounding(GameTestHelper h) {
        var ingot=recipe(h,s(ALLOY,1024),s(ALLOY,64),s(ORE,256));
        var plate=recipe(h,s(PRODUCT,1024),s(PRODUCT,64),s(ALLOY,256));
        var stock=new HashMap<>(Map.of(PRODUCT,64L,ORE,512L,ALLOY,64L));
        var planner=solver(h,List.of(ingot,plate),stock,true);
        for(long seed:new long[]{64,63,0}){
            stock.put(ALLOY,seed);
            var plan=planner.plan(PRODUCT,ExactCount.of(4800));
            h.assertTrue(n(plan.missing(),ALLOY)==64-seed && n(plan.used(),PRODUCT)==64,
                    "Each tier starts from its own stock");
            h.assertTrue(n(plan.tasks(),plate)==5 && n(plan.tasks(),ingot)==2 && n(plan.used(),ORE)==512,
                    "Five plate runs need 1280 ingots, not five separate ingot batches");
            h.assertTrue(n(plan.surplus(),PRODUCT)==64 && n(plan.surplus(),ALLOY)==704,"Net balances of both tiers");
            replay(h,plan);
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=500)
    public static void twoFuelRoutesShareOneSeed(GameTestHelper h) {
        var a=recipe(h,s(ALLOY,1024),s(ALLOY,64),s(IRON,256));
        var b=recipe(h,s(ALLOY,1024),s(ALLOY,64),s(DUST,256));
        for(boolean time:List.of(false,true))for(boolean reverse:List.of(false,true)){
            var recipes=reverse?List.of(b,a):List.of(a,b);
            var plan=solver(h,recipes,Map.of(ALLOY,64L,IRON,768L,DUST,512L),time).plan(ALLOY,ExactCount.of(4800));
            h.assertTrue(!plan.simulation() && n(plan.tasks(),a)==3 && n(plan.tasks(),b)==2,
                    "Split the order across both funded fuels");
            h.assertTrue(n(plan.used(),ALLOY)==64 && n(plan.surplus(),ALLOY)==64,"No duplicate startup");
            replay(h,plan);
            var shortPlan=solver(h,recipes,Map.of(ALLOY,64L,IRON,767L,DUST,512L),time).plan(ALLOY,ExactCount.of(4800));
            h.assertTrue(shortPlan.simulation()&&n(shortPlan.missing(),IRON)==1&&shortPlan.missing().size()==1,
                    "Only the last unit of fuel is missing in a combined order");
            replay(h,shortPlan);
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=500)
    public static void lastSeedSurvivesSiblingWithdrawals(GameTestHelper h) {
        var grow=recipe(h,s(ALLOY,1024),s(ALLOY,64),s(IRON,256));
        var small=recipe(h,s(RAW,1),s(ALLOY,64));
        var large=recipe(h,s(DUST,1),s(ALLOY,960));
        for(boolean time:List.of(false,true))for(boolean reverse:List.of(false,true)){
            var finish=recipe(h,s(PRODUCT,1),s(reverse?DUST:RAW,1),s(reverse?RAW:DUST,1));
            var planner=solver(h,List.of(finish,small,large,grow),Map.of(ALLOY,64L,IRON,256L),time);
            var plan=planner.plan(PRODUCT,ExactCount.ONE);
            h.assertTrue(!plan.simulation() && n(plan.used(),ALLOY)==64 && n(plan.tasks(),grow)==1,
                    "Both siblings are funded by the same real seed and one growth step");
            h.assertTrue(plan.schedule().getFirst().pattern().equals(grow),"Grow before consuming the last seed");
            replay(h,plan);
        }
        h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=500)
    public static void jointSeedGateAndRecycledInput(GameTestHelper h) {
        var grow=recipe(h,s(ALLOY,1024),s(ALLOY,64),s(IRON,256));
        // Include a large conversion component so this plan uses the joint solver.
        var recipes=new ArrayList<>(List.of(grow));
        var chain=new ArrayList<AEKey>();chain.add(IRON);
        for(int i=1;i<32;i++){
            var stack=new net.minecraft.world.item.ItemStack(Items.STONE);
            stack.set(net.minecraft.core.component.DataComponents.DAMAGE,500000+i);
            chain.add(AEItemKey.of(stack));
        }
        for(int i=0;i<32;i++)recipes.add(recipe(h,s(chain.get(i),1),s(chain.get((i+1)%32),1)));
        for(long seed:new long[]{64,63}){
            var planner=solver(h,recipes,Map.of(IRON,256L*2048,ALLOY,seed),true);
            var plan=planner.plan(ALLOY,ExactCount.of(2048L*960));
            System.out.println("GROWTH_JOINT seed="+seed+" "+planner.diagnostics());
            h.assertTrue(n(plan.missing(),ALLOY)==64-seed && n(plan.used(),ALLOY)==seed,"Physical seed checked before replay");
            h.assertTrue(planner.diagnostics().contains(seed==64?"solver=joint":"jointSeedBlocked=true"),"Expected joint route");
            h.assertTrue(n(plan.tasks(),grow)==2048 && n(plan.surplus(),ALLOY)==64,"Joint growth accounting");
            replay(h,plan);
        }
        h.succeed();
    }

    @GameTest(template="empty", timeoutTicks=500)
    public static void missingFuelWithAlternativeAndIndependentRounding(GameTestHelper h) {
        var grow = recipe(h, s(ALLOY,1024), s(IRON,256), s(DUST,256), s(ALLOY,64));
        var starter = recipe(h, s(ALLOY,64), s(STARTER,64));
        var iron = recipe(h, s(IRON,613), s(ORE,1));
        var dust = recipe(h, s(DUST,977), s(RAW,1));
        int rounds = 2048;
        var finish = recipe(h, s(PRODUCT,1), s(ALLOY,64 + rounds * 960));
        long ores = (rounds * 256L + 612) / 613, raw = (rounds * 256L + 976) / 977;
        var stock = new HashMap<>(Map.of(ALLOY,64L, ORE,ores-1, RAW,raw));
        var planner = solver(h, List.of(finish,grow,starter,iron,dust), stock, true);
        for (int i = 0; i < 3; i++) {
            long start = System.nanoTime();
            ExactCraftingPlan plan;
            try { plan = planner.plan(PRODUCT, ExactCount.ONE); }
            finally {
                System.out.println("GROWTH_MIXED iteration=" + i + " us=" + (System.nanoTime()-start)/1000
                        + " " + planner.diagnostics());
            }
            h.assertTrue(n(plan.tasks(),grow) == rounds && !plan.tasks().containsKey(starter), "Net growth only");
            h.assertTrue(n(plan.used(),ALLOY) == 64 && n(plan.missing(),ORE) == (i==0 ? 1 : 0)
                    && plan.missing().size() == (i==0 ? 1 : 0), "Only the real deficit remains");
            h.assertTrue(n(plan.tasks(),iron)==ores && n(plan.tasks(),dust)==raw, "Independent upstream rounding");
            replay(h,plan);
            stock.put(ORE,ores);
        }
        h.succeed();
    }
}
