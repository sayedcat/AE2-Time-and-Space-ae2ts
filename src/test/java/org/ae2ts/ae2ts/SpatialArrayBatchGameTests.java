package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpatialArrayBatchGameTests {
    private static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG),PLANK=AEItemKey.of(Items.OAK_PLANKS);
    private static final long COPIES=2_500_000_000L;
    record Fixture(AccessPortBlockEntity spatial,AccessPortBlockEntity array,IPatternDetails pattern,
                           KeyCounter stored,boolean[] live,long[] extracted,long[] limit,boolean[] refund) {
        appeng.api.networking.IGrid grid(){return array.mainNode().getGrid();}
    }
    static void ready(GameTestHelper h,java.util.function.Consumer<Fixture> run){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,70,2));
        for(int x=(origin.getX()-32)>>4;x<=(origin.getX()+32)>>4;x++)
            for(int z=(origin.getZ()-32)>>4;z<=(origin.getZ()+32)>>4;z++)
                level.getChunkSource().updateChunkForced(new net.minecraft.world.level.ChunkPos(x,z),true);
        level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
        for(var c:SpatialStructure.cells())level.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
        int assemblers=0;SpatialModuleBlockEntity module=null;
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){
            if(x==0&&y==0&&z==0)continue;
            var b=SpatialCapacity.face(x,y,z)?ProgressiveSpatialCoreRegistration.BLOCK.get()
                    :assemblers++<8?AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get():AeUnitRegistration.SPACETIME_PATTERN.block().get();
            var pos=origin.offset(x,y,z);level.setBlock(pos,b.defaultBlockState(),3);
            if(level.getBlockEntity(pos) instanceof SpatialModuleBlockEntity m&&m.isPattern())module=m;
        }
        var spatial=(AccessPortBlockEntity)level.getBlockEntity(origin);
        var arrayPos=origin.above(110);level.setBlock(arrayPos,AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState(),2);
        for(var c:RecursiveTimeEntropyBlueprint.cells())level.setBlock(arrayPos.offset(c.offset()),c.block().defaultBlockState(),2);
        var center=TimeCoreAssembly.center(arrayPos);
        for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++){
            var b=TimeCubeAssembly.enclosureBlock(x,y,z);
            if(b==null)b=x==0&&y==0&&z==0?TimeCoreRegistration.EULER.block().get()
                    :Math.abs(x)+Math.abs(y)+Math.abs(z)==1?TimeUnitRegistration.ENTROPY_REDUCTION.block().get():TimeUnitRegistration.MEMORY.block().get();
            level.setBlock(center.offset(x,y,z),b.defaultBlockState(),2);
        }
        level.setBlock(arrayPos.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var array=(AccessPortBlockEntity)level.getBlockEntity(arrayPos);array.refreshCubeAnimation();
        var target=module;
        h.runAtTickTime(20,()->GridHelper.createConnection(array.mainNode().getNode(),spatial.mainNode().getNode()));
        h.runAtTickTime(90,()->{
            var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));items.set(0,new ItemStack(Items.OAK_LOG));
            var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.ofPositioned(3,3,items).input(),level).orElseThrow();
            var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,items.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false);
            target.patterns.setItemDirect(511,encoded);spatial.spatial().refresh();
            var stored=new KeyCounter();stored.set(LOG,COPIES);var live=new boolean[1];var extracted=new long[1];var limit=new long[]{Long.MAX_VALUE};var refund=new boolean[]{true};
            array.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Spatial array real dispatch test");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);if(live[0])out.set(LOG,Long.MAX_VALUE);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){
                    long take=key.equals(LOG)&&live[0]?n:Math.min(n,stored.get(key));
                    if(mode==Actionable.MODULATE){take=Math.min(take,limit[0]);if(key.equals(LOG))extracted[0]+=take;if(!(key.equals(LOG)&&live[0]))stored.remove(key,take);}return take;
                }
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){
                    if(key.equals(LOG)&&live[0]){if(!refund[0])return 0;if(mode==Actionable.MODULATE)extracted[0]-=n;return n;}
                    long take=Math.min(n,Long.MAX_VALUE-stored.get(key));if(mode==Actionable.MODULATE)stored.add(key,take);return take;
                }
            }));
            h.runAfterDelay(4,()->{
                array.refreshCubeAnimation();array.craftingCpu().refresh();
                h.assertTrue(spatial.spatial().online()&&spatial.spatial().capacity().assemblers()==8&&spatial.spatial().capacity().parallel()==2_100_000_000L,"Real spatial array with eight assemblers online");
                h.assertTrue(array.craftingCpu().active()&&array.mainNode().getGrid()==spatial.mainNode().getGrid(),"Real time-array CPU shares spatial network");
                run.accept(new Fixture(spatial,array,PatternDetailsHelper.decodePattern(encoded,level),stored,live,extracted,limit,refund));
            });
        });
    }
    private static CraftingCPUCluster exact(GameTestHelper h,Fixture f,boolean infinite){
        f.live[0]=infinite;
        var plan=new ExactCraftingPlan(PLANK,ExactCount.of(COPIES*4),ExactCount.of(64),Map.of(LOG,ExactCount.of(COPIES)),Map.of(),Map.of(),Map.of(f.pattern,ExactCount.of(COPIES)),Map.of(),false,Map.of(),infinite?Set.of(LOG):Set.of());
        var result=ExactCpuJob.submit(f.array.craftingCpu().cluster,f.grid(),plan,IActionSource.empty());
        h.assertTrue(result.successful(),"Time-array child admits real exact job: "+result.errorCode());
        return f.array.craftingCpu().tasks().getLast().cluster;
    }
    // Exercise the retained physical batch API directly; eight-unit CPU ticks now convert immediately.
    private static void tick(Fixture f,CraftingCPUCluster cpu){
        var job=ExactCpuJob.get(cpu);
        if(job!=null)job.dispatch(cpu.craftingLogic,Integer.MAX_VALUE);
        else cpu.craftingLogic.tickCraftingLogic(f.grid().getEnergyService(),(appeng.me.service.CraftingService)f.grid().getCraftingService());
    }
    private static void complete(GameTestHelper h,Fixture f,CraftingCPUCluster cpu){
        // Drain one real capacity-bounded batch before dispatching the remainder.
        for(int i=0;i<3;i++){f.spatial.spatial().tick();tick(f,cpu);}
        h.runAfterDelay(35,()->{
            h.assertTrue(!cpu.isBusy()&&f.stored.get(PLANK)==COPIES*4,"Ten billion planks finish through actual machine ticks, got "+f.stored.get(PLANK));
            h.assertTrue(f.extracted[0]==COPIES,"Exactly 2.5 billion logs debited, got "+f.extracted[0]);h.succeed();
        });
    }
    @GameTest(template="empty",batch="spatial_array_native",timeoutTicks=200)
    public static void nativeFiniteTimeArrayBatchesTenBillionPlanks(GameTestHelper h){ready(h,f->{
        var used=new KeyCounter();used.set(LOG,COPIES);
        var plan=new CraftingPlan(new GenericStack(PLANK,COPIES*4),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,COPIES));
        var result=f.array.craftingCpu().cluster.submitJob(f.grid(),plan,IActionSource.empty(),null);h.assertTrue(result.successful(),"Native array job admitted");
        var cpu=f.array.craftingCpu().tasks().getLast().cluster;tick(f,cpu);
        h.assertTrue(f.spatial.spatial().activeCrafts()==Math.min(COPIES,f.spatial.spatial().capacity().parallel()),"Native CPU respects maximum simultaneous parallelism");complete(h,f,cpu);
    });}
    @GameTest(template="empty",batch="spatial_array_shared_budget",timeoutTicks=200)
    public static void spatialBatchCannotBypassTimeArraySharedBudget(GameTestHelper h){ready(h,f->{
        var used=new KeyCounter();used.set(LOG,100);
        var plan=new CraftingPlan(new GenericStack(PLANK,400),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,100L));
        h.assertTrue(f.array.craftingCpu().submit(f.grid(),plan,IActionSource.empty(),null).successful(),"Real native array child admitted");
        var child=f.array.craftingCpu().tasks().getLast();int budget=child.operationBudget();
        child.usedOperations(budget);
        child.cluster.craftingLogic.tickCraftingLogic(f.grid().getEnergyService(),(appeng.me.service.CraftingService)f.grid().getCraftingService());
        h.assertTrue(child.operationBudget()==0&&f.spatial.spatial().activeCrafts()==0
                &&child.cluster.craftingLogic.getInventory().list.get(LOG)==100,"Exhausted shared budget must retain all materials and defer spatial batch");
        child.cluster.craftingLogic.setJobSuspended(true);
        h.runAfterDelay(1,()->{
            child.cluster.craftingLogic.setJobSuspended(false);
            int before=child.operationBudget();
            child.cluster.craftingLogic.tickCraftingLogic(f.grid().getEnergyService(),(appeng.me.service.CraftingService)f.grid().getCraftingService());
            h.assertTrue(before>0&&!child.hasDispatchWork()&&child.operationBudget()==0&&f.spatial.spatial().activeCrafts()==100,"Renewed budget hands off the full batch and releases the waiting child: before="+before+" after="+child.operationBudget()+" active="+f.spatial.spatial().activeCrafts());
            child.cluster.cancelJob();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="spatial_array_exact_finite",timeoutTicks=200)
    public static void exactFiniteTimeArrayBatchesTenBillionPlanks(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,false);tick(f,cpu);h.assertTrue(f.spatial.spatial().activeCrafts()==Math.min(COPIES,f.spatial.spatial().capacity().parallel()),"Finite exact job uses capacity-bounded real batch");complete(h,f,cpu);
    });}
    @GameTest(template="empty",batch="spatial_array_exact_infinite",timeoutTicks=200)
    public static void liveInfiniteTimeArrayBatchesTenBillionPlanks(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);tick(f,cpu);
        h.assertTrue(f.spatial.spatial().activeCrafts()==Math.min(COPIES,f.spatial.spatial().capacity().parallel()),"Live infinite exact job must batch 2.5 billion copies, active="+f.spatial.spatial().activeCrafts());complete(h,f,cpu);
    });}
    @GameTest(template="empty",batch="spatial_array_source_loss",timeoutTicks=200)
    public static void pauseAndRemovedSourceNeverFabricateInputs(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);cpu.craftingLogic.setJobSuspended(true);tick(f,cpu);
        h.assertTrue(f.extracted[0]==0&&f.spatial.spatial().activeCrafts()==0,"Paused job cannot draw infinite materials");
        f.live[0]=false;f.stored.set(LOG,0);cpu.craftingLogic.setJobSuspended(false);tick(f,cpu);
        h.assertTrue(f.extracted[0]==0&&f.spatial.spatial().activeCrafts()==0,"Removed source stalls rather than fabricating materials");
        f.live[0]=true;tick(f,cpu);h.assertTrue(f.spatial.spatial().activeCrafts()==Math.min(COPIES,f.spatial.spatial().capacity().parallel()),"Restoring source resumes capacity-bounded batch");complete(h,f,cpu);
    });}
    @GameTest(template="empty",batch="spatial_array_short_extract",timeoutTicks=200)
    public static void shortRealExtractionRefundsAllDrawnMaterials(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);var job=ExactCpuJob.get(cpu);f.limit[0]=17;
        h.assertTrue(!SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,f.grid(),f.pattern),"Short actual extraction cannot submit planned batch");
        h.assertTrue(f.extracted[0]==0&&job.inventory.isEmpty()&&job.waiting.isEmpty()&&f.spatial.spatial().activeCrafts()==0,"Seventeen real logs refunded with no phantom work");
        f.limit[0]=Long.MAX_VALUE;tick(f,cpu);complete(h,f,cpu);
    });}
    @GameTest(template="empty",batch="spatial_array_refund_full",timeoutTicks=200)
    public static void refusedRefundPersistsAndHeldInputsBatchWithoutLiveSource(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);var job=ExactCpuJob.get(cpu);f.limit[0]=17;f.refund[0]=false;
        h.assertTrue(!SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,f.grid(),f.pattern),"Short extraction refuses batch");
        h.assertTrue(f.extracted[0]==17&&job.inventory.getOrDefault(LOG,ExactCount.ZERO).compareTo(ExactCount.of(17))==0,"Rejected refund remains owned by CPU: extracted="+f.extracted[0]+" held="+job.inventory);
        var saved=job.save(h.getLevel().registryAccess());var restored=ExactCpuJob.load(saved,h.getLevel().registryAccess(),h.getLevel());
        h.assertTrue(restored.inventory.get(LOG).compareTo(ExactCount.of(17))==0,"Real retained materials survive exact ledger NBT");
        f.live[0]=false;f.stored.set(LOG,0);f.limit[0]=Long.MAX_VALUE;
        tick(f,cpu);h.assertTrue(f.spatial.spatial().activeCrafts()==17&&job.inventory.isEmpty(),"Held materials batch once after source disappears");
        h.runAfterDelay(35,()->{
            h.assertTrue(f.stored.get(PLANK)==68&&f.extracted[0]==17&&f.spatial.spatial().activeCrafts()==0,"Only seventeen paid recipes finish");
            cpu.cancelJob();h.succeed();
        });
    });}
    private static appeng.api.networking.IGrid cappedEnergy(Fixture f,double first,double later){
        int[] probes={0};var actual=f.grid();var energy=actual.getEnergyService();
        var capped=(appeng.api.networking.energy.IEnergyService)java.lang.reflect.Proxy.newProxyInstance(
                SpatialArrayBatchGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.energy.IEnergyService.class},(p,m,args)->{
                    if(m.getName().equals("extractAEPower")&&args[1]==Actionable.SIMULATE){
                        double maximum=probes[0]++==0?first:later;
                        return Math.min(maximum,(double)m.invoke(energy,args));
                    }
                    return m.invoke(energy,args);
                });
        return (appeng.api.networking.IGrid)java.lang.reflect.Proxy.newProxyInstance(
                SpatialArrayBatchGameTests.class.getClassLoader(),new Class[]{appeng.api.networking.IGrid.class},
                (p,m,args)->m.getName().equals("getEnergyService")?capped:m.invoke(actual,args));
    }
    @GameTest(template="empty",batch="spatial_array_power_limit",timeoutTicks=200)
    public static void powerLimitCapsRealLiveSourceExtractionBeforeDrawing(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);var job=ExactCpuJob.get(cpu);
        h.assertTrue(SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,cappedEnergy(f,505,505),f.pattern),"Five-copy energy budget accepts bounded batch");
        cpu.craftingLogic.setJobSuspended(true);
        h.assertTrue(f.extracted[0]==5&&f.spatial.spatial().activeCrafts()==5&&job.waiting.get(PLANK).compareTo(ExactCount.of(20))==0,"Energy cap draws only five actual logs: extracted="+f.extracted[0]+" active="+f.spatial.spatial().activeCrafts()+" waiting="+job.waiting);
        h.runAfterDelay(35,()->{h.assertTrue(f.stored.get(PLANK)==20&&f.extracted[0]==5,"Only energy-funded outputs arrive");cpu.cancelJob();h.succeed();});
    });}
    @GameTest(template="empty",batch="spatial_array_partial_accept",timeoutTicks=200)
    public static void fallingPowerRefundsUnacceptedBatchInputs(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);var job=ExactCpuJob.get(cpu);
        h.assertTrue(SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,cappedEnergy(f,505,202),f.pattern),"Power falling between simulation and handoff accepts two copies");
        cpu.craftingLogic.setJobSuspended(true);
        h.assertTrue(f.extracted[0]==2&&f.spatial.spatial().activeCrafts()==2&&job.inventory.isEmpty(),"Three unaccepted logs returned to real source");
        h.runAfterDelay(35,()->{h.assertTrue(f.stored.get(PLANK)==8&&f.extracted[0]==2,"Partial handoff conserves all materials");cpu.cancelJob();h.succeed();});
    });}
    @GameTest(template="empty",batch="spatial_array_no_power",timeoutTicks=200)
    public static void noEnergyDrawsNothingAndFailedHandoffRefundsEverything(GameTestHelper h){ready(h,f->{
        var cpu=exact(h,f,true);var job=ExactCpuJob.get(cpu);
        h.assertTrue(!SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,cappedEnergy(f,0,0),f.pattern)&&f.extracted[0]==0,"No power means no real material extraction");
        h.assertTrue(!SpatialBatchDispatch.exactPush(cpu.craftingLogic,job,cappedEnergy(f,505,0),f.pattern),"Power lost before handoff refuses batch");
        h.assertTrue(f.extracted[0]==0&&job.inventory.isEmpty()&&job.waiting.isEmpty()&&f.spatial.spatial().activeCrafts()==0,"All five drawn logs refunded on refusal");
        cpu.cancelJob();h.succeed();
    });}
}
