package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts_time_planning_tests")
@PrefixGameTestTemplate(false)
public final class TimePlanningGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void actualMysticalAgricultureNestedPlanning(GameTestHelper h) {
        var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var masterItem=registry.get(net.minecraft.resources.ResourceLocation.parse("mysticalagriculture:master_infusion_crystal"));
        if(masterItem==Items.AIR){h.succeed();return;}
        var patterns=new ArrayList<IPatternDetails>();
        for(String id:List.of("prudentium_essence","tertium_essence","imperium_essence","supremium_essence","supremium_block")) {
            var item=registry.get(net.minecraft.resources.ResourceLocation.parse("mysticalagriculture:"+id));
            for(var holder:h.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING)) {
                var recipe=holder.value();if(!recipe.getResultItem(h.getLevel().registryAccess()).is(item)
                        ||!holder.id().getPath().equals(id))continue;
                var inputs=new net.minecraft.world.item.ItemStack[9];Arrays.fill(inputs,net.minecraft.world.item.ItemStack.EMPTY);
                int i=0;for(var ingredient:recipe.getIngredients()) {
                    int pos=recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped?(i/shaped.getWidth())*3+i%shaped.getWidth():i;
                    if(!ingredient.isEmpty())inputs[pos]=ingredient.test(new net.minecraft.world.item.ItemStack(masterItem))?new net.minecraft.world.item.ItemStack(masterItem):ingredient.getItems()[0].copy();i++;
                }
                try {
                    var encoded=PatternDetailsHelper.encodeCraftingPattern(holder,inputs,recipe.getResultItem(h.getLevel().registryAccess()),false,false);
                    var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());if(pattern!=null){patterns.add(pattern);break;}
                }catch(IllegalArgumentException invalid){}
            }
        }
        var raw=AEItemKey.of(registry.get(net.minecraft.resources.ResourceLocation.parse("mysticalagriculture:inferium_essence")));
        var stock=Map.<AEKey,Long>of(raw,Long.MAX_VALUE-1,AEItemKey.of(masterItem),1L);
        var src=source(h,patterns,stock);
        for(String id:List.of("supremium_block")) {
            var output=AEItemKey.of(registry.get(net.minecraft.resources.ResourceLocation.parse("mysticalagriculture:"+id)));
            h.assertTrue(!src.patterns(output).isEmpty(),"Actual essence block recipe exists: "+id);
            for(long n:new long[]{1,2})same(h,new ExactCraftingPlanner(src,false).plan(output,ExactCount.of(n)),
                    new ExactCraftingPlanner(src,true).plan(output,ExactCount.of(n)));
            for(long n:new long[]{100,1_000_000,2_000_000_000L}) {
                long start=System.nanoTime();
                var plan=new ExactCraftingPlanner(src,true).plan(output,ExactCount.of(n));
                long ms=(System.nanoTime()-start)/1_000_000;
                h.assertTrue(!plan.simulation(),"Nested materials available: "+plan.missing());
                h.assertTrue(plan.used().get(AEItemKey.of(masterItem)).asLong().orElseThrow()==1,"One reusable crystal across nested chain");
                h.assertTrue(ms<2000,"Nested quantity must not cause per-item calculation");
                System.out.println("TIME_PLANNING_ACTUAL "+id+" amount="+n+" milliseconds="+ms+" patterns="+plan.tasks().size());
            }
        }
        h.succeed();
    }
    private static final AEKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND);
    private static GenericStack stack(AEKey key,long n){return new GenericStack(key,n);}
    private static IPatternDetails pattern(GameTestHelper h,List<GenericStack> in,List<GenericStack> out) {
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,out),h.getLevel());
    }
    private static ExactCraftingPlanner.Source source(GameTestHelper h,List<IPatternDetails> patterns,Map<AEKey,Long> stock) {
        return new ExactCraftingPlanner.Source() {
            public long available(AEKey key){return stock.getOrDefault(key,0L);}
            public List<IPatternDetails> patterns(AEKey key){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(key)).toList();}
            public boolean canEmit(AEKey key){return false;}
            public Level level(){return h.getLevel();}
        };
    }
    private static void same(GameTestHelper h,ExactCraftingPlan a,ExactCraftingPlan b) {
        h.assertTrue(a.bytes().compareTo(b.bytes())==0,"Memory parity: "+a.bytes().display()+" vs "+b.bytes().display());
        equal(h,a.tasks(),b.tasks());equal(h,a.used(),b.used());equal(h,a.missing(),b.missing());equal(h,a.surplus(),b.surplus());
    }
    private static <K> void equal(GameTestHelper h,Map<K,ExactCount> a,Map<K,ExactCount> b) {
        h.assertTrue(a.size()==b.size()&&a.entrySet().stream().allMatch(e->b.containsKey(e.getKey())&&b.get(e.getKey()).compareTo(e.getValue())==0),"Exact ledgers differ");
    }
    @GameTest(template="empty")
    public static void deterministicAndFallbackParity(GameTestHelper h) {
        var simple=List.of(pattern(h,List.of(stack(IRON,3)),List.of(stack(GOLD,1))),
                pattern(h,List.of(stack(GOLD,2),stack(IRON,1)),List.of(stack(DIAMOND,1))));
        var batch=List.of(pattern(h,List.of(stack(IRON,3)),List.of(stack(GOLD,4))),
                pattern(h,List.of(stack(GOLD,2)),List.of(stack(DIAMOND,1))));
        var returns=List.of(pattern(h,List.of(stack(IRON,1),stack(GOLD,1)),List.of(stack(DIAMOND,1),stack(IRON,1))));
        var alternative=List.of(pattern(h,List.of(stack(IRON,1)),List.of(stack(DIAMOND,1))),
                pattern(h,List.of(stack(GOLD,1)),List.of(stack(DIAMOND,1))));
        for(var recipes:List.of(simple,batch,returns,alternative))for(var stock:List.of(Map.of(IRON,1000L),Map.of(IRON,4L,GOLD,6L))) {
            var src=source(h,recipes,stock);
            for(long n:new long[]{1,10,3_000_000_000L})same(h,new ExactCraftingPlanner(src,false).plan(DIAMOND,ExactCount.of(n)),new ExactCraftingPlanner(src,true).plan(DIAMOND,ExactCount.of(n)));
        }
        h.succeed();
    }
    @GameTest(template="empty")
    public static void sharedGraphDoesNotExpandExponentially(GameTestHelper h) {
        var patterns=new ArrayList<IPatternDetails>();
        var keys=new ArrayList<AEKey>();
        for(var item:net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var key=AEItemKey.of(item);if(key!=null&&item!=Items.AIR)keys.add(key);if(keys.size()==82)break;
        }
        for(int i=0;i<80;i++)patterns.add(pattern(h,List.of(stack(keys.get(i+1),1),stack(keys.get(i+2),1)),List.of(stack(keys.get(i),1))));
        var amount=ExactCount.of(OrderAmount.parse(OrderAmount.REFERENCE_EXPRESSION));
        long start=System.nanoTime();
        var plan=new ExactCraftingPlanner(source(h,patterns,Map.of()),true).plan(keys.getFirst(),amount);
        long nanos=System.nanoTime()-start;
        h.assertTrue(plan.tasks().size()==80,"Every unique recipe evaluated once");
        var a=ExactCount.ONE;var b=ExactCount.ONE;
        for(int i=2;i<=79;i++){var c=a.add(b);a=b;b=c;}
        h.assertTrue(plan.tasks().get(patterns.get(79)).compareTo(amount.multiply(b.toBigInteger(1000)))==0,"Shared demand remains exact");
        h.assertTrue(nanos<2_000_000_000L,"Compact graph exceeded two second regression bound");
        System.out.println("TIME_PLANNING_BENCH shared 80 recipes, exponentially many paths, symbolic maximum quantity: "+nanos/1_000_000.0+" ms");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void finiteGraphAndMemoryMatchExpandedTree(GameTestHelper h) {
        var keys=List.of(DIAMOND,GOLD,AEItemKey.of(Items.REDSTONE),IRON);
        var recipes=List.of(pattern(h,List.of(stack(GOLD,1),stack(keys.get(2),1)),List.of(stack(DIAMOND,1))),
                pattern(h,List.of(stack(IRON,2)),List.of(stack(GOLD,1))),
                pattern(h,List.of(stack(IRON,3)),List.of(stack(keys.get(2),1))));
        var src=source(h,recipes,Map.of(IRON,1000L));
        same(h,new ExactCraftingPlanner(src).plan(DIAMOND,ExactCount.of(100)),new ExactCraftingPlanner(src,true).plan(DIAMOND,ExactCount.of(100)));
        var keys2=List.of(DIAMOND,GOLD,AEItemKey.of(Items.REDSTONE),AEItemKey.of(Items.EMERALD),AEItemKey.of(Items.QUARTZ),IRON);
        var sharedBatch=List.of(
                pattern(h,List.of(stack(keys2.get(1),1),stack(keys2.get(2),1)),List.of(stack(keys2.get(0),1))),
                pattern(h,List.of(stack(keys2.get(3),1)),List.of(stack(keys2.get(1),1))),
                pattern(h,List.of(stack(keys2.get(3),1)),List.of(stack(keys2.get(2),1))),
                pattern(h,List.of(stack(keys2.get(4),1)),List.of(stack(keys2.get(3),1))),
                pattern(h,List.of(stack(IRON,1)),List.of(stack(keys2.get(4),3))));
        var inherited=source(h,sharedBatch,Map.of(IRON,1000L));
        for(long n:new long[]{1,2,10,101})same(h,new ExactCraftingPlanner(inherited).plan(DIAMOND,ExactCount.of(n)),new ExactCraftingPlanner(inherited,true).plan(DIAMOND,ExactCount.of(n)));
        h.succeed();
    }
    @GameTest(template="empty",batch="time_planning_array",timeoutTicks=480)
    public static void networkRoutesOnlyWithOnlineArrayAndCancellationWorks(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(192,100,192));
        var state=AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState().setValue(AccessPortBlock.FACING,net.minecraft.core.Direction.UP);
        var chunks=new HashSet<net.minecraft.world.level.ChunkPos>();
        for(var cell:RecursiveTimeEntropyBlueprint.cells(state)) {
            var chunk=new net.minecraft.world.level.ChunkPos(origin.offset(cell.offset()));
            if(chunks.add(chunk)){level.setChunkForced(chunk.x,chunk.z,true);level.getChunk(chunk.x,chunk.z);}
        }
        level.setBlock(origin,state,2);
        for(var cell:RecursiveTimeEntropyBlueprint.cells(state))level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var controller=(AccessPortBlockEntity)level.getBlockEntity(origin);
        var center=RecursiveTimeEntropyBlueprint.rear(controller);
        level.setBlock(center,TimeCoreRegistration.REVERSAL.block().get().defaultBlockState(),3);
        controller.modules.setItem(0,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.MEMORY.item().get(),12));
        controller.modules.setItem(1,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.PARALLEL.item().get(),10));
        controller.modules.setItem(3,new net.minecraft.world.item.ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),50));
        controller.setSwitchedOn(true);
        level.setBlock(center.below(),AEBlocks.INTERFACE.block().defaultBlockState(),3);
        level.setBlock(center.below(2),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        h.runAtTickTime(100,()-> {
            var port=(AccessPortBlockEntity)level.getBlockEntity(origin);port.refreshCubeAnimation();port.craftingCpu().refresh();
            for(var cell:RecursiveTimeEntropyBlueprint.cells(state)) {
                var at=origin.offset(cell.offset());
                if(!level.hasChunkAt(at)||!RecursiveTimeEntropyBlueprint.matches(level.getBlockState(at),cell,state)) {
                    h.fail("Shell mismatch "+cell.offset()+": "+level.getBlockState(at)+", loaded="+level.hasChunkAt(at));return;
                }
            }
            var grid=port.mainNode().getGrid();
            h.assertTrue(port.deviceOnline()&&TimeArrayCraftingCpu.presentOn(grid),"Real array must be online: shell="+port.isShellComplete()+", modules="+port.modulesReady()+", connections="+port.mainNode().getNode().getConnections().size()+", nodeOnline="+port.mainNode().getNode().isOnline());
            var recipe=pattern(h,List.of(stack(IRON,1)),List.of(stack(DIAMOND,1)));
            grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(recipe);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return false;}
            });
            var inventory=new KeyCounter();inventory.add(IRON,100);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Time planning test inventory");}
                public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)inventory.add(k,n);return n;}
                public long extract(AEKey k,long n,Actionable a,IActionSource s){long taken=Math.min(n,inventory.get(k));if(a==Actionable.MODULATE)inventory.remove(k,taken);return taken;}
                public void getAvailableStacks(KeyCounter out){out.addAll(inventory);}
            }));
            var src=new appeng.me.helpers.MachineSource((appeng.blockentity.misc.InterfaceBlockEntity)level.getBlockEntity(center.below()));
            var service=grid.getCraftingService();
            var cancel=service.beginCraftingCalculation(level,()->src,DIAMOND,1,CalculationStrategy.REPORT_MISSING_ITEMS);
            cancel.cancel(true);h.assertTrue(cancel.isCancelled(),"Cancelled before snapshot");
            var future=service.beginCraftingCalculation(level,()->src,DIAMOND,10,CalculationStrategy.REPORT_MISSING_ITEMS);
            final boolean[] checked={false};
            final java.util.concurrent.Future<?>[] smaller={null};
            final java.util.concurrent.Future<?>[] nativePlan={null};
            h.succeedWhen(()-> {
                h.assertTrue(future.isDone(),"Time planning completes asynchronously");
                try {
                    if(!checked[0]) {
                        var plan=future.get();h.assertTrue(plan instanceof TimePlan,"Ordinary AE entry uses time planner");
                        h.assertTrue(plan.usedItems().get(IRON)==10&&inventory.get(IRON)==100,"Snapshot never consumes materials");
                        var summary=appeng.menu.me.crafting.CraftingPlanSummary.fromJob(grid,src,plan);
                        h.assertTrue(summary instanceof ExactPlanSummary exact&&exact.timePlanning(),"Time planning label reaches confirmation");
                        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),level.registryAccess());
                        try {
                            summary.write(buffer);
                            var decoded=appeng.menu.me.crafting.CraftingPlanSummary.read(buffer);
                            h.assertTrue(decoded instanceof ExactPlanSummary exact&&exact.timePlanning()&&decoded.getUsedBytes()==plan.bytes()&&DIAMOND.equals(exact.target()),"Time planning packet round trip preserves target");
                        }finally {buffer.release();}
                        var expected=new ExactCraftingPlanner(source(h,List.of(recipe),Map.of(IRON,100L))).plan(DIAMOND,ExactCount.of(10));
                        h.assertTrue(expected.bytes().asLong().orElseThrow()==plan.bytes(),"Execution memory parity");
                        var submitted=service.submitJob(plan,null,port.craftingCpu().cluster,false,src);
                        h.assertTrue(submitted.successful()&&inventory.get(IRON)==90,"Real array reserves exactly ten ingots");
                        var task=port.craftingCpu().tasks().getFirst().cluster;
                        task.cancelJob();
                        task.craftingLogic.storeItems();
                        h.assertTrue(inventory.get(IRON)==100&&!task.isBusy(),"Cancelled order restores all reserved ingots");
                        smaller[0]=TimePlanning.submit(grid,src,level,DIAMOND,200,CalculationStrategy.CRAFT_LESS,()->{throw new AssertionError("Unexpected fallback");});
                        checked[0]=true;
                    }
                    h.assertTrue(smaller[0].isDone(),"Smaller plan finished");
                    h.assertTrue(((ICraftingPlan)smaller[0].get()).finalOutput().amount()==100,"CRAFT_LESS finds available prefix");
                    if(nativePlan[0]==null) {
                        level.setBlock(center,Blocks.AIR.defaultBlockState(),2);port.refreshCubeAnimation();
                        h.assertTrue(!TimeArrayCraftingCpu.presentOn(grid),"Damaged array does not enable time planning");
                        nativePlan[0]=service.beginCraftingCalculation(level,()->src,DIAMOND,10,CalculationStrategy.REPORT_MISSING_ITEMS);
                    }
                    h.assertTrue(nativePlan[0].isDone(),"Native baseline completed");
                    var baseline=(ICraftingPlan)nativePlan[0].get();
                    h.assertTrue(!(baseline instanceof TimePlan)&&baseline.bytes()==future.get().bytes(),"No array uses original AE; actual capacity agrees");
                    for(var chunk:chunks)level.setChunkForced(chunk.x,chunk.z,false);
                } catch(java.util.concurrent.ExecutionException|InterruptedException e){throw new IllegalStateException(e);}
            });
        });
    }
}
