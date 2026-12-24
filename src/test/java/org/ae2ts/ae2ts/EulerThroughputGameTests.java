package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.crafting.CraftingPlan;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.EulerBatchDispatch;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class EulerThroughputGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private static final class Bulk implements EulerBatchDispatch.Receiver {
        IPatternDetails pattern;boolean enabled;long cap=Long.MAX_VALUE,partial=Long.MAX_VALUE,received,offered;int calls;boolean fail;Runnable reenter;
        public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
        public boolean isBusy(){return !enabled;}
        public long capacity(IPatternDetails p){return cap;}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] slots){return false;}
        public long pushCopies(IPatternDetails p,KeyCounter[] slots,long copies){
            calls++;offered=copies;
            if(reenter!=null)reenter.run();
            if(slots.length!=1||slots[0].get(IRON)!=7)throw new IllegalStateException("Not a one-copy template");
            if(fail)throw new IllegalStateException("Test provider accepted ownership then threw");
            long accepted=Math.min(copies,partial);received=Math.addExact(received,accepted);return copies-accepted;
        }
    }
    private record Fixture(AccessPortBlockEntity port,Bulk bulk,KeyCounter stock,KeyCounter returns){}
    private static void ready(GameTestHelper h,long iron,java.util.function.Consumer<Fixture> action){
        var port=EulerTimeArrayGameTests.build(h);
        h.runAtTickTime(90,()->{
            var grid=port.mainNode().getGrid();var stock=new KeyCounter();stock.set(IRON,iron);var returns=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite Euler batch source");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);out.addAll(returns);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource source){long take=Math.min(n,stock.get(key));if(mode==Actionable.MODULATE)stock.remove(key,take);return take;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource source){if(mode==Actionable.MODULATE)returns.add(key,n);return n;}
            }));
            var bulk=new Bulk();bulk.pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(IRON,7)),List.of(new GenericStack(GOLD,2))),h.getLevel());
            grid.getCraftingService().addGlobalCraftingProvider(bulk);
            h.runAfterDelay(4,()->action.accept(new Fixture(port,bulk,stock,returns)));
        });
    }
    private static ExactCraftingPlan exact(Fixture f,long copies){
        return new ExactCraftingPlan(GOLD,ExactCount.of(copies).multiply(2),ExactCount.of(64),
                Map.of(IRON,ExactCount.of(copies).multiply(7)),Map.of(),Map.of(),Map.of(f.bulk.pattern,ExactCount.of(copies)),Map.of(),false);
    }
    @GameTest(template="empty",batch="euler_bulk_exact",timeoutTicks=160)
    public static void exactThreeBillionCopiesOneHandoffAndPersistence(GameTestHelper h){ready(h,21_000_000_000L,f->{
        var grid=f.port.mainNode().getGrid();var pool=f.port.craftingCpu();
        h.assertTrue(pool.submitExact(grid,exact(f,3_000_000_000L),IActionSource.empty()).successful(),"Exact 3 billion admitted");
        var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);f.bulk.enabled=true;job.dispatch(child.cluster.craftingLogic,1);f.bulk.enabled=false;
        h.assertTrue(f.bulk.calls==1&&f.bulk.received==3_000_000_000L&&job.tasks.isEmpty()&&job.inventory.isEmpty(),"21 billion finite inputs handed off arithmetically once");
        h.assertTrue(job.waiting.get(GOLD).compareTo(ExactCount.of(6_000_000_000L))==0,"Exact six billion expected outputs");
        var restored=ExactCpuJob.load(job.save(h.getLevel().registryAccess()),h.getLevel().registryAccess(),h.getLevel());
        h.assertTrue(restored.waiting.get(GOLD).compareTo(job.waiting.get(GOLD))==0&&restored.tasks.isEmpty(),"In-flight batch NBT conserved");
        grid.getStorageService().getInventory().insert(GOLD,6_000_000_000L,Actionable.MODULATE,IActionSource.empty());pool.refresh();
        h.assertTrue(f.returns.get(GOLD)==6_000_000_000L&&pool.tasks().isEmpty()&&f.stock.get(IRON)==0,"Real return completes exact order without duplication");h.succeed();
    });}
    @GameTest(template="empty",batch="euler_bulk_native",timeoutTicks=160)
    public static void nativeThreeBillionCopiesOneHandoff(GameTestHelper h){ready(h,21_000_000_000L,f->{
        var used=new KeyCounter();used.set(IRON,21_000_000_000L);var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        var plan=new CraftingPlan(new GenericStack(GOLD,6_000_000_000L),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.bulk.pattern,3_000_000_000L));
        h.assertTrue(pool.submit(grid,plan,IActionSource.empty(),null).successful(),"Native huge plan admitted");
        var child=pool.tasks().getFirst();f.bulk.enabled=true;
        child.cluster.craftingLogic.executeCrafting(1,(appeng.me.service.CraftingService)grid.getCraftingService(),grid.getEnergyService(),h.getLevel());f.bulk.enabled=false;
        h.assertTrue(f.bulk.calls==1&&f.bulk.received==3_000_000_000L&&child.cluster.craftingLogic.getWaitingFor(GOLD)==6_000_000_000L,"Native executor uses one actual bulk call");
        h.assertTrue(child.operationBudget()==65535,"Native bulk consumes exactly one physical call from shared budget: "+child.operationBudget());
        grid.getStorageService().getInventory().insert(GOLD,6_000_000_000L,Actionable.MODULATE,IActionSource.empty());pool.refresh();
        h.assertTrue(f.returns.get(GOLD)==6_000_000_000L&&pool.tasks().isEmpty(),"Native outputs conserved and order complete");h.succeed();
    });}
    @GameTest(template="empty",batch="euler_bulk_partial",timeoutTicks=160)
    public static void partialCapacityAndAmbiguousOwnershipDoNotRefundTwice(GameTestHelper h){ready(h,7000,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();pool.submitExact(grid,exact(f,1000),IActionSource.empty());
        var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);f.bulk.cap=100;f.bulk.partial=37;f.bulk.enabled=true;
        job.dispatch(child.cluster.craftingLogic,1);
        h.assertTrue(f.bulk.offered==100&&f.bulk.received==37&&job.inventory.get(IRON).compareTo(ExactCount.of(6741))==0
                &&job.tasks.get(f.bulk.pattern).compareTo(ExactCount.of(963))==0&&job.waiting.get(GOLD).compareTo(ExactCount.of(74))==0,"Only accepted copies debit inputs/tasks");
        f.bulk.fail=true;job.dispatch(child.cluster.craftingLogic,1);
        h.assertTrue(job.dispatchFailed&&child.cluster.craftingLogic.isJobSuspended()&&job.inventory.get(IRON).compareTo(ExactCount.of(6041))==0,"Ambiguous external ownership retained, no speculative refund");
        var restored=ExactCpuJob.load(job.save(h.getLevel().registryAccess()),h.getLevel().registryAccess(),h.getLevel());
        h.assertTrue(restored.dispatchFailed,"Failure marker survives NBT");child.cluster.craftingLogic.setJobSuspended(false);job.dispatch(child.cluster.craftingLogic,1);
        h.assertTrue(f.bulk.calls==2,"Unpausing cannot retry ambiguous materials");f.bulk.enabled=false;child.cluster.cancelJob();h.succeed();
    });}
    @GameTest(template="empty",batch="euler_bulk_long",timeoutTicks=160)
    public static void singleMaterialNeverOverflowsLong(GameTestHelper h){ready(h,Long.MAX_VALUE-1,f->{
        long copies=(Long.MAX_VALUE-1)/7;var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        h.assertTrue(pool.submitExact(grid,exact(f,copies),IActionSource.empty()).successful(),"Finite near-long batch admitted");
        var child=pool.tasks().getFirst();var job=ExactCpuJob.get(child.cluster);f.bulk.enabled=true;job.dispatch(child.cluster.craftingLogic,1);f.bulk.enabled=false;
        h.assertTrue(f.bulk.calls==1&&f.bulk.received==copies&&job.waiting.get(GOLD).compareTo(ExactCount.of(copies).multiply(2))==0,"Long-bounded materials and outputs remain exact: calls="+f.bulk.calls+" received="+f.bulk.received+" wanted="+copies+" waiting="+job.waiting);
        child.cluster.cancelJob();h.succeed();
    });}
    @GameTest(template="empty",batch="euler_budget",timeoutTicks=160)
    public static void shared65536BudgetNeverMultipliesAcrossOrders(GameTestHelper h){ready(h,14000,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        for(int i=0;i<2;i++)h.assertTrue(pool.submitExact(grid,exact(f,1000),IActionSource.empty()).successful(),"Concurrent order admitted");
        var first=pool.tasks().get(0);var second=pool.tasks().get(1);
        h.assertTrue(TimeArrayCraftingCpu.EULER_DISPATCH_PER_TICK==65536&&first.operationBudget()==32768&&second.operationBudget()==32768,"Equal shares sum to exact Euler budget");
        first.usedOperations(first.operationBudget());second.usedOperations(second.operationBudget());
        h.assertTrue(first.operationBudget()==0&&second.operationBudget()==0,"Repeated same-tick calls cannot renew allowance");
        h.runAfterDelay(1,()->{
            h.assertTrue(first.operationBudget()+second.operationBudget()==65536,"Next tick renews one shared allowance");
            for(var child:new ArrayList<>(pool.tasks()))child.cluster.cancelJob();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="euler_budget_membership",timeoutTicks=160)
    public static void sameTickPauseCancelAndNewOrderRecalculateLiveShares(GameTestHelper h){ready(h,28000,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        for(int i=0;i<3;i++)h.assertTrue(pool.submitExact(grid,exact(f,1000),IActionSource.empty()).successful(),"Concurrent order admitted");
        var a=pool.tasks().get(0);var b=pool.tasks().get(1);var c=pool.tasks().get(2);
        h.assertTrue(a.operationBudget()+b.operationBudget()+c.operationBudget()==65536,"Remainder distributed across three orders");
        int used=a.operationBudget();a.usedOperations(used);b.cluster.craftingLogic.setJobSuspended(true);
        h.assertTrue(b.operationBudget()==0&&a.operationBudget()+c.operationBudget()<=65536-used,"Pause updates shares immediately without renewing consumed budget");
        b.cluster.craftingLogic.setJobSuspended(false);c.cluster.cancelJob();pool.refresh();
        h.assertTrue(pool.tasks().size()==2&&a.operationBudget()+b.operationBudget()<=65536-used,"Cancel removes child from live sharing");
        h.assertTrue(pool.submitExact(grid,exact(f,1000),IActionSource.empty()).successful(),"New order admitted in same tick");
        int remaining=0;for(var child:pool.tasks())remaining+=child.operationBudget();
        h.assertTrue(remaining<=65536-used,"New child cannot duplicate already consumed shared operations");
        for(var child:new ArrayList<>(pool.tasks()))child.cluster.cancelJob();h.succeed();
    });}
    @GameTest(template="empty",batch="euler_native_partial",timeoutTicks=160)
    public static void nativeRefusalPartialAcceptanceAndReentryConserveInputs(GameTestHelper h){ready(h,7000,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();var used=new KeyCounter();used.set(IRON,7000);
        h.assertTrue(pool.submit(grid,new CraftingPlan(new GenericStack(GOLD,2000),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.bulk.pattern,1000L)),IActionSource.empty(),null).successful(),"Native order admitted");
        var child=pool.tasks().getFirst();var logic=child.cluster.craftingLogic;var service=(appeng.me.service.CraftingService)grid.getCraftingService();
        f.bulk.enabled=true;f.bulk.partial=0;
        f.bulk.reenter=()->{
            h.assertTrue(child.operationBudget()==0,"External callback cannot reenter shared pool");
            logic.executeCrafting(1,service,grid.getEnergyService(),h.getLevel());
        };
        int budget=child.operationBudget();logic.executeCrafting(1,service,grid.getEnergyService(),h.getLevel());
        h.assertTrue(f.bulk.calls==1&&logic.getInventory().list.get(IRON)==7000&&logic.getWaitingFor(GOLD)==0&&child.operationBudget()==budget-1,"Refused call restores all ownership and consumes one physical allowance");
        f.bulk.partial=37;logic.executeCrafting(1,service,grid.getEnergyService(),h.getLevel());f.bulk.enabled=false;
        h.assertTrue(f.bulk.calls==2&&f.bulk.received==37&&logic.getInventory().list.get(IRON)==6741&&logic.getWaitingFor(GOLD)==74&&child.operationBudget()==budget-2,"Partial native acceptance debits exactly 259 iron and waits for 74 gold");
        grid.getStorageService().getInventory().insert(GOLD,74,Actionable.MODULATE,IActionSource.empty());child.cluster.cancelJob();
        h.assertTrue(f.returns.get(IRON)==6741&&f.returns.get(GOLD)==74,"Accepted output and cancellation return conserved materials exactly once");h.succeed();
    });}
}
