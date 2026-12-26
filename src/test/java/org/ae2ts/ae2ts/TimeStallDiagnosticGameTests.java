package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.GridHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.crafting.CraftingPlan;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.mixin.*;

/** Measure genuine finite Euler handoffs and verify the real machine's durable material ownership. */
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class TimeStallDiagnosticGameTests {
    @GameTest(template="empty",batch="stall_factory",timeoutTicks=450)
    public static void factoryLargeNativeOrder(GameTestHelper h){run(h,false,false);}
    @GameTest(template="empty",batch="stall_hollow",timeoutTicks=450)
    public static void hollowLargeNativeOrder(GameTestHelper h){run(h,true,false);}
    @GameTest(template="empty",batch="stall_factory_exact",timeoutTicks=450)
    public static void factoryExactBatchCompletes(GameTestHelper h){run(h,false,true);}
    @GameTest(template="empty",batch="stall_hollow_exact",timeoutTicks=450)
    public static void hollowExactBatchCompletes(GameTestHelper h){run(h,true,true);}
    private static void run(GameTestHelper h,boolean hollow,boolean exact){
        long amount=exact?65536:10_000_000;
        var level=h.getLevel();var port=EulerTimeArrayGameTests.build(h);
        var near=port.getBlockPos().east(160);var pos=new BlockPos(near.getX(),100,near.getZ());
        for(int x=(pos.getX()-30)>>4;x<=(pos.getX()+30)>>4;x++)for(int z=(pos.getZ()-55)>>4;z<=(pos.getZ()+55)>>4;z++){level.setChunkForced(x,z,true);level.getChunk(x,z);}
        if(hollow){
            for(int y=0;y<49;y++)for(int d=0;d<49;d++)for(int x=-24;x<=24;x++)level.setBlock(new org.ae2ts.ae2ts.hollow.HollowStructure.Cell(x,y,d,Blocks.AIR).at(pos,Direction.NORTH),Blocks.AIR.defaultBlockState(),2);
            for(var c:org.ae2ts.ae2ts.hollow.HollowBlueprint.legacy().cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),2);
        }else for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),c.block().defaultBlockState(),2);
        var machine=level.getBlockEntity(pos);
        var provider=hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)machine).provider():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)machine).provider();
        level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var in=AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:time_crystal_block")));
        var out=AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:time_injected_crystal_block")));
        var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(in,1)),List.of(new GenericStack(out,1))),level);
        provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());provider.getLogic().updatePatterns();
        h.runAtTickTime(100,()->{
            h.assertTrue(hollow?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)machine).formed():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)machine).formed(),"Real machine formed");
            GridHelper.createConnection(provider.getMainNode().getNode(),port.mainNode().getNode());
            var grid=port.mainNode().getGrid();var stock=new KeyCounter();stock.set(in,amount);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Video diagnosis finite source");}
                public void getAvailableStacks(KeyCounter to){to.addAll(stock);}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
            }));
            h.runAfterDelay(10,()->{
                var receiver=(EulerBatchDispatch.Receiver)provider.getLogic();
                var invalid=new KeyCounter();invalid.set(in,2);
                h.assertTrue(receiver.pushCopies(pattern,new KeyCounter[]{invalid},2)==2&&invalid.get(in)==2,"Two-copy template rejected without touching caller input");
                h.assertTrue(receiver.pushCopies(pattern,new KeyCounter[]{invalid},Long.MAX_VALUE)==Long.MAX_VALUE,"Overflowing template rejected before handing off");
                provider.getLogic().getConfigManager().putSetting(appeng.api.config.Settings.LOCK_CRAFTING_MODE,appeng.api.config.LockCraftingMode.LOCK_WHILE_LOW);
                h.assertTrue(receiver.capacity(pattern)==0,"Redstone-locked provider refuses batches");
                provider.getLogic().getConfigManager().putSetting(appeng.api.config.Settings.LOCK_CRAFTING_MODE,appeng.api.config.LockCraftingMode.NONE);
                h.assertTrue(machine.saveWithoutMetadata(level.registryAccess()).getCompound("TierNetworkWork").getList("Tasks",10).isEmpty(),"Rejected offers create no machine work");
                port.refreshCubeAnimation();port.craftingCpu().refresh();var used=new KeyCounter();used.set(in,amount);
                if(exact){
                    var plan=new org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlan(out,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(amount),org.ae2ts.ae2ts.crafting.amount.ExactCount.of(64),
                        Map.of(in,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(amount)),Map.of(),Map.of(),Map.of(pattern,org.ae2ts.ae2ts.crafting.amount.ExactCount.of(amount)),Map.of(),false);
                    h.assertTrue(port.craftingCpu().submitExact(grid,plan,IActionSource.empty()).successful(),"Exact finite order admitted");
                }else h.assertTrue(port.craftingCpu().submit(grid,new CraftingPlan(new GenericStack(out,amount),64,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,amount)),IActionSource.empty(),null).successful(),"Ten million finite native order admitted");
                var cpu=port.craftingCpu().tasks().getLast().cluster;
                if(exact){
                    org.ae2ts.ae2ts.crafting.amount.ExactCpuJob.get(cpu).dispatch(cpu.craftingLogic,1);
                    var saved=machine.saveWithoutMetadata(level.registryAccess());machine.loadWithComponents(saved,level.registryAccess());
                    h.assertTrue(saved.getCompound("TierNetworkWork").getList("Tasks",10).size()==1,"Exact batch lives in one durable real machine task");
                    h.runAfterDelay(40,()->{h.assertTrue(!cpu.isBusy()&&stock.get(out)==amount&&stock.get(in)==0,"Exact real machine completes and returns 65536 exactly after NBT restore");h.succeed();});return;
                }
                var data=(ExecutingCraftingJobAccessor)((CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
                long before=data.ae2ts$getWaitingFor().list.get(out),start=System.nanoTime();
                // AE's normal tick repeats executeCrafting until the pool's operation window is spent.
                int pushes=0;
                while(pushes<65536){
                    int n=cpu.craftingLogic.executeCrafting(65536-pushes,(appeng.me.service.CraftingService)grid.getCraftingService(),grid.getEnergyService(),level);
                    if(n==0)break;pushes+=n;
                }
                long nanos=System.nanoTime()-start, waiting=data.ae2ts$getWaitingFor().list.get(out)-before;
                var tasks=machine.saveWithoutMetadata(level.registryAccess()).getCompound("TierNetworkWork").getList("Tasks",10);
                long material=0;for(var raw:tasks){var row=(net.minecraft.nbt.CompoundTag)raw;for(var stack:row.getList("Materials",10)){var s=GenericStack.readTag(level.registryAccess(),(net.minecraft.nbt.CompoundTag)stack);if(s!=null&&s.what().equals(in))material+=s.amount();}}
                System.out.println("STALL_DIAGNOSTIC "+(hollow?"hollow":"factory")+" calls="+pushes+" wallMs="+nanos/1_000_000d+" cpuWaiting="+waiting+" machineMaterials="+material+" taskRows="+tasks.size());
                h.assertTrue(pushes==1&&waiting==amount&&material==amount,"One real batch replaces millions of individual calls and owns all material");
                if(net.neoforged.fml.ModList.get().isLoaded("ae2utility")){
                    var tracked=provider.saveWithoutMetadata(level.registryAccess()).getList("ae2utility_pending_outputs",10);long pending=0;
                    for(var raw:tracked){var value=GenericStack.readTag(level.registryAccess(),(net.minecraft.nbt.CompoundTag)raw);if(value!=null&&value.what().equals(out))pending+=value.amount();}
                    h.assertTrue(pending==amount,"AE2Utility receives the full accepted batch output notification: "+pending);
                }
                h.runAfterDelay(15,()->{
                    long returned=cpu.craftingLogic.getInventory().list.get(out)+stock.get(out);
                    h.assertTrue(returned>0,"Actual inherited recipe returns real output after dispatch");
                    System.out.println("STALL_DIAGNOSTIC returned="+returned+" after15ticks "+(hollow?"hollow":"factory"));
                    cpu.cancelJob();h.succeed();
                });
            });
        });
    }
}
