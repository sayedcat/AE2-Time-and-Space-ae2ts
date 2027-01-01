package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeCycleEntryGameTests {
    private static final AEKey CRYSTAL=AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL.asItem()),
            CHARGED=AEItemKey.of(AEItems.CERTUS_QUARTZ_CRYSTAL_CHARGED.asItem()),
            DUST=AEItemKey.of(AEItems.CERTUS_QUARTZ_DUST.asItem()),WATER=AEFluidKey.of(Fluids.WATER);
    private static GenericStack s(AEKey key,long n){return new GenericStack(key,n);}
    private static IPatternDetails p(GameTestHelper h,List<GenericStack> in,List<GenericStack> out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,out),h.getLevel());}
    @GameTest(template="empty") public static void video163746StockedCrystalBootstrap(GameTestHelper h){
        for(boolean chargedGrind:List.of(false,true)){
            var grind=p(h,List.of(s(chargedGrind?CHARGED:CRYSTAL,1)),List.of(s(DUST,1)));
            var charge=p(h,List.of(s(CRYSTAL,64),s(WATER,1000)),List.of(s(CHARGED,64)));
            var grow=p(h,List.of(s(CHARGED,16),s(DUST,16),s(WATER,500)),List.of(s(CRYSTAL,64)));
            var patterns=List.of(grind,charge,grow);
            for(boolean time:List.of(false,true))for(var target:List.of(DUST,CRYSTAL,CHARGED)){
                var result=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                    public long available(AEKey k){return k.equals(CRYSTAL)?64:k.equals(WATER)?100000:0;}
                    public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
                    public boolean canEmit(AEKey k){return false;}
                    public net.minecraft.world.level.Level level(){return h.getLevel();}
                },time).plan(target,ExactCount.ONE);
                System.out.println("VIDEO_163746 chargedGrind="+chargedGrind+" time="+time+" target="+target+" missing="+result.missing());
                if(chargedGrind||target!=CRYSTAL)h.assertTrue(!result.simulation(),"Stocked bootstrap route must complete: "+target+" "+result.missing());
            }
        }h.succeed();
    }
    @GameTest(template="empty") public static void video163746ChargedOnlyNeedsPhysicalSeed(GameTestHelper h){
        var grind=p(h,List.of(s(CRYSTAL,1)),List.of(s(DUST,1)));
        var charge=p(h,List.of(s(CRYSTAL,64),s(WATER,1000)),List.of(s(CHARGED,64)));
        var grow=p(h,List.of(s(CHARGED,16),s(DUST,16),s(WATER,500)),List.of(s(CRYSTAL,64)));
        var patterns=List.of(grind,charge,grow);
        for(boolean time:List.of(false,true))for(int seed:new int[]{0,15,16})for(var target:List.of(DUST,CRYSTAL,CHARGED)){
            var result=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                public long available(AEKey k){return k.equals(CHARGED)?64:k.equals(CRYSTAL)?seed:k.equals(WATER)?100000:0;}
                public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
                public boolean canEmit(AEKey k){return false;}
                public net.minecraft.world.level.Level level(){return h.getLevel();}
            },time).plan(target,ExactCount.ONE);
            System.out.println("VIDEO_163746_REAL seed="+seed+" time="+time+" target="+target+" missing="+result.missing().entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList());
            if(seed==0)h.assertTrue(result.simulation(),"Charged crystals alone cannot fire grind, charge or grow");
            if(seed>=16)h.assertTrue(!result.simulation(),"16 normal crystals seed the dust/growth branch");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20000) public static void ordinaryTimeEntryCrafts1000CertusDust(GameTestHelper h){run(h,false,false,false);}
    @GameTest(template="empty",timeoutTicks=20000) public static void arrayTimeEntryCrafts1000CertusDust(GameTestHelper h){run(h,true,false,false);}
    @GameTest(template="empty",timeoutTicks=20000) public static void machineRequesterReceivesFinalDustAfterSeedWork(GameTestHelper h){run(h,false,true,false);}
    @GameTest(template="empty",timeoutTicks=20000) public static void partialRequesterReturnsRemainderAndSeed(GameTestHelper h){run(h,false,true,true);}
    @GameTest(template="empty",timeoutTicks=20000) public static void videoOneChargedExecutesOnOrdinaryCpu(GameTestHelper h){run(h,false,false,false,true);}
    @GameTest(template="empty",timeoutTicks=20000) public static void videoOneChargedExecutesOnArray(GameTestHelper h){run(h,true,false,false,true);}
    @GameTest(template="empty") public static void videoChargedOrderUsesStockedChargeBeforeCycle(GameTestHelper h){
        var grind=p(h,List.of(s(CRYSTAL,1)),List.of(s(DUST,1)));
        var charge=p(h,List.of(s(CRYSTAL,64),s(WATER,1000)),List.of(s(CHARGED,64)));
        var grow=p(h,List.of(s(CHARGED,16),s(DUST,16),s(WATER,500)),List.of(s(CRYSTAL,64)));
        var patterns=List.of(grind,charge,grow);
        for(boolean time:List.of(false,true))for(long target:new long[]{1,64,1000}){
            var result=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                public long available(AEKey k){return k.equals(CRYSTAL)?64:k.equals(WATER)?100000:0;}
                public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
                public boolean canEmit(AEKey k){return false;}
                public net.minecraft.world.level.Level level(){return h.getLevel();}
            },time).plan(CHARGED,ExactCount.of(target));
            if(target<=64){
                h.assertTrue(!result.simulation()&&result.tasks().size()==1&&result.tasks().get(charge).asLong().orElseThrow()==1,"64 stored crystals charge directly; no invented charged seed shortage");
                h.assertTrue(result.used().get(CRYSTAL).asLong().orElseThrow()==64&&result.used().get(WATER).asLong().orElseThrow()==1000,"Direct recipe costs only one charge batch");
                h.assertTrue(result.schedule().isEmpty()&&ExactPlanBridge.compatible(result),"A stocked noncyclic execution retains native path");
            }else h.assertTrue(result.simulation(),"64 crystals alone cannot both start a 64-crystal charge and produce growth dust");
            System.out.println("VIDEO_CHARGED_ORDER target="+target+" time="+time+" missing="+result.missing().entrySet().stream().map(e->e.getKey()+"="+e.getValue().display()).toList());
        }h.succeed();
    }
    private static void run(GameTestHelper h,boolean array,boolean machine,boolean partial){
        run(h,array,machine,partial,false);
    }
    private static void run(GameTestHelper h,boolean array,boolean machine,boolean partial,boolean direct){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(direct?440:180,100,direct?440:180));
        var target=direct?CHARGED:DUST;long orderedAmount=direct?1:1000;
        if(array){
            var state=AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState()
                    .setValue(AccessPortBlock.FACING,net.minecraft.core.Direction.UP);
            var chunks=new HashSet<net.minecraft.world.level.ChunkPos>();
            for(var cell:RecursiveTimeEntropyBlueprint.cells(state)){
                var chunk=new net.minecraft.world.level.ChunkPos(origin.offset(cell.offset()));
                if(chunks.add(chunk)){level.setChunkForced(chunk.x,chunk.z,true);level.getChunk(chunk.x,chunk.z);}
            }
            level.setBlock(origin,state,2);
            for(var cell:RecursiveTimeEntropyBlueprint.cells(state))
                level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
            var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
            var center=RecursiveTimeEntropyBlueprint.rear(port);
            level.setBlock(center,TimeCoreRegistration.REVERSAL.block().get().defaultBlockState(),3);
            port.modules.setItem(0,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.MEMORY.item().get(),12));
            port.modules.setItem(1,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.PARALLEL.item().get(),10));
            port.modules.setItem(3,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),50));
            port.setSwitchedOn(true);
            level.setBlock(center.below(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        }else{
            h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INTERFACE.block());h.setBlock(3,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
            h.setBlock(1,2,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        }
        h.runAtTickTime(100,()->{
            var host=array?(appeng.api.networking.security.IActionHost)level.getBlockEntity(origin)
                    :(appeng.api.networking.security.IActionHost)h.getBlockEntity(new BlockPos(2,1,1));
            var grid=host.getActionableNode().getGrid();
            ICraftingCPU cpu;
            if(array){var port=(AccessPortBlockEntity)host;port.refreshCubeAnimation();port.craftingCpu().refresh();h.assertTrue(TimeArrayCraftingCpu.presentOn(grid),"Online actual time array");cpu=port.craftingCpu().cluster;}
            else {var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));if(block.getActionableNode().getGrid()!=grid)appeng.api.networking.GridHelper.createConnection(block.getActionableNode(),host.getActionableNode());cpu=block.getCluster();}
            // Actual AAE 1.6.11 reaction quantities, plus a crystal -> dust processing pattern.
            // Providers below emulate physical completion; no AAE machine execution is claimed.
            var grind=p(h,List.of(s(CRYSTAL,1)),List.of(s(DUST,1)));
            var charge=p(h,List.of(s(CRYSTAL,64),s(WATER,1000)),List.of(s(CHARGED,64)));
            var grow=p(h,List.of(s(CHARGED,16),s(DUST,16),s(WATER,500)),List.of(s(CRYSTAL,64)));
            var patterns=List.of(grind,charge,grow);var stock=new KeyCounter();stock.add(CRYSTAL,direct?64:256);stock.add(DUST,direct?0:64);stock.add(WATER,100000);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Certus cycle fixture");}
                public long insert(AEKey k,long n,Actionable a,IActionSource src){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource src){long v=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,v);return v;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            var invoked=new HashMap<IPatternDetails,Long>();
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return patterns;}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] inputs){
                    var supplied=new KeyCounter();for(var slot:inputs)supplied.addAll(slot);
                    for(var in:p.getInputs()){var t=in.getPossibleInputs()[0];h.assertTrue(supplied.get(t.what())>=t.amount()*in.getMultiplier(),"Actual dispatch includes physical input");}
                    invoked.merge(p,1L,Long::sum);
                    h.runAfterDelay(1,()->{for(var out:p.getOutputs())grid.getStorageService().getInventory().insert(out.what(),out.amount(),Actionable.MODULATE,IActionSource.empty());});return true;
                }
            });
            h.runAfterDelay(5,()->{
                var src=IActionSource.ofMachine(host);
                var future=array?grid.getCraftingService().beginCraftingCalculation(level,()->src,target,orderedAmount,CalculationStrategy.REPORT_MISSING_ITEMS)
                        :TimePlanning.submit(grid,src,level,target,orderedAmount,CalculationStrategy.REPORT_MISSING_ITEMS,()->{throw new AssertionError("Cycle must not fallback");});
                await(h,future,()->{
                    try{
                        var time=(TimePlan)future.get();h.assertTrue(time.ordered()!=direct&&!time.simulation()&&time.finalOutput().amount()==orderedAmount,"Ordinary entry selects stocked route or ordered cycle: ordered="+time.ordered()+", missing="+time.exact().missing());
                        h.assertTrue(stock.get(CRYSTAL)==(direct?64:256)&&stock.get(DUST)==(direct?0:64),"Planning never extracts stock");
                        var summary=appeng.menu.me.crafting.CraftingPlanSummary.fromJob(grid,src,time);h.assertTrue(summary instanceof ExactPlanSummary e&&e.timePlanning(),"Normal confirmation keeps time marker");
                        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                        try{summary.write(buffer);h.assertTrue(appeng.menu.me.crafting.CraftingPlanSummary.read(buffer) instanceof ExactPlanSummary,"Actual confirmation codec accepts cycle");}finally{buffer.release();}
                        long[] received={0};Set<ICraftingLink> links=new HashSet<>();
                        ICraftingRequester requester=machine?new ICraftingRequester(){
                            public appeng.api.networking.IGridNode getActionableNode(){return host.getActionableNode();}
                            public com.google.common.collect.ImmutableSet<ICraftingLink> getRequestedJobs(){return com.google.common.collect.ImmutableSet.copyOf(links);}
                            public long insertCraftedItems(ICraftingLink link,AEKey what,long n,Actionable a){h.assertTrue(what.equals(DUST),"Requester receives target only");long v=Math.min(n,(partial?400:1000)-received[0]);if(a==Actionable.MODULATE)received[0]+=v;return v;}
                            public void jobStateChange(ICraftingLink link){}
                        }:null;
                        var submitted=grid.getCraftingService().submitJob(time,requester,cpu,true,src);
                        h.assertTrue(submitted.successful(),"Normal CraftingService accepts ordered TimePlan: "+submitted.errorCode());if(machine){h.assertTrue(submitted.link()!=null&&!submitted.link().isStandalone(),"Machine requester link retained");links.add(submitted.link());}
                        pollDone(h,grid,time,stock,invoked,received,machine?submitted.link():null,0,direct);
                    }catch(Exception e){throw new RuntimeException(e);}
                },0);
            });
        });
    }
    private static void await(GameTestHelper h,java.util.concurrent.Future<?> f,Runnable done,int ticks){h.runAfterDelay(1,()->{if(f.isDone()){done.run();return;}h.assertTrue(ticks<5000,"Async plan terminates");try{Thread.sleep(2);}catch(InterruptedException e){throw new RuntimeException(e);}await(h,f,done,ticks+1);});}
    private static void pollDone(GameTestHelper h,appeng.api.networking.IGrid grid,TimePlan plan,KeyCounter stock,Map<IPatternDetails,Long> invoked,long[] received,ICraftingLink link,int ticks,boolean direct){
        h.runAfterDelay(10,()->{
            if(grid.getCraftingService().getCpus().stream().anyMatch(ICraftingCPU::isBusy)){h.assertTrue(ticks<15000,"Order completes");pollDone(h,grid,plan,stock,invoked,received,link,ticks+10,direct);return;}
            var balance=new HashMap<AEKey,Long>();balance.put(CRYSTAL,direct?64L:256L);balance.put(DUST,direct?0L:64L);balance.put(WATER,100000L);
            for(var e:invoked.entrySet()){for(var in:e.getKey().getInputs()){var s=in.getPossibleInputs()[0];balance.merge(s.what(),-e.getValue()*s.amount()*in.getMultiplier(),Long::sum);}for(var out:e.getKey().getOutputs())balance.merge(out.what(),e.getValue()*out.amount(),Long::sum);}
            balance.merge(DUST,-received[0],Long::sum);for(var e:balance.entrySet())h.assertTrue(stock.get(e.getKey())==e.getValue(),"Exact final material conservation "+e.getKey());
            if(direct)h.assertTrue(invoked.size()==1&&stock.get(CHARGED)==64&&stock.get(WATER)==99000,"Video request executes one charge only, 63 rounded surplus");
            else h.assertTrue(stock.get(DUST)+received[0]>=1064,"1000 new dust plus existing dust and any rounded surplus");
            for(var e:plan.exact().tasks().entrySet())h.assertTrue(invoked.getOrDefault(e.getKey(),0L)==e.getValue().asLong().orElseThrow(),"All planned physical work completes");
            if(link!=null)h.assertTrue(link.isDone()&&received[0]>0,"Requester receives final products and completion");h.succeed();
        });
    }
}
