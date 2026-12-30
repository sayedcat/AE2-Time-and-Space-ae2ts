package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.me.service.CraftingService;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.assembly.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration;
import static org.ae2ts.ae2ts.CpuFillGameTests.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public class ProcessingBatchGameTests {
    private static final BlockPos CPU = new BlockPos(2,1,1), PROVIDER = new BlockPos(3,1,1), TARGET = PROVIDER.above();

    @GameTest(template="empty",timeoutTicks=220,batch="real_provider_bulk")
    public static void exactPartialAndCancel(GameTestHelper h) { setup(h, false, false, false, false); }
    @GameTest(template="empty",timeoutTicks=220,batch="real_provider_bulk")
    public static void nativeFullSlots(GameTestHelper h) { setup(h, false, true, false, false); }
    @GameTest(template="empty",timeoutTicks=220,batch="real_provider_bulk")
    public static void blockingModeHonored(GameTestHelper h) { setup(h, false, false, true, false); }
    @GameTest(template="empty",timeoutTicks=220,batch="real_provider_bulk")
    public static void sharedInputSlots(GameTestHelper h) { setup(h, false, false, false, true); }
    @GameTest(template="empty",timeoutTicks=220,batch="real_provider_bulk")
    public static void infiniteToAssembly(GameTestHelper h) { setup(h, true, false, false, false); }

    @GameTest(template="empty",timeoutTicks=180,batch="real_provider_single")
    public static void repeatedInputRetainsNativeQuantities(GameTestHelper h) { single(h,false); }
    @GameTest(template="empty",timeoutTicks=180,batch="real_provider_single")
    public static void lockUntilResultSendsOnlyOneRecipe(GameTestHelper h) { single(h,true); }

    static void single(GameTestHelper h,boolean locked){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(CPU,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(PROVIDER,AEBlocks.PATTERN_PROVIDER.block());
        h.setBlock(TARGET,Blocks.CHEST);
        h.runAtTickTime(70,()->{
            var cpu=((CraftingBlockEntity)h.getBlockEntity(CPU)).getCluster();
            var provider=((PatternProviderBlockEntity)h.getBlockEntity(PROVIDER)).getLogic();
            if(locked)provider.getConfigManager().putSetting(Settings.LOCK_CRAFTING_MODE,LockCraftingMode.LOCK_UNTIL_RESULT);
            var inputs=locked?List.of(new GenericStack(LOG,2)):List.of(new GenericStack(LOG,1),new GenericStack(LOG,1));
            var card=PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(PLANK,8)));
            provider.getPatternInv().setItemDirect(0,card);
            provider.updatePatterns();
            var pattern=PatternDetailsHelper.decodePattern(card,h.getLevel());
            var items=stock(cpu,128);
            h.runAfterDelay(8,()->{
                var plan=new ExactCraftingPlan(PLANK,ExactCount.of(512),ExactCount.of(64),
                        Map.of(LOG,ExactCount.of(128)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(64)),Map.of(),false);
                h.assertTrue(ExactCpuJob.submit(cpu,cpu.getGrid(),plan,IActionSource.empty()).successful(),"Single order admitted");
                var job=ExactCpuJob.get(cpu);
                var chest=(ChestBlockEntity)h.getBlockEntity(TARGET);
                h.assertTrue(job.dispatch(cpu.craftingLogic,1)==1&&job.lastDispatchCopies()==1
                        &&chest.getItem(0).getCount()==2&&ExactCpuJob.display(job.waiting.get(PLANK))==8,
                        "One unscaled recipe consumes two logs and waits for eight planks");
                if(locked)h.assertTrue(job.dispatch(cpu.craftingLogic,1)==0&&chest.getItem(0).getCount()==2,
                        "Second submission waits for the result");
                cpu.cancelJob();
                h.runAfterDelay(6,()->{h.assertTrue(items.get(LOG)==126,"Cancel refunds only unused logs");h.succeed();});
            });
        });
    }

    @GameTest(template="empty",timeoutTicks=240,batch="mek_bulk")
    public static void extendedToCrushingFactory(GameTestHelper h) {
        if (!ModList.get().isLoaded("mekanism") || !ModList.get().isLoaded("extendedae")) { h.succeed(); return; }
        var level=h.getLevel();
        var target=h.absolutePos(TARGET);
        var cpuPos=h.absolutePos(CPU);
        level.setBlock(cpuPos,SpacetimeCraftingRegistration.BLOCK.get().defaultBlockState(),3);
        level.setBlock(cpuPos.west(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(target,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:ultimate_crushing_factory")).defaultBlockState(),3);
        var iron=AEItemKey.of(Items.IRON_INGOT);
        var dust=AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mekanism:dust_iron")));
        h.runAtTickTime(35,()->{
            // setBlock skips the machine item's default side configuration.
            try {
                var config=MachineReflection.call(level.getBlockEntity(target),"getConfig");
                var item=Class.forName("mekanism.common.lib.transmitter.TransmissionType").getField("ITEM").get(null);
                var input=Class.forName("mekanism.common.tile.component.config.DataType").getField("INPUT").get(null);
                var bottom=Class.forName("mekanism.api.RelativeSide").getField("BOTTOM").get(null);
                MachineReflection.call(MachineReflection.call(config,"getConfig",item),"setDataType",input,bottom);
                MachineReflection.call(config,"sideChanged",item,bottom);
            } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
            for(var side:net.minecraft.core.Direction.values()){
                var handler=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,target,side);
                if(handler==null)continue;
                int room=0;
                for(int i=0;i<handler.getSlots();i++)room+=64-handler.insertItem(i,iron.toStack(64),true).getCount();
                if(room<2)continue;
                int expected=room;
                var inlet=target.relative(side);
                level.setBlock(inlet,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("extendedae:ex_pattern_provider")).defaultBlockState(),3);
                h.runAfterDelay(20,()->{
                    var be=(PatternProviderBlockEntity)level.getBlockEntity(inlet);
                    var cpu=((CraftingBlockEntity)level.getBlockEntity(cpuPos)).getCluster();
                    if(be.getMainNode().getGrid()!=cpu.getGrid())
                        appeng.api.networking.GridHelper.createConnection(cpu.getNode(),be.getMainNode().getNode());
                    var card=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,1)),List.of(new GenericStack(dust,1)));
                    be.getLogic().getPatternInv().setItemDirect(0,card);
                    be.getLogic().updatePatterns();
                    var items=stock(cpu,0);
                    items.set(iron,4096);
                    var pattern=PatternDetailsHelper.decodePattern(card,level);
                    h.runAfterDelay(60,()->{
                        var n=ExactCount.of(4096);
                        var plan=new ExactCraftingPlan(dust,n,ExactCount.of(64),Map.of(iron,n),Map.of(),Map.of(),Map.of(pattern,n),Map.of(),false);
                        h.assertTrue(ExactCpuJob.submit(cpu,cpu.getGrid(),plan,IActionSource.empty()).successful(),"MEK order admitted");
                        var job=ExactCpuJob.get(cpu);
                        int used=job.dispatch(cpu.craftingLogic,1);
                        int stored=0;
                        for(int i=0;i<handler.getSlots();i++)stored+=handler.getStackInSlot(i).getCount();
                        org.slf4j.LoggerFactory.getLogger("ProcessingBatchTest").info("Mekanism expected={} stored={} accepted={} calls={}",
                                expected,stored,job.lastDispatchCopies(),used);
                        h.assertTrue(used==1&&stored==expected&&job.lastDispatchCopies()==expected
                                &&ExactCpuJob.display(job.waiting.get(dust))==expected&&!be.getLogic().isBusy(),"Input slots filled in one dispatch");
                        cpu.cancelJob();
                        h.runAfterDelay(10,()->{h.assertTrue(items.get(iron)==4096-expected,"MEK cancel conservation");h.succeed();});
                    });
                });
                return;
            }
            h.fail("Crushing factory missing a usable iron input");
        });
    }

    static void setup(GameTestHelper h, boolean infinite, boolean nativePlan, boolean blocking, boolean mixed) {
        boolean extended=infinite && ModList.get().isLoaded("extendedae");
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(CPU,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(PROVIDER,extended ? BuiltInRegistries.BLOCK.get(ResourceLocation.parse("extendedae:ex_pattern_provider"))
                : AEBlocks.PATTERN_PROVIDER.block());
        h.setBlock(TARGET,infinite ? SpacetimeAssemblyRegistration.BLOCK.get() : Blocks.CHEST);
        h.runAtTickTime(70,()->{
            var cpu=((CraftingBlockEntity)h.getBlockEntity(CPU)).getCluster();
            var grid=cpu.getGrid();
            var be=(PatternProviderBlockEntity)h.getBlockEntity(PROVIDER);
            var provider=be.getLogic();
            var other=AEItemKey.of(Items.IRON_INGOT);
            var ingredients=new ArrayList<GenericStack>();
            ingredients.add(new GenericStack(LOG,1));
            if(mixed)ingredients.add(new GenericStack(other,2));
            var card=PatternDetailsHelper.encodeProcessingPattern(ingredients,List.of(new GenericStack(PLANK,4)));
            provider.getPatternInv().setItemDirect(0,card);
            provider.updatePatterns();
            var pattern=PatternDetailsHelper.decodePattern(card,h.getLevel());
            if(blocking)provider.getConfigManager().putSetting(Settings.BLOCKING_MODE,YesNo.YES);
            var chest=infinite?null:(ChestBlockEntity)h.getBlockEntity(TARGET);
            if(chest!=null)for(int i=mixed?2:1;i<chest.getContainerSize();i++)chest.setItem(i,new ItemStack(Items.STONE,64));
            if(chest!=null&&!mixed)chest.setItem(0,new ItemStack(Items.OAK_LOG,13));
            long goal=infinite?4096:150;
            var stock=stock(cpu,infinite?0:goal);
            if(mixed)stock.add(other,goal*2);
            var extracted=new long[1];
            if(infinite)grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Counted infinite source");}
                public void getAvailableStacks(KeyCounter out){out.set(LOG,Long.MAX_VALUE);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource source){
                    if(!LOG.equals(key))return 0;
                    if(mode==Actionable.MODULATE)extracted[0]+=n;
                    return n;
                }
            }));
            h.runAfterDelay(8,()->{
                h.assertTrue(provider.getGrid()==grid,"Provider online in same grid");
                if(nativePlan){
                    submit(h,cpu,pattern,goal);
                    int calls=EulerBatchDispatch.nativeDispatch(cpu.craftingLogic,(CraftingService)grid.getCraftingService(),1);
                    h.assertTrue(calls==1&&chest.getItem(0).getCount()==64&&state(cpu).ae2ts$getWaitingFor().list.get(PLANK)==204
                            &&cpu.craftingLogic.getInventory().list.get(LOG)==99,"Native one call exactly 51 copies");
                    cpu.cancelJob();h.succeed();return;
                }
                var n=ExactCount.of(goal);
                var plan=new ExactCraftingPlan(PLANK,n.multiply(4),ExactCount.of(64),
                        mixed?Map.of(LOG,n,other,n.multiply(2)):Map.of(LOG,n),Map.of(),Map.of(),Map.of(pattern,n),
                        Map.of(),false,Map.of(),infinite?Set.of(LOG):Set.of());
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Exact admission");
                var job=ExactCpuJob.get(cpu);
                int used=job.dispatch(cpu.craftingLogic,1);
                long accepted=job.lastDispatchCopies();
                long expected=blocking?0:mixed?32:infinite?4096:51;
                h.assertTrue(accepted==expected&&used==(blocking?0:1)&&!provider.isBusy(),
                        "Copies accepted="+accepted+" expected="+expected+" calls="+used+" target="+be.getClass().getSimpleName());
                h.assertTrue(ExactCpuJob.display(job.waiting.getOrDefault(PLANK,ExactCount.ZERO))==expected*4
                        &&ExactCpuJob.display(job.tasks.getOrDefault(pattern,ExactCount.ZERO))==goal-expected,"Waiting and tasks conserved");
                if(infinite){
                    var assembly=(SpacetimeAssemblyBlockEntity)h.getBlockEntity(TARGET);
                    h.assertTrue(assembly.inventory().getStackInSlot(0).getCount()==4096&&extracted[0]==4096,
                            "4096 real inputs in the assembly unit, charged once");
                    assembly.inventory().setStackInSlot(9,PLANK.toStack(9));
                    if(!assembly.autoOutput())assembly.toggleAutoOutput();
                    if((assembly.outputMask() & 32)==0)assembly.toggleOutputSide(5);
                    org.slf4j.LoggerFactory.getLogger("ProcessingBatchTest").info("{} infinite: accepted={} calls={} drawn={}",
                            be.getClass().getSimpleName(),accepted,used,extracted[0]);
                }else if(mixed){
                    h.assertTrue(chest.getItem(0).getCount()==32&&chest.getItem(1).getCount()==64,"Distinct input slots");
                }else h.assertTrue(chest.getItem(0).getCount()==13+expected,"Partial free space and blocking");
                cpu.cancelJob();
                h.runAfterDelay(6,()->{
                    if(!infinite)h.assertTrue(stock.get(LOG)==goal-expected&&(!mixed||stock.get(other)==2*(goal-expected)),
                            "Only undispatched materials refunded on cancellation");
                    else h.assertTrue(extracted[0]==4096&&stock.get(LOG)==0&&stock.get(PLANK)==9,
                            "No extra infinite extraction/refund, nine items exported through bottom to provider");
                    h.succeed();
                });
            });
        });
    }
}
