package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.spacetime.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpacetimeCpuGameTests {
    @GameTest(template="empty",timeoutTicks=180)
    public static void physicalCpuExactHugeOrder(GameTestHelper h){InfiniteOrderGameTests.runtime(h,3,false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void physicalCpuExactFiniteCompletion(GameTestHelper h){InfiniteOrderGameTests.runtime(h,3,true);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void physicalCpuImmediateRejectedWithoutArray(GameTestHelper h){InfiniteOrderGameTests.immediate(h,3);}

    @GameTest(template="empty",timeoutTicks=150)
    public static void multipleUnitsAndNativeCoProcessorSaturate(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.CRAFTING_ACCELERATOR.block());
        h.setBlock(4,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(5,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
        h.runAtTickTime(90,()->{
            var a=(CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));
            var b=(CraftingBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
            h.assertTrue(a.getCluster()!=null&&a.getCluster()==b.getCluster(),"Mixed line assembles as one native CPU");
            check(h,a);h.succeed();
        });
    }
    static void check(GameTestHelper h,CraftingBlockEntity be){
        var cpu=be.getCluster();
        h.assertTrue(cpu!=null&&cpu.getAvailableStorage()==Long.MAX_VALUE,"Exact maximum storage without overflow");
        h.assertTrue(cpu.getCoProcessors()==Integer.MAX_VALUE,"Exact int maximum co-processors without overflow");
        h.assertTrue(((SpacetimeCpu)(Object)cpu).ae2ts$hasSpacetimeUnit(),"New CPU classified");
        h.assertTrue(cpu.isActive(),"CPU powered with channel");
        h.assertTrue(cpu.getGrid().getCraftingService().getCpus().contains(cpu),"CPU discoverable for job selection");
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void singletonNativeOrderAdvancesAndRetainsJobOnReformation(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.runAtTickTime(90,()->{
            var be=(CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));check(h,be);
            var state=be.getBlockState();
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE)&&state.is(BlockTags.NEEDS_IRON_TOOL),"Iron pickaxe mining tags");
            h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state)&&new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state),"Minimum iron tool");
            var drops=net.minecraft.world.level.block.Block.getDrops(state,h.getLevel(),be.getBlockPos(),be,null,new ItemStack(Items.IRON_PICKAXE));
            h.assertTrue(drops.size()==1&&drops.getFirst().is(SpacetimeCraftingRegistration.ITEM.get()),"Self loot");
            var cpu=be.getCluster();var grid=cpu.getGrid();var stored=new KeyCounter();
            var iron=AEItemKey.of(Items.IRON_INGOT);var diamond=AEItemKey.of(Items.DIAMOND);stored.add(iron,3);
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Finite test inventory");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){long used=Math.min(n,stored.get(key));if(mode==Actionable.MODULATE)stored.remove(key,used);return used;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)stored.add(key,n);return n;}
            }));
            var recipe=InfiniteOrderGameTests.pattern(h,iron,diamond);var pushes=new int[1];var gate=new boolean[]{false};
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(recipe);}
                public boolean isBusy(){return !gate[0];}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){
                    pushes[0]++;h.runAfterDelay(1,()->grid.getStorageService().getInventory().insert(diamond,1,Actionable.MODULATE,IActionSource.empty()));return true;
                }
            });
            h.runAfterDelay(4,()->{
                var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),diamond,ExactCount.of(3));
                var result=cpu.submitJob(grid,ExactPlanBridge.toAePlan(plan),IActionSource.empty(),null);
                h.assertTrue(result.successful(),"Native small order starts");
                h.assertTrue(ExactCpuJob.get(cpu)==null,"Exercises native scheduler with max int");
                var uuid=cpu.craftingLogic.getLastLink().getCraftingID();
                var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());
                var fresh=(CraftingBlockEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(be.getBlockPos(),state,tag,h.getLevel().registryAccess());
                h.assertTrue(fresh!=null&&fresh.getPreviousState()!=null,"Real block-entity save restores pending CPU state");
                be.disconnect(false);be.setPreviousState(fresh.getPreviousState());be.updateMultiBlock(be.getBlockPos());
                h.runAfterDelay(10,()->{
                    check(h,be);h.assertTrue(be.getCluster().craftingLogic.getLastLink().getCraftingID().equals(uuid),"One native task UUID survives CPU reformation");
                    be.getCluster().craftingLogic.setJobSuspended(true);gate[0]=true;
                    h.runAfterDelay(3,()->{
                        h.assertTrue(pushes[0]==0,"Pause retained");be.getCluster().craftingLogic.setJobSuspended(false);
                        h.runAfterDelay(12,()->{h.assertTrue(pushes[0]==3&&!be.getCluster().isBusy()&&stored.get(diamond)==3,"Native order dispatches and completes without int overflow");h.succeed();});
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=180)
    public static void hugeImmediateRejectsSpacetimeCpu(GameTestHelper h){hugeImmediate(h,"1e65536",false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void trillionImmediateRejectsSpacetimeCpu(GameTestHelper h){hugeImmediate(h,"1e12",false);}
    @GameTest(template="empty",timeoutTicks=180)
    public static void hugeImmediateDeniesEvenWithInfiniteSource(GameTestHelper h){hugeImmediate(h,"1e65536",true);}
    static void hugeImmediate(GameTestHelper h,String expression,boolean removeSource){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.PATTERN_PROVIDER.block());h.setBlock(4,1,1,AEBlocks.INSCRIBER.block());
        h.runAtTickTime(90,()->{
            var be=(CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var cpu=be.getCluster();var grid=cpu.getGrid();
            var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            if(provider.getGrid()!=grid)GridHelper.createConnection(be.getActionableNode(),provider.getActionableNode());
            var input=AEItemKey.of(Items.DIAMOND);var output=AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRINT);
            var available=new boolean[]{true};var returned=new java.util.HashMap<AEKey,ExactCount>();
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Huge immediate test");}
                public void getAvailableStacks(KeyCounter out){if(available[0])out.set(input,Long.MAX_VALUE);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){return available[0]&&key.equals(input)?n:0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)ExactCpuJob.add(returned,key,ExactCount.of(n));return n;}
            }));
            var recipe=InfiniteOrderGameTests.pattern(h,input,output);
            provider.getLogic().getPatternInv().setItemDirect(0,recipe.getDefinition().toStack());provider.getLogic().updatePatterns();
            var machine=(appeng.blockentity.misc.InscriberBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
            machine.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            h.runAfterDelay(4,()->{
                var count=ExactCount.of(OrderAmount.parse(expression));var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),output,count);
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Huge order starts on real spacetime CPU");
                var ledger=ExactCpuJob.get(cpu);ledger.tick(cpu.craftingLogic); // one owned physical batch
                h.assertTrue(machine.getInternalInventory().getStackInSlot(2).getCount()==1,"Physical in-flight batch exists");
                available[0]=!removeSource;
                var player=GameTestPlayers.create(h);player.teleportTo(be.getBlockPos().getX()+0.5,be.getBlockPos().getY(),be.getBlockPos().getZ()+0.5);
                var menu=new appeng.menu.me.crafting.CraftingCPUMenu(appeng.menu.me.crafting.CraftingCPUMenu.TYPE,87,player.getInventory(),be);
                org.ae2ts.ae2ts.crafting.OptionalCpuTestSupport.select(menu,cpu);player.containerMenu=menu;
                org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.handle(player,new org.ae2ts.ae2ts.crafting.ImmediateExecutionNetwork.ExecuteNow(87,-1,List.of(output)));
                h.assertTrue(!((org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$isImmediateExecutionRequested(),"Spacetime CPU monitor cannot bypass array module requirement");
                if(removeSource){h.assertTrue(ledger.pending(output).compareTo(count.subtract(1))==0,"No virtual inputs from removed infinite source");available[0]=true;}
                h.runAfterDelay(12,()->{
                    h.assertTrue(!ledger.remaining.isZero()&&!org.ae2ts.ae2ts.crafting.ImmediateExecutionAccess.allowed(cpu),"Non-array symbolic order remains on normal execution path");
                    var remaining=ledger.inventory.getOrDefault(output,ExactCount.ZERO);
                    var physical=cpu.craftingLogic.getInventory().list.get(output);
                    h.assertTrue(returned.getOrDefault(output,ExactCount.ZERO).add(remaining).add(physical).isZero(),"Denied request cannot fabricate huge output");
                    h.assertTrue(!machine.getInternalInventory().getStackInSlot(2).isEmpty(),"Denied request preserves owned in-flight input");
                    if(ExactCpuJob.get(cpu)!=null){var saved=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(saved,h.getLevel().registryAccess());cpu.readFromNBT(saved,h.getLevel().registryAccess());h.assertTrue(ExactCpuJob.get(cpu).inventory.getOrDefault(output,ExactCount.ZERO).compareTo(remaining)==0,"Unreturnable huge result survives reload");}
                    cpu.cancelJob();h.succeed();
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200)
    public static void symbolicImmediateCannotBypassArrayRequirement(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,SpacetimeCraftingRegistration.BLOCK.get());
        h.setBlock(3,1,1,AEBlocks.PATTERN_PROVIDER.block());h.setBlock(4,1,1,AEBlocks.INSCRIBER.block());
        h.setBlock(3,1,2,AEBlocks.PATTERN_PROVIDER.block());h.setBlock(4,1,2,AEBlocks.INSCRIBER.block());
        h.runAtTickTime(90,()->{
            var be=(CraftingBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var cpu=be.getCluster();var grid=cpu.getGrid();
            var a=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var b=(appeng.blockentity.crafting.PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(3,1,2));
            for(var provider:List.of(a,b))if(provider.getGrid()!=grid)GridHelper.createConnection(be.getActionableNode(),provider.getActionableNode());
            var diamond=AEItemKey.of(Items.DIAMOND);var print=AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRINT);
            var silicon=AEItemKey.of(appeng.core.definitions.AEItems.SILICON_PRINT);var redstone=AEItemKey.of(Items.REDSTONE);
            var output=AEItemKey.of(appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR);var returned=new java.util.HashMap<AEKey,ExactCount>();var infinite=Set.of(diamond,silicon,redstone);
            grid.getStorageService().addGlobalStorageProvider(mounts->mounts.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Symbolic dependencies");}
                public void getAvailableStacks(KeyCounter out){for(var key:infinite)out.set(key,Long.MAX_VALUE);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){return infinite.contains(key)?n:0;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)ExactCpuJob.add(returned,key,ExactCount.of(n));return n;}
            }));
            var first=InfiniteOrderGameTests.pattern(h,diamond,print);
            var last=appeng.api.crafting.PatternDetailsHelper.decodePattern(appeng.api.crafting.PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(print,1),new GenericStack(silicon,1),new GenericStack(redstone,1)),List.of(new GenericStack(output,1))),h.getLevel());
            a.getLogic().getPatternInv().setItemDirect(0,first.getDefinition().toStack());a.getLogic().updatePatterns();
            b.getLogic().getPatternInv().setItemDirect(0,last.getDefinition().toStack());b.getLogic().updatePatterns();
            var machine=(appeng.blockentity.misc.InscriberBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));machine.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.ENGINEERING_PROCESSOR_PRESS.stack());
            h.runAfterDelay(4,()->{
                var count=ExactCount.of(OrderAmount.parse("1e65536"));var plan=ExactCraftingPlanner.plan(grid,IActionSource.empty(),h.getLevel(),output,count);
                h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,IActionSource.empty()).successful(),"Dependency job starts");var ledger=ExactCpuJob.get(cpu);
                ((org.ae2ts.ae2ts.crafting.ImmediateExecutionBridge)cpu.craftingLogic).ae2ts$requestImmediateExecution();
                org.ae2ts.ae2ts.crafting.ImmediateExecution.start(cpu.craftingLogic,List.of(output,print));
                org.ae2ts.ae2ts.crafting.ImmediateExecution.tick(cpu.craftingLogic);
                h.assertTrue(ledger.inventory.getOrDefault(print,ExactCount.ZERO).isZero()&&ledger.remaining.compareTo(count)==0,"Non-array request cannot instantly fabricate intermediate row");
                // Round-trip both precise stock and the one-click queue between product rows.
                var tag=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(tag,h.getLevel().registryAccess());cpu.readFromNBT(tag,h.getLevel().registryAccess());
                h.runAfterDelay(12,()->{
                    var job=ExactCpuJob.get(cpu);var held=job==null?ExactCount.ZERO:job.inventory.getOrDefault(output,ExactCount.ZERO);
                    h.assertTrue(returned.getOrDefault(output,ExactCount.ZERO).add(held).add(cpu.craftingLogic.getInventory().list.get(output)).isZero(),"Reload cannot grant array capability to spacetime CPU");
                    h.assertTrue(job!=null&&!job.remaining.isZero(),"Original exact order remains preserved");cpu.cancelJob();h.succeed();
                });
            });
        });
    }
    private SpacetimeCpuGameTests(){}
}

