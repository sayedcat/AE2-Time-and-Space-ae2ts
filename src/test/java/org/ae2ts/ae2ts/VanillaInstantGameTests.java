package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.*;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.*;
import appeng.crafting.CraftingPlan;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VanillaInstantGameTests {
    private static void run(GameTestHelper h, boolean exact, boolean processor, boolean replacement) {
        run(h,exact,processor,replacement,false);
    }
    private static void run(GameTestHelper h, boolean exact, boolean processor, boolean replacement, boolean bulk) {
        var port=ArrayWorkbenchGameTests.build(h);var level=h.getLevel();var origin=port.getBlockPos();
        for(int i=0;i<4;i++)level.setBlock(TimeCubeUnitControl.cells(origin).get(i),AeUnitRegistration.INSTANT_EXECUTION.block().get().defaultBlockState(),2);
        level.setBlock(origin.west(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
        level.setBlock(origin.west(2),(processor?AEBlocks.INSCRIBER:AEBlocks.MOLECULAR_ASSEMBLER).block().defaultBlockState(),3);
        h.runAtTickTime(95,()->{
            var provider=(PatternProviderBlockEntity)level.getBlockEntity(origin.west());
            var inputs=new KeyCounter();var stored=new KeyCounter();IPatternDetails pattern;AEItemKey output;
            if(processor){
                output=AEItemKey.of(AEItems.ENGINEERING_PROCESSOR);
                inputs.set(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT),bulk?128:64);
                inputs.set(AEItemKey.of(AEItems.SILICON_PRINT),bulk?128:64);inputs.set(AEItemKey.of(Items.REDSTONE),bulk?128:64);
                pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(
                    new GenericStack(AEItemKey.of(AEItems.ENGINEERING_PROCESSOR_PRINT),bulk?128:1),
                    new GenericStack(AEItemKey.of(AEItems.SILICON_PRINT),bulk?128:1),new GenericStack(AEItemKey.of(Items.REDSTONE),bulk?128:1)),
                    List.of(new GenericStack(output,bulk?128:1))),level);
            }else{
                output=AEItemKey.of(Items.OAK_PLANKS);inputs.set(AEItemKey.of(Items.OAK_LOG),64);
                var items=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));items.set(0,new ItemStack(Items.OAK_LOG));
                var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.ofPositioned(3,3,items).input(),level).orElseThrow();
                pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(recipe,items.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false),level);
            }
            provider.getLogic().getPatternInv().setItemDirect(0,pattern.getDefinition().toStack());provider.getLogic().updatePatterns();
            stored.addAll(inputs);var grid=port.mainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Vanilla instant regression");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long take=Math.min(n,stored.get(k));if(a==Actionable.MODULATE)stored.remove(k,take);return take;}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stored.add(k,n);return n;}
            }));
            port.refreshCubeAnimation();port.craftingCpu().refresh();
            if(exact){
                var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),level,output,ExactCount.of(bulk?128:processor?64:256));
                h.assertTrue(ExactCpuJob.submit(port.craftingCpu().cluster,grid,plan,IActionSource.empty()).successful(),"Exact job admitted");
            }else{
                var plan=new CraftingPlan(new GenericStack(output,bulk?128:processor?64:256),64,false,false,inputs,new KeyCounter(),new KeyCounter(),Map.of(pattern,bulk?1L:64L));
                h.assertTrue(port.craftingCpu().cluster.submitJob(grid,plan,IActionSource.empty(),null).successful(),"Native job admitted");
            }
            var cpu=port.craftingCpu().tasks().getLast().cluster;
            if(replacement){
                ((ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.start(cpu.craftingLogic,List.of(output));
                level.removeBlock(origin.west(2),false);
                level.setBlock(origin.west(2),(processor?AEBlocks.INSCRIBER:AEBlocks.MOLECULAR_ASSEMBLER).block().defaultBlockState(),3);
                h.runAfterDelay(5,()->start(h,cpu,stored,inputs,output,processor,bulk));
            }else start(h,cpu,stored,inputs,output,processor,bulk);
        });
    }
    private static void start(GameTestHelper h,CraftingCPUCluster cpu,KeyCounter stored,KeyCounter inputs,AEItemKey output,boolean processor,boolean bulk){
        var grid=cpu.getGrid();
        cpu.craftingLogic.tickCraftingLogic(grid.getEnergyService(),(appeng.me.service.CraftingService)grid.getCraftingService());
        h.assertTrue(cpu.craftingLogic.getWaitingFor(output)>0||stored.get(output)==(bulk?128:processor?64:256),"Real machine has work or already completed before instant request");
        if(bulk){
            var port=((TimeArrayCpuBridge)(Object)cpu).ae2ts$arrayHost().port();
            var machine=(InscriberBlockEntity)h.getLevel().getBlockEntity(port.getBlockPos().west(2));
            for(int i=0;i<110;i++)machine.tickingRequest(machine.getActionableNode(),1);
            h.assertTrue(machine.getInternalInventory().getStackInSlot(3).getCount()==1,"One processor is already pressed before clicking instant");
        }
        ((ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();ImmediateExecution.start(cpu.craftingLogic,List.of(output));
        ImmediateExecution.tick(cpu.craftingLogic);
        if(!processor)h.assertTrue(cpu.craftingLogic.getWaitingFor(output)==0,"Instant assembler output returns to CPU in the same update, waiting="+cpu.craftingLogic.getWaitingFor(output));
        h.runAfterDelay(8,()->{
            if(!cpu.isBusy())cpu.craftingLogic.storeItems();
            h.assertTrue(!cpu.isBusy(),"One request completes 64 operations within eight ticks; output="+stored.get(output)+" waiting="+cpu.craftingLogic.getWaitingFor(output));
            h.assertTrue(stored.get(output)==(bulk?128:processor?64:256),"Exact output count");
            for(var input:inputs)h.assertTrue(stored.get(input.getKey())==0,"Every reserved ingredient consumed exactly once");
            h.succeed();
        });
    }
    @GameTest(template="empty",batch="vanilla_instant_native",timeoutTicks=240)
    public static void nativeAssembler(GameTestHelper h){run(h,false,false,false);}
    @GameTest(template="empty",batch="vanilla_instant_exact",timeoutTicks=240)
    public static void exactAssembler(GameTestHelper h){run(h,true,false,false);}
    @GameTest(template="empty",batch="vanilla_instant_replaced",timeoutTicks=240)
    public static void replacedAssembler(GameTestHelper h){run(h,false,false,true);}
    @GameTest(template="empty",batch="vanilla_instant_processor",timeoutTicks=240)
    public static void nativeProcessor(GameTestHelper h){run(h,false,true,false);}
    @GameTest(template="empty",batch="vanilla_instant_exact_processor",timeoutTicks=240)
    public static void exactProcessor(GameTestHelper h){run(h,true,true,false);}
    @GameTest(template="empty",batch="vanilla_instant_bulk_processor",timeoutTicks=240)
    public static void bufferedProcessor(GameTestHelper h){run(h,false,true,false,true);}
    @GameTest(template="empty",batch="vanilla_instant_exact_bulk_processor",timeoutTicks=240)
    public static void exactBufferedProcessor(GameTestHelper h){run(h,true,true,false,true);}
}
