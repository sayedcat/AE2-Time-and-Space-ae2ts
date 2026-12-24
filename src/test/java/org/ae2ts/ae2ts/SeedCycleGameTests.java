package org.ae2ts.ae2ts;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.world.item.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SeedCycleGameTests {
    private static AEKey key(Item i){return AEItemKey.of(i);}
    private static GenericStack s(Item i,long n){return new GenericStack(key(i),n);}
    @GameTest(template="empty",timeoutTicks=500) public static void certusCycle1024RoundsKeepsOneSeedAndOneWitness(GameTestHelper h){
        var crystal=AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL);
        var dust=AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_DUST);
        var charged=AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED);
        var water=AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER);
        var grind=p(h,List.of(new GenericStack(crystal,1)),List.of(new GenericStack(dust,1)));
        var charge=p(h,List.of(new GenericStack(crystal,1)),List.of(new GenericStack(charged,1)));
        var grow=p(h,List.of(new GenericStack(charged,1),new GenericStack(dust,1),new GenericStack(water,1000)),List.of(new GenericStack(crystal,3)));
        var ps=List.of(grind,charge,grow);
        for(boolean time:List.of(false,true))for(long rounds:new long[]{1,1024,1000000000L}){
            var source=new ExactCraftingPlanner.Source(){
                public long available(AEKey k){return k.equals(crystal)?2:k.equals(water)?rounds*1000:0;}
                public List<IPatternDetails> patterns(AEKey k){return ps.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
                public boolean canEmit(AEKey k){return false;}
                public net.minecraft.world.level.Level level(){return h.getLevel();}
            };
            var result=new ExactCraftingPlanner(source,time).plan(crystal,ExactCount.of(rounds));
            h.assertTrue(!result.simulation()&&result.used().get(crystal).asLong().orElseThrow()==2,"Two startup crystals reserved once");
            h.assertTrue(result.used().get(water).asLong().orElseThrow()==rounds*1000,"Water scales by rounds");
            h.assertTrue(result.surplus().get(crystal).asLong().orElseThrow()==2,"Original seed remains");
            for(var recipe:ps)h.assertTrue(result.tasks().get(recipe).asLong().orElseThrow()==rounds,"Exact whole-order task count");
            if(rounds>1){
                h.assertTrue(result.schedule().size()==1,"Single compressed loop");
                var loop=result.schedule().getFirst();
                h.assertTrue(loop.pattern()==null&&loop.count().asLong().orElseThrow()==rounds&&loop.body().size()==3,"One round times full repeat count");
            }
            if(rounds<=1024)replay(h,result);
        }
        h.succeed();
    }
    @GameTest(template="empty") public static void compressedLoopDoesNotRepeatBootstrapOrHideShortFuel(GameTestHelper h){
        var bootstrap=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.DIAMOND,1)));
        var copy=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,2)));
        var result=plan(h,List.of(bootstrap,copy),Map.of(key(Items.IRON_INGOT),1L,key(Items.REDSTONE),1024L),Items.DIAMOND,1024,true);
        replay(h,result);
        h.assertTrue(result.tasks().get(bootstrap).asLong().orElseThrow()==1,"Bootstrap recipe executes once");
        h.assertTrue(result.used().get(key(Items.IRON_INGOT)).asLong().orElseThrow()==1,"Bootstrap material paid once");
        h.assertTrue(result.schedule().size()==2&&result.schedule().getFirst().pattern().equals(bootstrap),"Bootstrap outside repeat");
        var loop=result.schedule().getLast();h.assertTrue(loop.pattern()==null&&loop.count().asLong().orElseThrow()==1024,"Full repeated cycle count");
        var shortFuel=plan(h,List.of(copy),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),1023L),Items.DIAMOND,1024,true);
        h.assertTrue(shortFuel.simulation()&&shortFuel.missing().get(key(Items.REDSTONE)).asLong().orElseThrow()==1,"One missing fuel remains missing");
        var noSeed=plan(h,List.of(copy),Map.of(key(Items.REDSTONE),1024L),Items.DIAMOND,1024,true);
        h.assertTrue(noSeed.simulation()&&noSeed.missing().get(key(Items.DIAMOND)).asLong().orElseThrow()==1,"One missing startup seed remains missing");h.succeed();
    }
    private static IPatternDetails p(GameTestHelper h,List<GenericStack> in,List<GenericStack> out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,out),h.getLevel());}
    private static ExactCraftingPlan plan(GameTestHelper h,List<IPatternDetails> ps,Map<AEKey,Long> stock,Item output,long n,boolean time){
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return stock.getOrDefault(k,0L);}
            public List<IPatternDetails> patterns(AEKey k){return ps.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
            public boolean canEmit(AEKey k){return false;}
            public boolean infinite(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        },time).plan(key(output),ExactCount.of(n));
    }
    /** Independently replay each physical invocation and verify input prefixes plus final conservation. */
    private static void replay(GameTestHelper h,ExactCraftingPlan plan){
        h.assertTrue(!plan.simulation(),"Complete cycle plan");var stock=new HashMap<AEKey,Long>();plan.used().forEach((k,n)->stock.put(k,n.asLong().orElseThrow()));
        var cursor=new ExactSchedule.Cursor(plan.schedule());var counts=new HashMap<IPatternDetails,Long>();int steps=0;
        while(cursor.pattern()!=null){
            h.assertTrue(++steps<10000,"Bounded replay");var p=cursor.pattern();
            for(var in:p.getInputs()){var s=in.getPossibleInputs()[0];long n=s.amount()*in.getMultiplier();long held=stock.getOrDefault(s.what(),0L);h.assertTrue(held>=n,"Executable prefix: "+s.what());stock.put(s.what(),held-n);}
            for(var s:p.getOutputs())stock.merge(s.what(),s.amount(),Long::sum);
            counts.merge(p,1L,Long::sum);cursor.dispatched();
            if(steps%3==0)cursor=ExactSchedule.Cursor.load(cursor.save(h.getLevel().registryAccess()),h.getLevel().registryAccess(),h.getLevel());
        }
        plan.tasks().forEach((p,n)->h.assertTrue(counts.getOrDefault(p,0L)==n.asLong().orElseThrow(),"Every task is scheduled"));
        stock.merge(plan.output(),-plan.amount().asLong().orElseThrow(),Long::sum);
        var keys=new HashSet<>(stock.keySet());keys.addAll(plan.surplus().keySet());
        for(var k:keys)h.assertTrue(stock.getOrDefault(k,0L)==plan.surplus().getOrDefault(k,ExactCount.ZERO).asLong().orElseThrow(),"Exact final surplus");
    }
    @GameTest(template="empty") public static void seededAmplificationAndMissingSeed(GameTestHelper h){
        var copy=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,7)),List.of(s(Items.DIAMOND,2)));
        for(boolean time:List.of(false,true)){
            var result=plan(h,List.of(copy),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),448L),Items.DIAMOND,64,time);
            replay(h,result);h.assertTrue(result.tasks().get(copy).asLong().orElseThrow()==64,"Root requests new items; initial seed remains as surplus");
            h.assertTrue(result.used().get(key(Items.DIAMOND)).asLong().orElseThrow()==1,"One physical seed");
            var none=plan(h,List.of(copy),Map.of(key(Items.REDSTONE),448L),Items.DIAMOND,64,time);
            h.assertTrue(none.simulation()&&none.missing().get(key(Items.DIAMOND)).asLong().orElseThrow()==1,"Missing one startup seed, not all copies");
            var fuel=plan(h,List.of(copy),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),447L),Items.DIAMOND,64,time);
            h.assertTrue(fuel.simulation()&&fuel.missing().get(key(Items.REDSTONE)).asLong().orElseThrow()==1,"Finite fuel exact shortage");
        }h.succeed();
    }
    @GameTest(template="empty") public static void multiRecipeRingAndCraftableSeed(GameTestHelper h){
        var a=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.EMERALD,1)));
        var b=p(h,List.of(s(Items.EMERALD,1)),List.of(s(Items.DIAMOND,2)));
        var bootstrap=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.DIAMOND,1)));
        var product=p(h,List.of(s(Items.DIAMOND,64)),List.of(s(Items.GOLD_INGOT,1)));
        for(boolean time:List.of(false,true)){
            replay(h,plan(h,List.of(a,b),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),64L),Items.DIAMOND,64,time));
            replay(h,plan(h,List.of(a,b),Map.of(key(Items.EMERALD),1L,key(Items.REDSTONE),64L),Items.DIAMOND,64,time));
            replay(h,plan(h,List.of(a,b,bootstrap,product),Map.of(key(Items.IRON_INGOT),1L,key(Items.REDSTONE),63L),Items.GOLD_INGOT,1,time));
            var noSeed=plan(h,List.of(a,b),Map.of(key(Items.REDSTONE),64L),Items.DIAMOND,64,time);
            h.assertTrue(noSeed.simulation(),"An empty ring cannot bootstrap itself");
        }h.succeed();
    }
    @GameTest(template="empty") public static void stockedIntermediateAndSharedCatalystRemainExact(GameTestHelper h){
        var copy=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,2)));
        var root=p(h,List.of(s(Items.DIAMOND,31)),List.of(s(Items.GOLD_INGOT,1)));
        var stocked=plan(h,List.of(copy,root),Map.of(key(Items.DIAMOND),20L,key(Items.REDSTONE),11L),Items.GOLD_INGOT,1,false);
        replay(h,stocked);h.assertTrue(stocked.tasks().get(copy).asLong().orElseThrow()==11,"Existing intermediate stock reduces net amplification");
        var fuel=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.REDSTONE,1),s(Items.IRON_INGOT,1)));
        var consumer=p(h,List.of(s(Items.REDSTONE,1),s(Items.IRON_INGOT,1)),List.of(s(Items.GOLD_INGOT,1),s(Items.IRON_INGOT,1)));
        var reusable=plan(h,List.of(fuel,consumer),Map.of(key(Items.IRON_INGOT),1L),Items.GOLD_INGOT,200,false);
        h.assertTrue(!reusable.simulation()&&reusable.used().get(key(Items.IRON_INGOT)).asLong().orElseThrow()==1,"Shared catalyst doesn't require 128 transient copies");h.succeed();
    }
    @GameTest(template="empty") public static void competingFinalAndCycleConsumptionPreserveOrder(GameTestHelper h){
        var copy=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,2)));
        var root=p(h,List.of(s(Items.DIAMOND,31),s(Items.IRON_INGOT,1)),List.of(s(Items.GOLD_INGOT,1)));
        var result=plan(h,List.of(copy,root),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),30L,key(Items.IRON_INGOT),1L),Items.GOLD_INGOT,1,false);
        replay(h,result);h.assertTrue(result.tasks().get(copy).asLong().orElseThrow()==30,"Net growth accounts for the seed consumed by the parent");h.succeed();
    }
    @GameTest(template="empty") public static void hugeAmplificationStaysCompressed(GameTestHelper h){
        var copy=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,2)));
        var result=plan(h,List.of(copy),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),Long.MAX_VALUE),Items.DIAMOND,3_000_000_000L,false);
        h.assertTrue(!result.simulation()&&result.schedule().size()<10,"Billions of invocations have a compact witness");
        h.assertTrue(result.used().get(key(Items.REDSTONE)).asLong().orElseThrow()==3_000_000_000L,"Finite long-max stock is charged");
        h.assertTrue(!ExactPlanBridge.compatible(result),"Native early-final-output route is blocked");h.succeed();
    }
    @GameTest(template="empty") public static void nongrowingRingCannotInventMaterial(GameTestHelper h){
        var a=p(h,List.of(s(Items.DIAMOND,1)),List.of(s(Items.EMERALD,1)));
        var b=p(h,List.of(s(Items.EMERALD,1)),List.of(s(Items.DIAMOND,1)));
        for(boolean time:List.of(false,true)){
            try{var result=plan(h,List.of(a,b),Map.of(key(Items.DIAMOND),1L),Items.DIAMOND,10,time);h.assertTrue(result.simulation(),"Neutral conversion ring cannot amplify");}
            catch(IllegalArgumentException unsupported){h.assertTrue(!(unsupported instanceof ExactCraftingPlanner.BudgetExceeded),"Small neutral ring terminates without exhausting budget");}
        }h.succeed();
    }
    @GameTest(template="empty") public static void unequalFiringCountsAndThreeRecipeRing(GameTestHelper h){
        var a=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.EMERALD,2)));
        var b=p(h,List.of(s(Items.EMERALD,3)),List.of(s(Items.DIAMOND,2)));
        for(boolean time:List.of(false,true)){
            var result=plan(h,List.of(a,b),Map.of(key(Items.DIAMOND),3L,key(Items.REDSTONE),30L),Items.DIAMOND,10,time);
            replay(h,result);h.assertTrue(result.tasks().get(a).asLong().orElseThrow()==30&&result.tasks().get(b).asLong().orElseThrow()==20,"Three-to-two firing ratio");
            var c=p(h,List.of(s(Items.EMERALD,1)),List.of(s(Items.IRON_INGOT,1)));
            var d=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.DIAMOND,1)));
            replay(h,plan(h,List.of(a,c,d),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),10L),Items.DIAMOND,10,time));
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=500) public static void realCpuRetainsSeedReloadsAndCompletes(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,appeng.core.definitions.AEBlocks.CRAFTING_STORAGE_64K.block());
        h.runAtTickTime(70,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(2,1,1));
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(3,1,1));
            var grid=host.getActionableNode().getGrid();
            if(block.getActionableNode().getGrid()!=grid)appeng.api.networking.GridHelper.createConnection(block.getActionableNode(),host.getActionableNode());
            var cpu=block.getCluster();h.assertTrue(cpu!=null,"Native CPU");
            var a=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.EMERALD,1)));
            var b=p(h,List.of(s(Items.EMERALD,1)),List.of(s(Items.DIAMOND,2)));
            var stock=new KeyCounter();stock.add(key(Items.DIAMOND),1);stock.add(key(Items.REDSTONE),8);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Seed test");}
                public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(mode==appeng.api.config.Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long v=Math.min(stock.get(k),n);if(mode==appeng.api.config.Actionable.MODULATE)stock.remove(k,v);return v;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            int[] pushes={0};boolean[] restored={false};
            grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(a,b);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] slots){
                    h.assertTrue(p.equals(pushes[0]%2==0?a:b),"Physical recipe order follows executable witness");pushes[0]++;
                    h.runAfterDelay(2,()->{
                        if(!restored[0]&&pushes[0]>=3){var tag=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(tag,h.getLevel().registryAccess());cpu.readFromNBT(tag,h.getLevel().registryAccess());restored[0]=true;}
                        for(var out:p.getOutputs())grid.getStorageService().getInventory().insert(out.what(),out.amount(),appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                    });return true;
                }
            });
            h.runAfterDelay(5,()->{
                var result=plan(h,List.of(a,b),Map.of(key(Items.DIAMOND),1L,key(Items.REDSTONE),8L),Items.DIAMOND,8,false);
                var submitted=ExactCpuJob.submit(cpu,grid,result,appeng.api.networking.security.IActionSource.empty());
                h.assertTrue(submitted.successful(),"Ordered cycle submitted");
                h.runAfterDelay(150,()->{
                    h.assertTrue(pushes[0]==16&&restored[0],"Eight full rings execute across reload");
                    h.assertTrue(!cpu.isBusy(),"CPU finishes after all ring tasks and returns");
                    h.assertTrue(stock.get(key(Items.DIAMOND))==9&&stock.get(key(Items.REDSTONE))==0&&stock.get(key(Items.EMERALD))==0,"Eight new products plus seed, no duplication or loss");h.succeed();
                });
            });
        });
    }
}
