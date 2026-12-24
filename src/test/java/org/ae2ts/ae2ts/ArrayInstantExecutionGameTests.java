package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.*;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.menu.me.crafting.CraftingCPUMenu;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.spatial.SpatialStructure;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArrayInstantExecutionGameTests {
    private static final AEItemKey DIAMOND=AEItemKey.of(Items.DIAMOND), PRINT=AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT);
    private static void configure(GameTestHelper h,AccessPortBlockEntity port,int core,int instant) {
        var level=h.getLevel();
        level.setBlock(TimeCoreAssembly.center(port.getBlockPos()),TimeCoreAssembly.CORES.get(core).block().get().defaultBlockState(),2);
        var cells=TimeCubeUnitControl.cells(port.getBlockPos());
        for(int i=0;i<cells.size();i++)level.setBlock(cells.get(i),(i<instant?AeUnitRegistration.INSTANT_EXECUTION.block().get()
                :i==18?TimeUnitRegistration.MEMORY.block().get():i==19?TimeUnitRegistration.PARALLEL.block().get()
                :TimeUnitRegistration.MEMORY.block().get()).defaultBlockState(),2);
    }
    @GameTest(template="empty",batch="instant_structure",timeoutTicks=150)
    public static void allCoreCountsFacesAndSpatialWhitelist(GameTestHelper h) {
        var port=EulerTimeArrayGameTests.build(h);
        for(int core=0;core<4;core++)for(int count=0;count<=20;count++) {
            configure(h,port,core,count);
            boolean expected=count==0||(core>=2&&count<=4);
            h.assertTrue(TimeCubeAssembly.complete(h.getLevel(),port.getBlockPos())==expected,"Real head rule core="+core+" units="+count);
            h.assertTrue(TimeCubeAssembly.instantUnits(h.getLevel(),port.getBlockPos())==count,"Only actual configurable cells count");
        }
        configure(h,port,3,4);
        var center=TimeCoreAssembly.center(port.getBlockPos());
        for(var direction:Direction.values()) {
            var face=center.relative(direction);
            h.getLevel().setBlock(face,AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
            h.assertTrue(!TimeCubeAssembly.complete(h.getLevel(),port.getBlockPos()),"All six entropy faces remain mandatory");
            h.getLevel().setBlock(face,TimeUnitRegistration.ENTROPY_REDUCTION.block().get().defaultBlockState(),2);
        }
        h.getLevel().setBlock(center.above(5),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        h.assertTrue(TimeCubeAssembly.instantUnits(h.getLevel(),port.getBlockPos())==4&&TimeCubeAssembly.complete(h.getLevel(),port.getBlockPos()),"Nearby units never grant extra permission");
        for(boolean face:new boolean[]{false,true})h.assertTrue(!SpatialStructure.allowed(AeUnitRegistration.INSTANT_EXECUTION.block().get(),face),"Spatial structure no longer accepts instant units");
        var missing=TimeCubeUnitControl.cells(port.getBlockPos()).get(10);
        h.getLevel().setBlock(missing,Blocks.AIR.defaultBlockState(),2);
        h.assertTrue(!TimeCubeAssembly.complete(h.getLevel(),port.getBlockPos()),"All twenty cells still required");h.succeed();
    }
    private record Fixture(AccessPortBlockEntity port,IPatternDetails pattern,KeyCounter storage,PatternProviderBlockEntity provider,
                           net.minecraft.server.level.ServerPlayer player,CraftingCPUCluster ordinary){}
    private static void ready(GameTestHelper h,java.util.function.Consumer<Fixture> test) {
        var port=EulerTimeArrayGameTests.build(h);var origin=port.getBlockPos();
        h.getLevel().setBlock(origin.offset(2,0,0),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
        h.getLevel().setBlock(origin.offset(3,0,0),AEBlocks.INSCRIBER.block().defaultBlockState(),3);
        h.getLevel().setBlock(origin.offset(1,0,1),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState(),3);
        var once=new boolean[1];h.runAtTickTime(90,()->{
            if(once[0])return;once[0]=true;
            var grid=port.mainNode().getGrid();port.refreshCubeAnimation();port.craftingCpu().refresh();
            var stored=new KeyCounter();stored.set(DIAMOND,30000);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Instant array finite inventory");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource source){long taken=Math.min(n,stored.get(key));if(mode==Actionable.MODULATE)stored.remove(key,taken);return taken;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource source){long accepted=Math.min(n,Long.MAX_VALUE-stored.get(key));if(mode==Actionable.MODULATE)stored.add(key,accepted);return accepted;}
            }));
            var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(DIAMOND,1)),List.of(new GenericStack(PRINT,1)));
            var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());
            var provider=(PatternProviderBlockEntity)h.getLevel().getBlockEntity(origin.offset(2,0,0));
            provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
            ((InscriberBlockEntity)h.getLevel().getBlockEntity(origin.offset(3,0,0))).getInternalInventory().setItemDirect(0,AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            var player=GameTestPlayers.create(h);player.setPos(origin.getCenter());
            var admitted=new boolean[1];h.runAfterDelay(4,()->{
                if(admitted[0])return;admitted[0]=true;
                var ordinary=grid.getCraftingService().getCpus().stream().filter(c->c instanceof CraftingCPUCluster
                        &&!(((TimeArrayCpuBridge)c).ae2ts$arrayHost()!=null)).map(c->(CraftingCPUCluster)c).findFirst().orElseThrow();
                test.accept(new Fixture(port,pattern,stored,provider,player,ordinary));
            });
        });
    }
    private static CraftingPlan plan(Fixture f,int count) {
        var inputs=new KeyCounter();inputs.set(DIAMOND,count);
        return new CraftingPlan(new GenericStack(PRINT,count),64,false,false,inputs,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,(long)count));
    }
    private static CraftingCPUCluster submit(GameTestHelper h,Fixture f,int count) {
        h.assertTrue(f.port.craftingCpu().cluster.submitJob(f.port.mainNode().getGrid(),plan(f,count),IActionSource.empty(),null).successful(),"Array accepts real finite plan");
        var cpu=f.port.craftingCpu().tasks().getLast().cluster;cpu.craftingLogic.setJobSuspended(true);return cpu;
    }
    private static CraftingCPUMenu menu(Fixture f,CraftingCPUCluster cpu) {
        var menu=new CraftingCPUMenu(CraftingCPUMenu.TYPE,47,f.player.getInventory(),f.port);
        MachineReflection.call(menu,"setCPU",cpu);f.player.containerMenu=menu;menu.broadcastChanges();return menu;
    }
    private static boolean visible(CraftingCPUMenu menu){return ((ImmediateExecutionMenu)menu).ae2ts$canExecuteImmediately();}
    private static void verifySync(GameTestHelper h,Fixture f,CraftingCPUMenu menu) {
        var copy=new CraftingCPUMenu(CraftingCPUMenu.TYPE,47,f.player.getInventory(),f.port);
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try {
            new appeng.menu.guisync.DataSynchronization(menu).writeFull(buffer);
            var fields=new it.unimi.dsi.fastutil.shorts.ShortOpenHashSet();
            new appeng.menu.guisync.DataSynchronization(copy).readUpdate(buffer,fields);
            h.assertTrue(fields.contains((short)30001)&&visible(copy)==visible(menu),"Real AE sync codec carries button permission field to receiving menu");
        }finally{buffer.release();}
    }
    private static void click(Fixture f){ImmediateExecutionNetwork.handle(f.player,new ImmediateExecutionNetwork.ExecuteNow(47,-1));}
    private static void finish(GameTestHelper h,Fixture f) {
        f.player.containerMenu=f.player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(f.player);h.succeed();
    }
    @GameTest(template="empty",batch="instant_permission",timeoutTicks=180)
    public static void taskScopedMenuForgedRequestAndImmediateInvalidation(GameTestHelper h){ready(h,f->{
        var cpu=submit(h,f,10000);var bridge=(ImmediateExecutionBridge)cpu.craftingLogic;var menu=menu(f,cpu);
        h.assertTrue(!visible(menu)&&!ImmediateExecutionAccess.allowed(cpu),"Euler alone does not unlock");
        click(f);bridge.ae2ts$requestImmediateExecution();ImmediateExecution.start(cpu.craftingLogic,List.of());ImmediateExecution.tick(cpu.craftingLogic);
        h.assertTrue(!bridge.ae2ts$isImmediateExecutionRequested()&&cpu.craftingLogic.getStored(DIAMOND)==10000&&f.storage.get(PRINT)==0,"Forged and direct calls cannot bypass modules");
        for(int count=0;count<=4;count++) {
            configure(h,f.port,3,count);menu.broadcastChanges();
            h.assertTrue(visible(menu)==(count==4),"Menu uses real exact-four count="+count);
            verifySync(h,f,menu);
        }
        for(int core=0;core<4;core++) {
            configure(h,f.port,core,4);menu.broadcastChanges();
            h.assertTrue(visible(menu)==(core>=2),"Core rule synced to menu index="+core);
        }
        configure(h,f.port,3,4);menu.broadcastChanges();h.assertTrue(visible(menu),"Repair works in the same tick");
        configure(h,f.port,3,5);menu.broadcastChanges();h.assertTrue(!visible(menu)&&!f.port.cubeAnimationFormed(),"Fifth unit immediately invalidates structure and permission");
        configure(h,f.port,3,4);menu.broadcastChanges();
        var shell=RecursiveTimeEntropyBlueprint.cells().getFirst();var shellPos=f.port.getBlockPos().offset(shell.offset());
        h.getLevel().setBlock(shellPos,Blocks.AIR.defaultBlockState(),2);menu.broadcastChanges();
        h.assertTrue(!visible(menu),"Shell break invalidates permission immediately");
        h.getLevel().setBlock(shellPos,shell.block().defaultBlockState(),2);menu.broadcastChanges();
        h.assertTrue(visible(menu),"Shell repair restores permission in same tick");
        h.assertTrue(!ImmediateExecutionAccess.allowed(f.port.craftingCpu().cluster),"Pool entry is not a task");
        h.assertTrue(f.ordinary.submitJob(f.port.mainNode().getGrid(),plan(f,10000),IActionSource.empty(),null).successful(),"Ordinary CPU shares this exact network");
        f.ordinary.craftingLogic.setJobSuspended(true);MachineReflection.call(menu,"setCPU",f.ordinary);menu.broadcastChanges();
        ((ImmediateExecutionBridge)f.ordinary.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.tick(f.ordinary.craftingLogic);
        h.assertTrue(!visible(menu)&&!ImmediateExecutionAccess.allowed(f.ordinary)&&f.ordinary.craftingLogic.getStored(DIAMOND)==10000,"Same-network ordinary job cannot inherit permission");
        cpu.cancelJob();f.ordinary.cancelJob();finish(h,f);
    });}
    @GameTest(template="empty",batch="instant_native",timeoutTicks=180)
    public static void reversalNativeClickProducesExactlyTenThousand(GameTestHelper h){ready(h,f->{
        configure(h,f.port,2,4);f.port.refreshCubeAnimation();
        var cpu=submit(h,f,10000);var menu=menu(f,cpu);h.assertTrue(visible(menu),"Reversal child displays execute button");
        click(f);
        h.assertTrue(!cpu.isBusy()&&f.storage.get(PRINT)==10000&&f.storage.get(DIAMOND)==20000,"Authorized packet settles real recipe and finite material count");
        var checked=new boolean[1];h.runAfterDelay(8,()->{if(checked[0])return;checked[0]=true;
            h.assertTrue(f.storage.get(PRINT)==10000,"No delayed duplicate machine outputs");menu.broadcastChanges();
            h.assertTrue(!visible(menu),"Finished task loses button");finish(h,f);
        });
    });}
    @GameTest(template="empty",batch="instant_exclusive_dispatch",timeoutTicks=180)
    public static void immediateRequestOwnsAllNativeDispatchUntilComplete(GameTestHelper h){ready(h,f->{
        configure(h,f.port,2,4);f.port.refreshCubeAnimation();var cpu=submit(h,f,10000);var logic=cpu.craftingLogic;
        var bridge=(ImmediateExecutionBridge)logic;bridge.ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(PRINT));
        h.assertTrue(ImmediateExecution.holdDispatch(logic,f.pattern),"Ordinary native CPU dispatch is held while immediate scheduler owns the order");
        ImmediateExecution.tick(logic);
        h.assertTrue(!cpu.isBusy()&&f.storage.get(PRINT)==10000&&f.storage.get(DIAMOND)==20000,
                "Exclusive immediate scheduler completes all available work without a competing CPU dispatch");finish(h,f);
    });}
    @GameTest(template="empty",batch="instant_persistence",timeoutTicks=180)
    public static void disabledRequestPersistsAndExactLedgerResumes(GameTestHelper h){ready(h,f->{
        configure(h,f.port,3,4);f.port.refreshCubeAnimation();
        var exact=ExactCraftingPlanner.plan(f.port.mainNode().getGrid(),IActionSource.empty(),h.getLevel(),PRINT,ExactCount.of(10000));
        h.assertTrue(ExactCpuJob.submit(f.port.craftingCpu().cluster,f.port.mainNode().getGrid(),exact,IActionSource.empty()).successful(),"Real exact order admitted");
        var cpu=f.port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;
        logic.setJobSuspended(true);var bridge=(ImmediateExecutionBridge)logic;
        bridge.ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(PRINT));
        var id=logic.getLastLink().getCraftingID();
        configure(h,f.port,3,3);ImmediateExecution.tick(logic);
        h.assertTrue(!bridge.ae2ts$isImmediateExecutionRequested()&&!ExactImmediate.pending(logic,f.pattern)
                &&ExactCpuJob.get(cpu).remaining.compareTo(ExactCount.of(10000))==0&&f.storage.get(PRINT)==0,"Removing fourth unit immediately blocks native and exact paths");
        var saved=new CompoundTag();cpu.writeToNBT(saved,h.getLevel().registryAccess());
        h.assertTrue(saved.hasUUID("Ae2tsImmediateJob")&&saved.getUUID("Ae2tsImmediateJob").equals(id)
                &&saved.contains("Ae2tsImmediateQueue"),"Disabled request and queue are preserved in real CPU NBT");
        cpu.readFromNBT(saved,h.getLevel().registryAccess());
        h.assertTrue(logic.getLastLink().getCraftingID().equals(id)&&!bridge.ae2ts$isImmediateExecutionRequested(),"Reload cannot grant permission while unit missing");
        configure(h,f.port,0,4);ImmediateExecution.tick(logic);
        h.assertTrue(!ImmediateExecutionAccess.allowed(cpu)&&f.storage.get(PRINT)==0,"Unsupported replacement core denies request");
        configure(h,f.port,3,4);h.assertTrue(bridge.ae2ts$isImmediateExecutionRequested(),"Restored eligible structure resumes same request UUID");
        ImmediateExecution.tick(logic);
        h.assertTrue(!cpu.isBusy()&&f.storage.get(PRINT)==10000&&f.storage.get(DIAMOND)==20000,"Exact ledger completes without material loss or duplication");
        finish(h,f);
    });}
    @GameTest(template="empty",batch="instant_symbolic",timeoutTicks=180)
    public static void eulerSymbolicInstantRequiresLiveInfiniteSource(GameTestHelper h){ready(h,f->{
        configure(h,f.port,3,4);f.port.refreshCubeAnimation();var available=new boolean[]{true};
        var returned=new java.util.HashMap<AEKey,ExactCount>();var grid=f.port.mainNode().getGrid();
        grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
            public Component getDescription(){return Component.literal("Real infinite source for symbolic instant");}
            public void getAvailableStacks(KeyCounter out){if(available[0])out.set(DIAMOND,Long.MAX_VALUE);}
            public long extract(AEKey key,long n,Actionable mode,IActionSource src){return available[0]&&key.equals(DIAMOND)?n:0;}
            public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(!key.equals(PRINT))return 0;if(mode==Actionable.MODULATE)ExactCpuJob.add(returned,key,ExactCount.of(n));return n;}
        }));
        var amount=ExactCount.of(OrderAmount.parse("1e65536"));
        var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),PRINT,amount);
        h.assertTrue(ExactCpuJob.submit(f.port.craftingCpu().cluster,grid,plan,IActionSource.empty()).successful(),"Euler admits full symbolic plan");
        var cpu=f.port.craftingCpu().tasks().getFirst().cluster;var logic=cpu.craftingLogic;var job=ExactCpuJob.get(cpu);
        var bridge=(ImmediateExecutionBridge)logic;bridge.ae2ts$requestImmediateExecution();ImmediateExecution.start(logic,List.of(PRINT));
        available[0]=false;ImmediateExecution.tick(logic);
        h.assertTrue(job.remaining.compareTo(amount)==0,"Removing actual infinite source blocks symbolic settlement");
        available[0]=true;
        var checked=new boolean[1];h.runAfterDelay(4,()->{if(checked[0])return;checked[0]=true;
            ImmediateExecution.tick(logic);
            var held=job.inventory.getOrDefault(PRINT,ExactCount.ZERO);
            var physical=logic.getInventory().list.get(PRINT);
            var total=returned.getOrDefault(PRINT,ExactCount.ZERO).add(held).add(physical).add(f.storage.get(PRINT));
            h.assertTrue(job.remaining.isZero()&&total.compareTo(amount)==0,"Actual array settles symbolic count: remainingZero="+job.remaining.isZero()+" conservation="+total.compareTo(amount)+" tasks="+job.tasks.size()+" recovering="+job.recovering);
            cpu.cancelJob();finish(h,f);
        });
    });}
}
