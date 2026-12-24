package org.ae2ts.ae2ts;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.world.item.Items;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class PackPlanningRegressionGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT),REDSTONE=AEItemKey.of(Items.REDSTONE),DIAMOND=AEItemKey.of(Items.DIAMOND);
    private static GenericStack s(AEKey key,long amount){return new GenericStack(key,amount);}
    @GameTest(template="empty",timeoutTicks=500) public static void longTransientWithIndependentBatchRounding(GameTestHelper h){
        var materials=List.of(AEItemKey.of(Items.COPPER_INGOT),AEItemKey.of(Items.LAPIS_LAZULI),
                AEItemKey.of(Items.EMERALD),AEItemKey.of(Items.QUARTZ),AEItemKey.of(Items.AMETHYST_SHARD));
        int[] sizes={2,3,5,7,11};var batches=new ArrayList<IPatternDetails>();
        var inputs=new ArrayList<GenericStack>();inputs.add(s(IRON,1));
        for(int i=0;i<sizes.length;i++){
            batches.add(PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    List.of(s(REDSTONE,1)),List.of(s(materials.get(i),sizes[i]))),h.getLevel()));
            inputs.add(s(materials.get(i),1));
        }
        var catalyst=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(inputs,
                List.of(s(DIAMOND,1),s(IRON,1))),h.getLevel());
        var src=new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return k.equals(IRON)?1:k.equals(REDSTONE)?10000:0;}
            public List<IPatternDetails> patterns(AEKey k){int i=materials.indexOf(k);return i>=0?List.of(batches.get(i)):k.equals(DIAMOND)?List.of(catalyst):List.of();}
            public Collection<IPatternDetails> allPatterns(){var all=new ArrayList<IPatternDetails>(batches);all.add(catalyst);return all;}
            public boolean canEmit(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
        var start=System.nanoTime();
        var plan=new ExactCraftingPlanner(src,true).plan(DIAMOND,ExactCount.of(1024),Map.of(catalyst.getDefinition(),ExactCount.of(1024)));
        var held=new HashMap<AEKey,Long>();plan.used().forEach((k,n)->held.put(k,n.asLong().orElseThrow()));
        var cursor=new ExactSchedule.Cursor(plan.schedule());int count=0;
        while(cursor.pattern()!=null){var p=cursor.pattern();h.assertTrue(++count<4000,"Finite witness");
            for(var in:p.getInputs()){var v=in.getPossibleInputs()[0];long n=Math.multiplyExact(v.amount(),in.getMultiplier());
                h.assertTrue(held.getOrDefault(v.what(),0L)>=n,"Every input prefix funded");held.merge(v.what(),-n,Long::sum);}
            for(var out:p.getOutputs())held.merge(out.what(),out.amount(),Long::sum);cursor.dispatched();
        }
        held.merge(DIAMOND,-1024L,Long::sum);
        for(var e:held.entrySet())h.assertTrue(e.getValue()==plan.surplus().getOrDefault(e.getKey(),ExactCount.ZERO).asLong().orElseThrow(),"Independent conservation");
        for(int i=0;i<sizes.length;i++)h.assertTrue(plan.tasks().get(batches.get(i)).asLong().orElseThrow()==(1024+sizes[i]-1)/sizes[i],"Each upstream rounds independently");
        h.assertTrue(plan.missing().isEmpty(),"Enough finite stock");
        System.out.println("LONG_REUSABLE_TRANSIENT ms="+(System.nanoTime()-start)/1000000+" firings="+count);h.succeed();
    }
    @GameTest(template="empty") public static void reusableBranchDrainsCraftedBatchWithoutPerItemLimit(GameTestHelper h){
        var batch=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(REDSTONE,1)),List.of(s(GOLD,1000))),h.getLevel());
        var catalyst=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(IRON,1),s(GOLD,1)),List.of(s(DIAMOND,1),s(IRON,1))),h.getLevel());
        var src=new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return k.equals(IRON)?1:k.equals(REDSTONE)?1:0;}
            public List<IPatternDetails> patterns(AEKey k){return k.equals(GOLD)?List.of(batch):k.equals(DIAMOND)?List.of(catalyst):List.of();}
            public Collection<IPatternDetails> allPatterns(){return List.of(batch,catalyst);}
            public boolean canEmit(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
        for(long requested:new long[]{1000,1001,1000000}){
            var plan=new ExactCraftingPlanner(src,true).plan(DIAMOND,ExactCount.of(requested),Map.of(catalyst.getDefinition(),ExactCount.of(requested)));
            h.assertTrue(plan.tasks().get(catalyst).asLong().orElseThrow()==requested,"All firings retained");
            h.assertTrue(plan.tasks().get(batch).asLong().orElseThrow()==(requested+999)/1000,"Exact upstream rounding");
            h.assertTrue(plan.used().get(IRON).asLong().orElseThrow()==1&&plan.used().get(REDSTONE).asLong().orElseThrow()==1,"One catalyst and finite fuel");
            h.assertTrue(plan.missing().getOrDefault(REDSTONE,ExactCount.ZERO).asLong().orElseThrow()==(requested+999)/1000-1,"Missing fuel remains exact");
            h.assertTrue(plan.surplus().get(IRON).asLong().orElseThrow()==1,"Catalyst preserved");
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void actualGravityAlloyRatiosKeepSeedAndGrowth(GameTestHelper h){
        var recipe=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(IRON,256),s(REDSTONE,256),s(GOLD,64)),List.of(s(GOLD,1024))),h.getLevel());
        var src=new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return k.equals(GOLD)?64:k.equals(IRON)||k.equals(REDSTONE)?1000000000:0;}
            public List<IPatternDetails> patterns(AEKey k){return k.equals(GOLD)?List.of(recipe):List.of();}
            public Collection<IPatternDetails> allPatterns(){return List.of(recipe);}
            public boolean canEmit(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
        for(long requested:new long[]{1024,1000000,1000000000}){
            var plan=new ExactCraftingPlanner(src,true).plan(GOLD,ExactCount.of(requested));
            long batches=(requested+959)/960;
            h.assertTrue(plan.tasks().get(recipe).asLong().orElseThrow()==batches,"Net growth960 per actual encoded ratio");
            h.assertTrue(plan.used().get(GOLD).asLong().orElseThrow()==64,"Real64 seed only");
            h.assertTrue(plan.used().get(IRON).asLong().orElseThrow()==batches*256,"Iron consumed exactly");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=500) public static void periodicBatchScheduleIndependentlyReplaysAllPrefixes(GameTestHelper h){
        var batch=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(IRON,2)),List.of(s(REDSTONE,1024))),h.getLevel());
        var growth=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(s(REDSTONE,256),s(GOLD,64)),List.of(s(GOLD,1024))),h.getLevel());
        for(long fuel:new long[]{2,2000}){
            var src=new ExactCraftingPlanner.Source(){
                public long available(AEKey k){return k.equals(GOLD)?64:k.equals(IRON)?fuel:0;}
                public List<IPatternDetails> patterns(AEKey k){return k.equals(REDSTONE)?List.of(batch):k.equals(GOLD)?List.of(growth):List.of();}
                public boolean canEmit(AEKey k){return false;}
                public net.minecraft.world.level.Level level(){return h.getLevel();}
            };
            var plan=new ExactCraftingPlanner(src,true).plan(GOLD,ExactCount.of(1000000));
            var held=new HashMap<AEKey,Long>();plan.used().forEach((k,n)->held.put(k,n.asLong().orElseThrow()));
            plan.missing().forEach((k,n)->held.merge(k,n.asLong().orElseThrow(),Long::sum));
            var cursor=new ExactSchedule.Cursor(plan.schedule());int count=0;
            while(cursor.pattern()!=null){var p=cursor.pattern();h.assertTrue(++count<3000,"Compressed witness replay bound");
                for(var in:p.getInputs()){var s=in.getPossibleInputs()[0];long n=Math.multiplyExact(s.amount(),in.getMultiplier());h.assertTrue(held.getOrDefault(s.what(),0L)>=n,"Every physical input prefix is funded");held.merge(s.what(),-n,Long::sum);}
                for(var out:p.getOutputs())held.merge(out.what(),out.amount(),Long::sum);cursor.dispatched();
            }
            held.merge(GOLD,-1000000L,Long::sum);
            for(var key:List.of(IRON,REDSTONE,GOLD))h.assertTrue(held.getOrDefault(key,0L)==plan.surplus().getOrDefault(key,ExactCount.ZERO).asLong().orElseThrow(),"Final independent conservation");
            h.assertTrue(plan.missing().getOrDefault(IRON,ExactCount.ZERO).asLong().orElseThrow()==Math.max(0,522-fuel),"Finite fuel boundary is exact");
        }h.succeed();
    }
}
