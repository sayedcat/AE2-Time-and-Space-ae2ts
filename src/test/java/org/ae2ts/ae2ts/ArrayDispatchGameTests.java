package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.crafting.CraftingPlan;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.mixin.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class ArrayDispatchGameTests {
    private static final AEItemKey IN=AEItemKey.of(Items.IRON_INGOT),OUT=AEItemKey.of(Items.GOLD_INGOT);
    @GameTest(template="empty",batch="array_dispatch_tail",timeoutTicks=230)
    public static void nativeTailAfterSeventyBlockedPatternsGetsTurn(GameTestHelper h){
        var port=EulerTimeArrayGameTests.build(h);var enabled=new boolean[1];var target=new IPatternDetails[1];var calls=new int[1];
        var patterns=new ArrayList<IPatternDetails>();
        for(int i=1;i<=70;i++)patterns.add(PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IN,i)),List.of(new GenericStack(OUT,i))),h.getLevel()));
        h.runAtTickTime(90,()->{
            var grid=port.mainNode().getGrid();var stock=new KeyCounter();stock.set(IN,2485);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Tail finite stock");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
            }));
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return patterns;}
                public boolean isBusy(){return !enabled[0];}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){if(!p.equals(target[0]))return false;calls[0]++;return true;}
            });
            h.runAfterDelay(5,()->{
                var used=new KeyCounter();used.set(IN,2485);var times=new LinkedHashMap<IPatternDetails,Long>();patterns.forEach(p->times.put(p,1L));
                h.assertTrue(port.craftingCpu().submit(grid,new CraftingPlan(new GenericStack(OUT,2485),64,false,false,used,new KeyCounter(),new KeyCounter(),times),IActionSource.empty(),null).successful(),"Seventy-pattern native task admitted");
                var cpu=port.craftingCpu().tasks().getLast().cluster;var data=(ExecutingCraftingJobAccessor)((CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
                target[0]=new ArrayList<>(data.ae2ts$getTasks().keySet()).getLast();enabled[0]=true;
                h.succeedWhen(()->{
                    h.assertTrue(calls[0]==1&&cpu.craftingLogic.getWaitingFor(OUT)==target[0].getPrimaryOutput().amount(),"Last native task dispatches once despite 69 refusing predecessors: calls="+calls[0]+" waiting="+cpu.craftingLogic.getWaitingFor(OUT)+" target="+target[0].getPrimaryOutput().amount());
                    cpu.cancelJob();h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",batch="array_dispatch_slice",timeoutTicks=230)
    public static void slowNativeHandoffStopsSameTickAndResumesNextTick(GameTestHelper h){
        var port=EulerTimeArrayGameTests.build(h);var enabled=new boolean[1];var calls=new int[1];var perTick=new HashMap<Integer,Integer>();
        var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IN,1)),List.of(new GenericStack(OUT,1))),h.getLevel());
        h.runAtTickTime(90,()->{
            var grid=port.mainNode().getGrid();var stock=new KeyCounter();stock.set(IN,2000);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Slow finite stock");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
            }));
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
                public boolean isBusy(){return !enabled[0];}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){long end=System.nanoTime()+3_000_000;while(System.nanoTime()<end)Thread.onSpinWait();calls[0]++;perTick.merge(h.getLevel().getServer().getTickCount(),1,Integer::sum);return true;}
            });
            h.runAfterDelay(5,()->{
                var used=new KeyCounter();used.set(IN,1000);
                h.assertTrue(port.craftingCpu().submit(grid,new CraftingPlan(new GenericStack(OUT,1000),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1000L)),IActionSource.empty(),null).successful(),"Slow finite job admitted");
                var cpu=port.craftingCpu().tasks().getLast().cluster;
                h.assertTrue(port.craftingCpu().submit(grid,new CraftingPlan(new GenericStack(OUT,1000),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1000L)),IActionSource.empty(),null).successful(),"Second slow finite job admitted");
                var second=port.craftingCpu().tasks().getLast().cluster;enabled[0]=true;
                h.runAfterDelay(8,()->{
                    h.assertTrue(calls[0]>0&&perTick.values().stream().allMatch(n->n==1),"Slow receiver performs at most one indivisible handoff per server tick: "+perTick);int before=calls[0];
                    for(int i=0;i<5;i++)cpu.craftingLogic.executeCrafting(65536,(appeng.me.service.CraftingService)grid.getCraftingService(),grid.getEnergyService(),h.getLevel());
                    h.assertTrue(calls[0]<=before+1,"Repeated calls cannot reset shared elapsed time");int after=calls[0];
                    h.runAfterDelay(8,()->{h.assertTrue(calls[0]>after&&perTick.values().stream().allMatch(n->n==1),"Following ticks resume without a burst: "+perTick);h.assertTrue(cpu.craftingLogic.getWaitingFor(OUT)>0&&second.craftingLogic.getWaitingFor(OUT)>0,"Both native orders receive a turn despite slow indivisible callbacks: first="+cpu.craftingLogic.getWaitingFor(OUT)+" second="+second.craftingLogic.getWaitingFor(OUT));cpu.cancelJob();second.cancelJob();h.succeed();});
                });
            });
        });
    }
}
