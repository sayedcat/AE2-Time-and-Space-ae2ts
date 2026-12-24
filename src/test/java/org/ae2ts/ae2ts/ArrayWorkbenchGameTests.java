package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArrayWorkbenchGameTests {
    private static final AEItemKey LOG=AEItemKey.of(Items.OAK_LOG),PLANK=AEItemKey.of(Items.OAK_PLANKS);
    static AccessPortBlockEntity build(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new net.minecraft.core.BlockPos(2,70,2));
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
    private record Fixture(AccessPortBlockEntity port,IPatternDetails pattern,KeyCounter stored,boolean[] live,long[] extracted,PatternProviderBlockEntity provider){}
    private static void ready(GameTestHelper h,java.util.function.Consumer<Fixture> test){
        ready(h,false,test);
    }
    private static void ready(GameTestHelper h,boolean matrix,java.util.function.Consumer<Fixture> test){
        ready(h,matrix,false,test);
    }
    private static void ready(GameTestHelper h,boolean matrix,boolean remote,java.util.function.Consumer<Fixture> test){
        var port=build(h);var level=h.getLevel();var pos=port.getBlockPos();        for(int i=0;i<4;i++)level.setBlock(TimeCubeUnitControl.cells(pos).get(i),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        level.setBlock(pos.west(),(remote?org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.BLOCK.get():AEBlocks.PATTERN_PROVIDER.block()).defaultBlockState(),3);
        level.setBlock(pos.west(2),AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState(),3);
        if(remote){
            level.setBlock(pos.west(2),Blocks.AIR.defaultBlockState(),3);
            level.setBlock(pos.west(5),AEBlocks.MOLECULAR_ASSEMBLER.block().defaultBlockState(),3);
            h.runAtTickTime(10,()->appeng.api.networking.GridHelper.createConnection(
                    ((PatternProviderBlockEntity)level.getBlockEntity(pos.west())).getActionableNode(),
                    ((appeng.api.networking.security.IActionHost)level.getBlockEntity(pos.west(5))).getActionableNode()));
        }
        if(matrix){
            level.setBlock(pos.south(),AEBlocks.CONTROLLER.block().defaultBlockState(),3);
            for(int x=2;x<=4;x++)for(int y=0;y<=3;y++)for(int z=-1;z<=1;z++){
                int edges=(x==2||x==4?1:0)+(y==0||y==3?1:0)+(z==-1||z==1?1:0);
                String id=edges>=2?"frame":edges==1?"wall":y==1?"pattern":"crafter";
                var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("extendedae:assembler_matrix_"+id));
                level.setBlock(pos.offset(x,y,z),block.defaultBlockState(),3);
            }
        }
        var once=new boolean[1];h.runAtTickTime(90,()->{
            if(once[0])return;once[0]=true;
            var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));items.set(0,new ItemStack(Items.OAK_LOG));
            var input=CraftingInput.ofPositioned(3,3,items).input();
            var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow();
            var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,items.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false);
            var provider=(PatternProviderBlockEntity)level.getBlockEntity(pos.west());
            if(remote){
                var logic=(org.ae2ts.ae2ts.provider.ConjugatePatternProviderLogic)provider.getLogic();
                logic.getMachineMarker().setItemDirect(0,new ItemStack(AEBlocks.MOLECULAR_ASSEMBLER.block()));logic.setNetworkBridge(true);
            }
            if(matrix){
                var integrated=level.getBlockEntity(pos.offset(3,1,0));
                h.assertTrue((boolean)MachineReflection.call(integrated,"isFormed"),"Actual EAE matrix formed");
                ((appeng.api.inventories.InternalInventory)MachineReflection.call(integrated,"getPatternInventory")).setItemDirect(0,encoded);
                MachineReflection.call(integrated,"updatePatterns");
            }else{provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();}
            var pattern=PatternDetailsHelper.decodePattern(encoded,level);var stored=new KeyCounter();stored.set(LOG,1000000);
            var live=new boolean[1];var extracted=new long[1];
            port.mainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Array workbench test storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);if(live[0])out.set(LOG,Long.MAX_VALUE);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){long take=key.equals(LOG)&&live[0]?n:Math.min(n,stored.get(key));if(mode==Actionable.MODULATE){if(key.equals(LOG))extracted[0]+=take;if(!(key.equals(LOG)&&live[0]))stored.remove(key,take);}return take;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(key.equals(LOG)&&live[0]){if(mode==Actionable.MODULATE)extracted[0]-=n;return n;}long accepted=Math.min(n,Long.MAX_VALUE-stored.get(key));if(mode==Actionable.MODULATE)stored.add(key,accepted);return accepted;}
            }));
            var settled=new boolean[1];h.runAfterDelay(4,()->{if(settled[0])return;settled[0]=true;port.refreshCubeAnimation();port.craftingCpu().refresh();test.accept(new Fixture(port,pattern,stored,live,extracted,provider));});
        });
    }
    private static CraftingCPUCluster nativeJob(GameTestHelper h,Fixture f,int operations){
        var used=new KeyCounter();used.set(LOG,operations);
        var plan=new CraftingPlan(new GenericStack(PLANK,operations*4L),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,(long)operations));
        var result=f.port.craftingCpu().cluster.submitJob(f.port.mainNode().getGrid(),plan,IActionSource.empty(),null);
        h.assertTrue(result.successful(),"Real native job admitted: "+result+" active="+f.port.craftingCpu().active());
        return f.port.craftingCpu().tasks().getLast().cluster;
    }
    private static CraftingCPUCluster exactJob(GameTestHelper h,Fixture f,ExactCount amount){
        var grid=f.port.mainNode().getGrid();var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),PLANK,amount);
        h.assertTrue(ExactCpuJob.submit(f.port.craftingCpu().cluster,grid,plan,IActionSource.empty()).successful(),"Real exact job admitted");
        return f.port.craftingCpu().tasks().getLast().cluster;
    }
    private static void tick(Fixture f,CraftingCPUCluster cpu){var grid=f.port.mainNode().getGrid();cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),(appeng.me.service.CraftingService)grid.getCraftingService());}

    private static appeng.blockentity.crafting.MolecularAssemblerBlockEntity assembler(GameTestHelper h,Fixture f){
        var block=h.getLevel().getBlockEntity(f.port.getBlockPos().west(2));
        return (appeng.blockentity.crafting.MolecularAssemblerBlockEntity)(block==null?h.getLevel().getBlockEntity(f.port.getBlockPos().west(5)):block);
    }
    private static long physicalLogs(GameTestHelper h,Fixture f){
        long n=0;var inv=assembler(h,f).getInternalInventory();
        for(int i=0;i<9;i++)if(inv.getStackInSlot(i).is(Items.OAK_LOG))n+=inv.getStackInSlot(i).getCount();return n;
    }
    private static void delivered(GameTestHelper h,Fixture f,CraftingCPUCluster cpu){
        h.assertTrue(physicalLogs(h,f)==1,"Real assembler receives one log in its crafting grid");
        h.assertTrue(f.stored.get(PLANK)==0&&cpu.craftingLogic.getWaitingFor(PLANK)==4,"No CPU-generated planks before machine processing");
    }
    private static void finish(GameTestHelper h,Fixture f,CraftingCPUCluster cpu,long planks){
        h.succeedWhen(()->{
            if(!cpu.isBusy())cpu.craftingLogic.storeItems();
            h.assertTrue(!cpu.isBusy()&&f.stored.get(PLANK)==planks,"Physical assembler returns the exact requested output: "+f.stored.get(PLANK));
            h.assertTrue(f.stored.get(LOG)==1000000-planks/4,"Finite materials conserved");
            h.assertTrue(physicalLogs(h,f)==0,"No stranded assembler input");
        });
    }
    private static void immediate(CraftingCPUCluster cpu){
        ((ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();
        ImmediateExecution.start(cpu.craftingLogic,List.of(PLANK));
    }
    @GameTest(template="empty",batch="workbench_native",timeoutTicks=300)
    public static void nativePlanksActuallyDispatch(GameTestHelper h){ready(h,f->{
        var cpu=nativeJob(h,f,4);tick(f,cpu);delivered(h,f,cpu);finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_exact",timeoutTicks=300)
    public static void exactPlanksActuallyDispatch(GameTestHelper h){ready(h,f->{
        var cpu=exactJob(h,f,ExactCount.of(16));tick(f,cpu);delivered(h,f,cpu);finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_packet",timeoutTicks=300)
    public static void packetInstantWaitsForPhysicalInputs(GameTestHelper h){ready(h,f->{
        var cpu=nativeJob(h,f,4);cpu.craftingLogic.setJobSuspended(true);
        var player=GameTestPlayers.create(h);player.setPos(f.port.getBlockPos().getCenter());
        var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,63,player.getInventory(),f.port);
        MachineReflection.call(menu,"setCPU",cpu);player.containerMenu=menu;menu.broadcastChanges();
        ImmediateExecutionNetwork.handle(player,new ImmediateExecutionNetwork.ExecuteNow(63,-1,List.of(PLANK)));
        h.assertTrue(cpu.isBusy()&&f.stored.get(PLANK)==0,"Instant click cannot fabricate an undispatched workbench row");
        h.startSequence().thenWaitUntil(()->{tick(f,cpu);delivered(h,f,cpu);}).thenExecute(()->{
        player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);
        finish(h,f,cpu,16);
        });
    });}
    @GameTest(template="empty",batch="workbench_exact_instant",timeoutTicks=300)
    public static void exactInstantUsesMachineTicker(GameTestHelper h){ready(h,f->{
        var cpu=exactJob(h,f,ExactCount.of(16));immediate(cpu);tick(f,cpu);delivered(h,f,cpu);
        h.runAfterDelay(5,()->{tick(f,cpu);h.assertTrue(f.stored.get(PLANK)>=4||cpu.craftingLogic.getWaitingFor(PLANK)==0,"Instant advances physical processing before the unupgraded ten-tick cycle; progress="+assembler(h,f).getCraftingProgress());});
        finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_infinite",timeoutTicks=300)
    public static void hugeInstantOrderOnlyConsumesDispatchedInputs(GameTestHelper h){ready(h,f->{
        f.live[0]=true;var cpu=exactJob(h,f,ExactCount.of(OrderAmount.parse("1e65536")));var job=ExactCpuJob.get(cpu);
        immediate(cpu);long before=f.extracted[0];tick(f,cpu);delivered(h,f,cpu);
        h.assertTrue(f.extracted[0]-before==1&&job.remaining.compareTo(job.requested)==0,"Huge order draws only one physically dispatched log and waits for its output");
        f.live[0]=false;
        h.runAfterDelay(30,()->{
            h.assertTrue(f.extracted[0]-before==1&&job.remaining.compareTo(job.requested.subtract(4))==0,"Removed source permits only the already delivered craft to finish");
            cpu.cancelJob();h.succeed();
        });
    });}
    @GameTest(template="empty",batch="workbench_busy",timeoutTicks=300)
    public static void busyAssemblerKeepsReservedMaterials(GameTestHelper h){ready(h,f->{
        var inv=assembler(h,f).getInternalInventory();inv.setItemDirect(0,new ItemStack(Items.COBBLESTONE));
        var cpu=nativeJob(h,f,4);immediate(cpu);tick(f,cpu);
        h.assertTrue(cpu.craftingLogic.getStored(LOG)==4&&f.stored.get(PLANK)==0,"Occupied assembler cannot be bypassed by instant or batch execution");
        inv.setItemDirect(0,ItemStack.EMPTY);MachineReflection.call(assembler(h,f),"updateSleepiness");
        h.runAfterDelay(2,()->{tick(f,cpu);});finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_pause",timeoutTicks=300)
    public static void pauseAndMissingAssemblerKeepMaterials(GameTestHelper h){ready(h,f->{
        var cpu=nativeJob(h,f,4);cpu.craftingLogic.setJobSuspended(true);tick(f,cpu);
        h.assertTrue(cpu.craftingLogic.getStored(LOG)==4&&physicalLogs(h,f)==0,"Pause prevents real dispatch");
        h.getLevel().removeBlock(f.port.getBlockPos().west(2),false);cpu.craftingLogic.setJobSuspended(false);immediate(cpu);tick(f,cpu);
        h.assertTrue(cpu.craftingLogic.getStored(LOG)==4&&f.stored.get(PLANK)==0,"Missing assembler keeps all materials");
        cpu.cancelJob();h.succeed();
    });}
    @GameTest(template="empty",batch="workbench_shared",timeoutTicks=400)
    public static void childrenDoNotShareAssemblerOwnership(GameTestHelper h){ready(h,f->{
        var first=nativeJob(h,f,2);var second=nativeJob(h,f,2);immediate(first);immediate(second);tick(f,first);tick(f,second);
        h.assertTrue(physicalLogs(h,f)==1&&first.craftingLogic.getStored(LOG)+second.craftingLogic.getStored(LOG)==3,"Two children cannot both reserve the same physical chamber");
        h.succeedWhen(()->{if(!first.isBusy())first.craftingLogic.storeItems();if(!second.isBusy())second.craftingLogic.storeItems();h.assertTrue(!first.isBusy()&&!second.isBusy()&&f.stored.get(PLANK)==16&&f.stored.get(LOG)==999996,"Both jobs complete once with conserved inputs");});
    });}
    @GameTest(template="empty",batch="workbench_energy",timeoutTicks=300)
    public static void noDispatchEnergyKeepsInputs(GameTestHelper h){ready(h,f->{
        var cpu=nativeJob(h,f,4);var grid=f.port.mainNode().getGrid();
        var energy=(appeng.api.networking.energy.IEnergyService)java.lang.reflect.Proxy.newProxyInstance(ArrayWorkbenchGameTests.class.getClassLoader(),new Class<?>[]{appeng.api.networking.energy.IEnergyService.class},(proxy,method,args)->method.getName().equals("extractAEPower")?0.0:method.invoke(grid.getEnergyService(),args));
        cpu.craftingLogic.tickCraftingLogic(energy,(appeng.me.service.CraftingService)grid.getCraftingService());
        h.assertTrue(cpu.craftingLogic.getStored(LOG)==4&&physicalLogs(h,f)==0,"Zero dispatch energy keeps ingredients in CPU");cpu.cancelJob();h.succeed();
    });}
    @GameTest(template="empty",batch="workbench_remote",timeoutTicks=400)
    public static void conjugateRemoteActuallyDispatchesAndRecovers(GameTestHelper h){ready(h,false,true,f->{
        var cpu=nativeJob(h,f,4);tick(f,cpu);delivered(h,f,cpu);finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_remote_instant",timeoutTicks=400)
    public static void conjugateRemoteExactInstantActuallyDispatches(GameTestHelper h){ready(h,false,true,f->{
        var cpu=exactJob(h,f,ExactCount.of(16));immediate(cpu);tick(f,cpu);delivered(h,f,cpu);finish(h,f,cpu,16);
    });}
    @GameTest(template="empty",batch="workbench_matrix_native",timeoutTicks=400)
    public static void integratedMatrixUsesOwnRealCrafting(GameTestHelper h){matrix(h,false);}
    @GameTest(template="empty",batch="workbench_matrix_exact",timeoutTicks=400)
    public static void integratedMatrixExactInstantUsesOwnRealCrafting(GameTestHelper h){matrix(h,true);}
    private static void matrix(GameTestHelper h,boolean exact){
        if(!net.neoforged.fml.ModList.get().isLoaded("extendedae")){h.succeed();return;}
        ready(h,true,f->{
            var cpu=exact?exactJob(h,f,ExactCount.of(16)):nativeJob(h,f,4);if(exact)immediate(cpu);
            tick(f,cpu);
            h.assertTrue(cpu.isBusy()&&f.stored.get(PLANK)==0&&cpu.craftingLogic.getWaitingFor(PLANK)>0,"Matrix receives physical work and CPU waits for its result");
            finish(h,f,cpu,16);
        });
    }
    @GameTest(template="empty",batch="workbench_containers",timeoutTicks=400)
    public static void instantCakeReturnsRealBuckets(GameTestHelper h){cake(h,false);}
    @GameTest(template="empty",batch="workbench_exact_containers",timeoutTicks=400)
    public static void exactInstantCakeReturnsRealBuckets(GameTestHelper h){cake(h,true);}
    private static void cake(GameTestHelper h,boolean exact){ready(h,f->{
        var gridItems=List.of(Items.MILK_BUCKET,Items.MILK_BUCKET,Items.MILK_BUCKET,Items.SUGAR,Items.EGG,Items.SUGAR,Items.WHEAT,Items.WHEAT,Items.WHEAT);
        var stacks=gridItems.stream().map(ItemStack::new).toArray(ItemStack[]::new);
        var input=CraftingInput.ofPositioned(3,3,List.of(stacks)).input();
        var recipe=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
        var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,stacks,new ItemStack(Items.CAKE),false,false);
        var provider=f.provider.getLogic();provider.getPatternInv().setItemDirect(1,encoded);provider.updatePatterns();
        var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());var used=new KeyCounter();
        for(var item:gridItems)used.add(AEItemKey.of(item),1);
        f.stored.addAll(used);var cake=AEItemKey.of(Items.CAKE);var grid=f.port.mainNode().getGrid();
        if(exact){
            var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),cake,ExactCount.of(1));
            h.assertTrue(ExactCpuJob.submit(f.port.craftingCpu().cluster,grid,plan,IActionSource.empty()).successful(),"Exact cake job admitted");
        }else{
            var plan=new CraftingPlan(new GenericStack(cake,1),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
            h.assertTrue(f.port.craftingCpu().cluster.submitJob(grid,plan,IActionSource.empty(),null).successful(),"Cake job admitted");
        }
        var cpu=f.port.craftingCpu().tasks().getLast().cluster;immediate(cpu);tick(f,cpu);
        h.assertTrue(assembler(h,f).getInternalInventory().getStackInSlot(0).is(Items.MILK_BUCKET)&&f.stored.get(cake)==0,"Cake milk actually enters assembler");
        h.succeedWhen(()->{
            h.assertTrue(!cpu.isBusy(),"Cake machine completed");cpu.craftingLogic.storeItems();
            h.assertTrue(f.stored.get(cake)==1&&f.stored.get(AEItemKey.of(Items.BUCKET))==3,"Real recipe produces cake and all three buckets");
            for(var item:gridItems)h.assertTrue(f.stored.get(AEItemKey.of(item))==0,"Cake ingredients consumed once");
        });
    });}
    @GameTest(template="empty",batch="workbench_nested",timeoutTicks=500)
    public static void nestedInstantReturnsIntermediatesFromMachine(GameTestHelper h){ready(h,f->{
        var stacks=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));stacks.set(0,new ItemStack(Items.OAK_PLANKS));stacks.set(3,new ItemStack(Items.OAK_PLANKS));
        var input=CraftingInput.ofPositioned(3,3,stacks).input();var recipe=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
        var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,stacks.toArray(ItemStack[]::new),new ItemStack(Items.STICK,4),false,false);
        f.provider.getLogic().getPatternInv().setItemDirect(1,encoded);f.provider.getLogic().updatePatterns();var stick=AEItemKey.of(Items.STICK);
        var used=new KeyCounter();used.set(LOG,2);var tasks=new LinkedHashMap<IPatternDetails,Long>();tasks.put(f.pattern,2L);tasks.put(PatternDetailsHelper.decodePattern(encoded,h.getLevel()),4L);
        var plan=new CraftingPlan(new GenericStack(stick,16),64,false,false,used,new KeyCounter(),new KeyCounter(),tasks);
        h.assertTrue(f.port.craftingCpu().cluster.submitJob(f.port.mainNode().getGrid(),plan,IActionSource.empty(),null).successful(),"Nested job admitted");
        var cpu=f.port.craftingCpu().tasks().getLast().cluster;immediate(cpu);tick(f,cpu);h.assertTrue(physicalLogs(h,f)==1,"First dependency physically dispatched");
        h.succeedWhen(()->{h.assertTrue(!cpu.isBusy(),"Nested job finished");cpu.craftingLogic.storeItems();h.assertTrue(f.stored.get(stick)==16&&f.stored.get(PLANK)==0&&f.stored.get(LOG)==999998,"Intermediate planks return through CPU to real stick recipe without duplication");});
    });}
}
