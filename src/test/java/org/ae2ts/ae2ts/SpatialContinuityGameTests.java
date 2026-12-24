package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.crafting.CraftingPlan;
import appeng.me.service.CraftingService;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpatialContinuityGameTests {
    @GameTest(template="empty",batch="continuity_capacity_zero",timeoutTicks=260)
    public static void zeroUnitsFourCapacityBatches(GameTestHelper h){capacityBatches(h,0,false);}
    @GameTest(template="empty",batch="continuity_capacity_seven",timeoutTicks=260)
    public static void sevenUnitsFourCapacityBatches(GameTestHelper h){capacityBatches(h,7,false);}
    @GameTest(template="empty",batch="continuity_capacity_exact",timeoutTicks=260)
    public static void sevenUnitsExactFourCapacityBatches(GameTestHelper h){capacityBatches(h,7,true);}
    private static void capacityBatches(GameTestHelper h,int units,boolean exact){
        EquivalentMatterGameTests.setup(h,0,units,f->{
            var items=EquivalentMatterGameTests.slots();items[0]=new ItemStack(Items.OAK_LOG);
            var pattern=f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",items,new ItemStack(Items.OAK_PLANKS,4)));
            long cap=f.port().spatial().capacity().parallel(),copies=3*cap+3;var log=AEItemKey.of(Items.OAK_LOG);var plank=AEItemKey.of(Items.OAK_PLANKS);
            f.stock().add(log,copies);var materials=new KeyCounter();materials.add(log,copies);var cpu=EquivalentMatterGameTests.cpu(f);
            var result=exact?ExactCpuJob.submit(cpu,f.grid(),new ExactCraftingPlan(plank,ExactCount.of(4*copies),ExactCount.of(64),Map.of(log,ExactCount.of(copies)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(copies)),Map.of(),false),IActionSource.empty())
                    :f.grid().getCraftingService().submitJob(new CraftingPlan(new GenericStack(plank,4*copies),64,false,false,materials,new KeyCounter(),new KeyCounter(),Map.of(pattern,copies)),null,cpu,false,IActionSource.empty());
            h.assertTrue(result.successful(),"Order larger than three physical capacities admitted");
            h.runAfterDelay(5,()->h.assertTrue(cpu.isBusy()&&f.port().spatial().activeCrafts()==cap&&f.stock().get(plank)==0,"First batch bounded by exact physical capacity and normal delay"));
            h.runAfterDelay(70,()->{
                h.assertTrue(!cpu.isBusy()&&f.stock().get(log)==0&&f.stock().get(plank)==4*copies&&f.port().spatial().activeCrafts()==0,"All four real batches refill and finish without resubmission; units="+units+" exact="+exact+" output="+f.stock().get(plank));h.succeed();
            });
        });
    }
    @GameTest(template="empty",batch="continuity_long_chain",timeoutTicks=1200)
    public static void seventyStageOrderContinuesToCompletionWithoutResubmission(GameTestHelper h){
        EquivalentMatterGameTests.setup(h,0,7,f->{
            var originals=new ArrayList<>(h.getLevel().getRecipeManager().getRecipes());var recipes=new ArrayList<>(originals);
            var patterns=new ArrayList<IPatternDetails>();var previous=new ItemStack(Items.IRON_INGOT);AEItemKey output=null;
            for(int i=0;i<70;i++){
                var next=new ItemStack(Items.PAPER);next.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("stage "+i));
                var recipe=new net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>(net.minecraft.resources.ResourceLocation.parse("continuity:stage_"+i),new net.minecraft.world.item.crafting.ShapelessRecipe("",net.minecraft.world.item.crafting.CraftingBookCategory.MISC,next,net.minecraft.core.NonNullList.of(net.minecraft.world.item.crafting.Ingredient.EMPTY,net.minecraft.world.item.crafting.Ingredient.of(previous.getItem()))));
                recipes.add(recipe);h.getLevel().getRecipeManager().replaceRecipes(recipes);
                var items=EquivalentMatterGameTests.slots();items[0]=previous;
                var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,items,next,false,false);f.module().patterns.setItemDirect(i,encoded);patterns.add(PatternDetailsHelper.decodePattern(encoded,h.getLevel()));previous=next;output=AEItemKey.of(next);
            }
            f.port().spatial().refresh();var cpu=EquivalentMatterGameTests.cpu(f);var iron=AEItemKey.of(Items.IRON_INGOT);f.stock().add(iron,1000);
            var materials=new KeyCounter();materials.add(iron,1000);var times=new LinkedHashMap<IPatternDetails,Long>();for(var p:patterns)times.put(p,1000L);
            h.assertTrue(f.grid().getCraftingService().submitJob(new CraftingPlan(new GenericStack(output,1000),64,false,false,materials,new KeyCounter(),new KeyCounter(),times),null,cpu,false,IActionSource.empty()).successful(),"Seventy-stage real order admitted");
            var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();var access=(org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job;
            var ordered=new LinkedHashMap<IPatternDetails,Object>();for(int i=patterns.size()-1;i>=0;i--)ordered.put(patterns.get(i),access.ae2ts$getTasks().get(patterns.get(i)));
            try{var field=job.getClass().getDeclaredField("tasks");field.setAccessible(true);field.set(job,ordered);}catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
            var finalKey=output;
            h.runAfterDelay(950,()->{
                try{h.assertTrue(!cpu.isBusy()&&f.stock().get(finalKey)==1000&&f.stock().get(iron)==0&&f.port().spatial().activeCrafts()==0,"All seventy delayed stages finish without manual intervention; output="+f.stock().get(finalKey)+" active="+f.port().spatial().activeCrafts());h.succeed();}
                finally{h.getLevel().getRecipeManager().replaceRecipes(originals);}
            });
        });
    }
    @GameTest(template="empty",batch="continuity_backpressure",timeoutTicks=280)
    public static void finishedOutputBackpressureReloadAndRepeatOrders(GameTestHelper h){
        EquivalentMatterGameTests.setup(h,0,1,f->{
            var pattern=f.publish(EquivalentMatterGameTests.gold(h));var engine=f.port().spatial();var gold=AEItemKey.of(Items.GOLD_INGOT);
            f.refuse()[0]=true;
            var supplied=new KeyCounter[]{new KeyCounter()};supplied[0].add(AEItemKey.of(Items.GOLD_BLOCK),1);
            h.assertTrue(engine.pushCopies(pattern,supplied,20)==20,"Paid finite batch accepted");
            h.runAfterDelay(12,()->{
                h.assertTrue(engine.activeCrafts()==0&&f.stock().get(gold)==0&&engine.hasContents(),"Blocked completed batch retained");
                var tag=f.port().saveWithoutMetadata(h.getLevel().registryAccess());f.port().loadWithComponents(tag,h.getLevel().registryAccess());
                f.refuse()[0]=false;
                h.runAfterDelay(12,()->{
                    h.assertTrue(f.stock().get(gold)==180&&!engine.hasContents(),"Output resumes automatically once after reload");
                    f.stock().add(AEItemKey.of(Items.GOLD_BLOCK),5);var materials=new KeyCounter();materials.add(AEItemKey.of(Items.GOLD_BLOCK),5);var cpu=EquivalentMatterGameTests.cpu(f);
                    h.assertTrue(f.grid().getCraftingService().submitJob(new CraftingPlan(new GenericStack(gold,45),64,false,false,materials,new KeyCounter(),new KeyCounter(),Map.of(pattern,5L)),null,cpu,false,IActionSource.empty()).successful(),"Subsequent real CPU order accepted");
                    h.runAfterDelay(25,()->{h.assertTrue(!cpu.isBusy()&&f.stock().get(gold)==225&&!engine.hasContents(),"Subsequent order completes without controller reset");h.succeed();});
                });
            });
        });
    }
    @GameTest(template="empty",batch="continuity_many_tasks",timeoutTicks=240)
    public static void readyTailAfterSixtyFourWaitingPatternsIsNotStarved(GameTestHelper h){
        EquivalentMatterGameTests.setup(h,0,7,f->{
            var originals=new ArrayList<>(h.getLevel().getRecipeManager().getRecipes());var recipes=new ArrayList<>(originals);
            var patterns=new ArrayList<IPatternDetails>();var material=new KeyCounter();var counts=new LinkedHashMap<IPatternDetails,Long>();
            // Real one-input crafting recipes; 69 await externally supplied input, one is ready.
            for(int i=0;i<70;i++){
                var id=net.minecraft.resources.ResourceLocation.parse("continuity:queued_"+i);
                var output=new ItemStack(Items.PAPER);output.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("continuity "+i));
                var ingredient=net.minecraft.world.item.crafting.Ingredient.of(i==69?Items.IRON_INGOT:Items.DIAMOND);
                var recipe=new net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>(id,new net.minecraft.world.item.crafting.ShapelessRecipe("",net.minecraft.world.item.crafting.CraftingBookCategory.MISC,output,net.minecraft.core.NonNullList.of(net.minecraft.world.item.crafting.Ingredient.EMPTY,ingredient)));
                recipes.add(recipe);
                h.getLevel().getRecipeManager().replaceRecipes(recipes);
                var items=EquivalentMatterGameTests.slots();items[0]=new ItemStack(i==69?Items.IRON_INGOT:Items.DIAMOND);
                var encoded=PatternDetailsHelper.encodeCraftingPattern(recipe,items,output,false,false);
                f.module().patterns.setItemDirect(i,encoded);patterns.add(PatternDetailsHelper.decodePattern(encoded,h.getLevel()));counts.put(patterns.getLast(),1000L);
            }
            f.port().spatial().refresh();var cpu=EquivalentMatterGameTests.cpu(f);var iron=AEItemKey.of(Items.IRON_INGOT);f.stock().add(iron,1000);material.add(iron,1000);
            var emitted=new KeyCounter();emitted.add(AEItemKey.of(Items.DIAMOND),69000);
            var result=f.grid().getCraftingService().submitJob(new CraftingPlan(new GenericStack(AEItemKey.of(Items.PAPER),1),64,false,false,material,new KeyCounter(),emitted,counts),null,cpu,false,IActionSource.empty());
            h.assertTrue(result.successful(),"Real multi-pattern job admitted");
            var job=((org.ae2ts.ae2ts.mixin.CraftingCpuLogicAccessor)cpu.craftingLogic).ae2ts$getJob();
            var access=(org.ae2ts.ae2ts.mixin.ExecutingCraftingJobAccessor)job;var ordered=new LinkedHashMap<IPatternDetails,Object>();
            for(var p:patterns)ordered.put(p,access.ae2ts$getTasks().get(p));
            try{
                var field=job.getClass().getDeclaredField("tasks");field.setAccessible(true);field.set(job,ordered);
                cpu.craftingLogic.setJobSuspended(true);
                org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.nativeTick(cpu.craftingLogic,(CraftingService)f.grid().getCraftingService());
                h.assertTrue(f.port().spatial().activeCrafts()==0&&cpu.craftingLogic.getInventory().list.get(iron)==1000,"Paused job never batches or consumes inputs");
                cpu.craftingLogic.setJobSuspended(false);
                for(int i=0;i<2;i++)org.ae2ts.ae2ts.spatial.SpatialBatchDispatch.nativeTick(cpu.craftingLogic,(CraftingService)f.grid().getCraftingService());
                h.assertTrue(f.port().spatial().activeCrafts()==1000&&cpu.craftingLogic.getInventory().list.get(iron)==0,"Ready task behind 69 waits gets one real batch within two bounded scans; active="+f.port().spatial().activeCrafts());
                cpu.craftingLogic.setJobSuspended(true);
                h.runAfterDelay(15,()->{
                    h.assertTrue(f.port().spatial().activeCrafts()==0,"Paid tail batch completes at normal delayed speed");cpu.cancelJob();h.getLevel().getRecipeManager().replaceRecipes(originals);h.succeed();
                });
            }catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
        });
    }
    @GameTest(template="empty",batch="continuity_zero",timeoutTicks=240)
    public static void zeroUnitsNativeChain(GameTestHelper h){chain(h,0,false);}
    @GameTest(template="empty",batch="continuity_one",timeoutTicks=240)
    public static void oneUnitNativeChain(GameTestHelper h){chain(h,1,false);}
    @GameTest(template="empty",batch="continuity_seven",timeoutTicks=240)
    public static void sevenUnitsNativeChain(GameTestHelper h){chain(h,7,false);}
    @GameTest(template="empty",batch="continuity_exact",timeoutTicks=240)
    public static void sevenUnitsExactChain(GameTestHelper h){chain(h,7,true);}
    private static void chain(GameTestHelper h,int units,boolean exact){
        EquivalentMatterGameTests.setup(h,0,units,f->{
            var a=EquivalentMatterGameTests.slots();a[0]=new ItemStack(Items.OAK_LOG);
            var plank=f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",a,new ItemStack(Items.OAK_PLANKS,4)));
            a=EquivalentMatterGameTests.slots();a[0]=a[3]=new ItemStack(Items.OAK_PLANKS);
            var stick=f.publish(EquivalentMatterGameTests.craft(h,"stick",a,new ItemStack(Items.STICK,4)));
            var cpu=EquivalentMatterGameTests.cpu(f);var log=AEItemKey.of(Items.OAK_LOG);var out=AEItemKey.of(Items.STICK);
            f.stock().add(log,10000);
            var materials=new KeyCounter();materials.add(log,10000);
            var tasks=new LinkedHashMap<IPatternDetails,Long>();tasks.put(stick,20000L);tasks.put(plank,10000L);
            var result=exact?ExactCpuJob.submit(cpu,f.grid(),new ExactCraftingPlan(out,ExactCount.of(80000),ExactCount.of(64),Map.of(log,ExactCount.of(10000)),Map.of(),Map.of(),Map.of(stick,ExactCount.of(20000),plank,ExactCount.of(10000)),Map.of(),false),IActionSource.empty())
                    :((CraftingService)f.grid().getCraftingService()).submitJob(new CraftingPlan(new GenericStack(out,80000),64,false,false,materials,new KeyCounter(),new KeyCounter(),tasks),null,cpu,false,IActionSource.empty());
            h.assertTrue(result.successful(),"Actual low-module CPU chain admitted");
            h.runAfterDelay(5,()->h.assertTrue(f.stock().get(out)==0&&cpu.isBusy(),"No instant conversion below eight units"));
            h.runAfterDelay(45,()->{
                h.assertTrue(!cpu.isBusy()&&f.stock().get(out)==80000&&f.stock().get(log)==0&&f.stock().get(AEItemKey.of(Items.OAK_PLANKS))==0&&f.port().spatial().activeCrafts()==0,"Real two-stage order completes without another request, units="+units+" busy="+cpu.isBusy()+" output="+f.stock().get(out)+" active="+f.port().spatial().activeCrafts());
                h.succeed();
            });
        });
    }
}
