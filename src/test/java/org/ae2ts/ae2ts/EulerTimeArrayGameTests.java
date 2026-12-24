package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EulerTimeArrayGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT), GOLD=AEItemKey.of(Items.GOLD_INGOT);
    static AccessPortBlockEntity build(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,70,2));
        for(int x=(origin.getX()-32)>>4;x<=(origin.getX()+32)>>4;x++)
            for(int z=(origin.getZ()-32)>>4;z<=(origin.getZ()+32)>>4;z++)
                level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        level.setBlock(origin,Blocks.AIR.defaultBlockState(),2);
        level.setBlock(origin,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(origin);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var block=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(block==null)block=x==0&&y==0&&z==0?TimeCoreRegistration.EULER.block().get()
                    :Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():TimeUnitRegistration.MEMORY.block().get();
            level.setBlock(center.offset(x,y,z),block.defaultBlockState(),2);
        }
        level.setBlock(origin.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);port.refreshCubeAnimation();return port;
    }
    private static void change(GameTestHelper h,AccessPortBlockEntity port,int core,int mem,int parallel){
        h.getLevel().setBlock(TimeCoreAssembly.center(port.getBlockPos()),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
        var cells=TimeCubeUnitControl.cells(port.getBlockPos());
        for(int i=0;i<cells.size();i++)h.getLevel().setBlock(cells.get(i),
                (i<mem?TimeUnitRegistration.MEMORY:i<mem+parallel?TimeUnitRegistration.PARALLEL:TimeUnitRegistration.PARALLEL).block().get().defaultBlockState(),2);
        port.refreshCubeAnimation();port.craftingCpu().refresh();
    }
    @GameTest(template="empty",batch="euler_capacity",timeoutTicks=120)
    public static void fixedCapacityIgnoresModulesButRequiresStructure(GameTestHelper h){
        var port=build(h);
        var checked=new boolean[1];
        h.runAtTickTime(90,()->{
            if(checked[0])return;checked[0]=true;
            for(int mem=0;mem<=20;mem++)for(int par=0;par<=20-mem;par++){
                var cap=new TimeCubeCapacity.Snapshot(3,mem,par,true);
                h.assertTrue(cap.available()&&cap.memoryBytes()==Long.MAX_VALUE&&cap.parallelism()==Long.MAX_VALUE,"Euler ignores every valid module count");
            }
            for(int core=0;core<3;core++){
                change(h,port,core,2,3);var cap=port.cubeCapacity();
                h.assertTrue(cap.memoryBytes()==4L*(1L<<30)*TimeCubeCapacity.multiplier(core)
                        &&cap.parallelism()==18L*256*TimeCubeCapacity.multiplier(core),"Ordinary core retains 2G module formula");
            }
            for(int[] units:new int[][]{{0,0},{20,0},{0,20},{9,11}}){
                change(h,port,3,units[0],units[1]);var pool=port.craftingCpu();
                h.assertTrue(pool.active()&&pool.memory()==Long.MAX_VALUE&&pool.parallelism()==Long.MAX_VALUE,"Real Euler CPU works independently of units");
                h.assertTrue(pool.cluster.getCoProcessors()>=0&&pool.cluster.getCoProcessors()+1>0,"Native int projection does not overflow");
                var player=GameTestPlayers.create(h);var menu=new TimeAccessPortMenu(1,player.getInventory(),port);
                h.assertTrue(menu.capacityAvailable()&&menu.euler()&&menu.memoryCapacityBytes()==Long.MAX_VALUE&&menu.parallelism()==Long.MAX_VALUE,"Menu derives exact fixed values");
            }
            var missing=TimeCubeUnitControl.cells(port.getBlockPos()).getFirst();var state=h.getLevel().getBlockState(missing);
            h.getLevel().setBlock(missing,Blocks.AIR.defaultBlockState(),2);port.refreshCubeAnimation();port.craftingCpu().refresh();
            h.assertTrue(!port.craftingCpu().active()&&port.craftingCpu().memory()==0,"Euler still requires all twenty cells");
            h.getLevel().setBlock(missing,state,2);port.refreshCubeAnimation();port.craftingCpu().refresh();
            h.assertTrue(port.craftingCpu().active(),"Repair restores Euler");h.succeed();
        });
    }
    private record Fixture(AccessPortBlockEntity port,IPatternDetails recipe,boolean[] source,boolean[] gate,int[] pushes,KeyCounter returned){}
    private static void ready(GameTestHelper h,java.util.function.Consumer<Fixture> action){
        var port=build(h);
        var setupDone=new boolean[1];
        h.runAtTickTime(90,()->{
            if(setupDone[0])return;setupDone[0]=true;
            var pool=port.craftingCpu();pool.refresh();h.assertTrue(pool.active(),"Powered real array CPU available");
            var grid=port.mainNode().getGrid();var enabled=new boolean[]{true};var gate=new boolean[]{false};var pushes=new int[1];var returned=new KeyCounter();
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Euler physical source");}
                public void getAvailableStacks(KeyCounter out){if(enabled[0])out.set(IRON,Long.MAX_VALUE);out.addAll(returned);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){return enabled[0]&&key.equals(IRON)?n:0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)returned.add(key,n);return n;}
            }));
            var recipe=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1))),h.getLevel());
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(recipe);}
                public boolean isBusy(){return !gate[0];}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){
                    h.assertTrue(in.length==1&&in[0].get(IRON)==1,"Actual physical recipe input, never truncated whole-order count");pushes[0]++;
                    return true;
                }
            });
            var admitted=new boolean[1];
            h.runAfterDelay(4,()->{
                if(admitted[0])return;admitted[0]=true;
                action.accept(new Fixture(port,recipe,enabled,gate,pushes,returned));
            });
        });
    }
    @GameTest(template="empty",batch="euler_huge",timeoutTicks=180)
    public static void symbolicWholeOrderSurvivesSaveDowngradeAndResumes(GameTestHelper h){ready(h,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        if(!pool.tasks().isEmpty())throw new IllegalStateException("Unexpected tasks before test admission: "+pool.tasks().size());
        var count=ExactCount.of(OrderAmount.parse("2e((6.02e23)^(6.02e23)+65536)"));
        var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),GOLD,count);
        h.assertTrue(plan.bytes().asLong().isEmpty()&&!plan.simulation(),"Whole order memory exceeds long without simulation");
        change(h,f.port,0,1,1);
        var refused=pool.submitExact(grid,plan,IActionSource.empty());
        h.assertTrue(!refused.successful()&&pool.tasks().isEmpty(),"Finite core refuses before reserving inputs: result="+refused.errorCode()+" tasks="+pool.tasks().size()+" cap="+f.port.cubeCapacity()+" euler="+pool.euler());
        change(h,f.port,3,0,0);
        for(int i=0;i<2;i++)h.assertTrue(ExactCpuJob.submit(pool.cluster,grid,plan,IActionSource.empty()).successful(),"Euler accepts complete symbolic order "+i);
        h.assertTrue(pool.tasks().size()==2&&pool.freeMemory()==Long.MAX_VALUE,"Multiple huge orders do not exhaust infinite admission");
        var ids=pool.tasks().stream().map(c->c.cluster.craftingLogic.getLastLink().getCraftingID()).collect(java.util.stream.Collectors.toSet());
        var saved=new CompoundTag();pool.save(saved,h.getLevel().registryAccess());pool.detach();
        var restored=new TimeArrayCraftingCpu(f.port);restored.load(saved,h.getLevel().registryAccess());restored.refresh();
        h.assertTrue(restored.tasks().size()==2,"Pool NBT restores every task");
        for(var c:restored.tasks()){
            h.assertTrue(ids.contains(c.cluster.craftingLogic.getLastLink().getCraftingID())&&ExactCpuJob.get(c.cluster).remaining.compareTo(count)==0
                    &&ExactCpuJob.get(c.cluster).tasks.get(f.recipe).compareTo(count)==0,"UUID and exact task quantities survive real native NBT");
        }
        // Keep the actual port-owned pool for server ticking, after verifying independent restoration.
        restored.detach();pool.refresh();
        change(h,f.port,0,1,1);f.gate[0]=true;
        for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]==0&&pool.tasks().size()==2,"Core downgrade pauses oversized tasks without deleting them");
        change(h,f.port,3,0,0);f.source[0]=false;
        for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]==0,"Absent physical infinite source pauses work");
        f.source[0]=true;
        var cell=TimeCubeUnitControl.cells(f.port.getBlockPos()).getFirst();var old=h.getLevel().getBlockState(cell);
        h.getLevel().setBlock(cell,Blocks.AIR.defaultBlockState(),2);f.port.refreshCubeAnimation();pool.refresh();
        for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]==0&&pool.tasks().size()==2,"Broken structure pauses and retains huge orders");
        h.getLevel().setBlock(cell,old,2);f.port.refreshCubeAnimation();pool.refresh();
        for(var c:pool.tasks())c.cluster.craftingLogic.setJobSuspended(true);
        for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]==0,"Native suspension retained");
        for(var c:pool.tasks())c.cluster.craftingLogic.setJobSuspended(false);
        h.runAfterDelay(1,()->{
        // Several calls in one tick still share one bounded budget.
        for(int j=0;j<3;j++)for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]>0&&f.pushes[0]<=TimeArrayCraftingCpu.EULER_DISPATCH_PER_TICK,"Two real exact orders obey the shared physical ceiling and time slice despite repeated same-tick calls: "+f.pushes[0]);
        int timeLimited=f.pushes[0];for(int j=0;j<3;j++)for(var c:pool.tasks())ExactCpuJob.get(c.cluster).tick(c.cluster.craftingLogic);
        h.assertTrue(f.pushes[0]==timeLimited,"Exhausted time slice cannot be renewed by repeated dispatch");
        f.gate[0]=false;
        grid.getStorageService().getInventory().insert(GOLD,f.pushes[0],Actionable.MODULATE,IActionSource.empty());
        h.runAfterDelay(3,()->{
            var remaining=ExactCount.ZERO;for(var c:pool.tasks())remaining=remaining.add(ExactCpuJob.get(c.cluster).remaining);
            h.assertTrue(remaining.compareTo(count.multiply(2).subtract(f.pushes[0]))==0,"Physical outputs decrement exact aggregate remainder");
            for(var c:pool.tasks())c.cluster.cancelJob();pool.refresh();
            h.assertTrue(pool.tasks().isEmpty()&&pool.freeMemory()==Long.MAX_VALUE,"Cancel cleans tasks and preserves capacity");h.succeed();
        });
        });
    });}
    @GameTest(template="empty",batch="euler_native",timeoutTicks=180)
    public static void nativeOrderActuallyCompletesWithBoundedBudget(GameTestHelper h){ready(h,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();var used=new KeyCounter();used.set(IRON,600);
        var plan=new CraftingPlan(new GenericStack(GOLD,600),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.recipe,600L));
        h.assertTrue(pool.cluster.submitJob(grid,plan,IActionSource.empty(),null).successful(),"Native finite order accepted by Euler");
        h.assertTrue(ExactCpuJob.get(pool.tasks().getFirst().cluster)==null,"Native executor used");
        f.gate[0]=true;
        h.succeedWhen(()->{
            h.assertTrue(f.pushes[0]==600,"Wait for all 600 real handoffs across time slices: "+f.pushes[0]);
            grid.getStorageService().getInventory().insert(GOLD,f.pushes[0],Actionable.MODULATE,IActionSource.empty());pool.refresh();
            h.assertTrue(f.pushes[0]==600&&f.returned.get(GOLD)==600&&pool.tasks().isEmpty(),"Native order produces exactly 600 outputs and completes");h.succeed();
        });
    });}
    @GameTest(template="empty",batch="euler_finite_exact",timeoutTicks=180)
    public static void exactFiniteOrderCompletesAndReturnsRealOutputs(GameTestHelper h){ready(h,f->{
        var pool=f.port.craftingCpu();var grid=f.port.mainNode().getGrid();
        var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),GOLD,ExactCount.of(3));
        h.assertTrue(ExactCpuJob.submit(pool.cluster,grid,plan,IActionSource.empty()).successful(),"Exact finite order accepted");
        h.assertTrue(ExactCpuJob.get(pool.tasks().getFirst().cluster)!=null,"Exercises exact ledger");f.gate[0]=true;
        h.runAfterDelay(8,()->{
            grid.getStorageService().getInventory().insert(GOLD,f.pushes[0],Actionable.MODULATE,IActionSource.empty());pool.refresh();
            h.assertTrue(f.pushes[0]==3&&f.returned.get(GOLD)==3&&pool.tasks().isEmpty(),"Exact order completes with three actual outputs");h.succeed();
        });
    });}
}
