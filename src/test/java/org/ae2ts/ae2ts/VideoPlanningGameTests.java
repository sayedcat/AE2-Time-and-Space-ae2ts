package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class VideoPlanningGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT);
    private static IPatternDetails processing(GameTestHelper h,AEKey in,AEKey out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(in,1)),List.of(new GenericStack(out,1))),h.getLevel());}
    private record Fixture(appeng.api.networking.IGrid grid,KeyCounter stock,boolean[] deny){}
    private static void ready(GameTestHelper h,java.util.function.Consumer<Fixture> action){
        var p=new BlockPos(1,2,1);h.setBlock(p,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(p.east(),AEBlocks.INTERFACE.block());
        h.setBlock(p.east(2),org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        h.runAtTickTime(15,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(p.east());var grid=host.getMainNode().getGrid();
            var stock=new KeyCounter();var deny=new boolean[1];grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
                public Component getDescription(){return Component.literal("Authoritative finite network stock");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
                public long extract(AEKey key,long n,Actionable mode,IActionSource src){long got=deny[0]?0:Math.min(n,stock.get(key));if(mode==Actionable.MODULATE)stock.remove(key,got);return got;}
                public long insert(AEKey key,long n,Actionable mode,IActionSource src){if(mode==Actionable.MODULATE)stock.add(key,n);return n;}
            }));action.accept(new Fixture(grid,stock,deny));
        });
    }
    private static ICraftingProvider provider(List<IPatternDetails> patterns){return new ICraftingProvider(){
        public List<IPatternDetails> getAvailablePatterns(){return patterns;}
        public boolean isBusy(){return false;}
        public boolean pushPattern(IPatternDetails p,KeyCounter[] inputs){return false;}
    };}
    private static int finish(ExactCraftingPlanner.Snapshot snapshot){int steps=0;while(!snapshot.step()){if(++steps>100_000)throw new AssertionError("Unbounded snapshot");}return steps+1;}
    @GameTest(template="empty",batch="catalog_mid_scan",timeoutTicks=100)
    public static void providerChangesDuringTimeSnapshot(GameTestHelper h){ready(h,f->{
        var service=f.grid.getCraftingService();
        var old=provider(List.of(processing(h,IRON,GOLD),processing(h,IRON,AEItemKey.of(Items.COAL))));
        service.addGlobalCraftingProvider(old);
        var diamond=AEItemKey.of(Items.DIAMOND);
        var scan=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),diamond,true);
        h.assertFalse(scan.step(),"Cold scan spans steps");
        service.removeGlobalCraftingProvider(old);
        var current=provider(List.of(processing(h,GOLD,diamond)));
        service.addGlobalCraftingProvider(current);
        f.stock.add(GOLD,4);
        finish(scan);
        var plan=new ExactCraftingPlanner(scan,true).plan(diamond,ExactCount.of(4));
        h.assertTrue(!plan.simulation()&&ExactCount.of(4).compareTo(plan.used().get(GOLD))==0,"New output must be found after mid-scan provider replacement");
        var inFlight=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),diamond,true);
        h.assertFalse(inFlight.step(),"Warm snapshot has pending ingredients");
        service.removeGlobalCraftingProvider(current);
        service.addGlobalCraftingProvider(provider(List.of(processing(h,IRON,diamond))));
        finish(inFlight);
        var changed=new ExactCraftingPlanner(inFlight,true).plan(diamond,ExactCount.of(4));
        h.assertTrue(changed.simulation()&&changed.missing().containsKey(IRON)&&!changed.used().containsKey(GOLD),"Material scan cannot retain a removed pattern");
        h.assertTrue(f.stock.get(GOLD)==4,"Planning preserved all materials");
        h.succeed();
    });}
    @GameTest(template="empty",batch="planner_cancel_queue",timeoutTicks=160)
    public static void cancelledOrdersReleaseCapacityInSameTick(GameTestHelper h){ready(h,f->{
        f.grid.getCraftingService().addGlobalCraftingProvider(provider(List.of(processing(h,IRON,GOLD))));
        f.stock.add(IRON,10);
        for(int i=0;i<16;i++){
            var pending=TimePlanning.submitExact(f.grid,IActionSource.empty(),h.getLevel(),GOLD,ExactCount.ONE);
            h.assertTrue(pending.cancel(true),"Pending job cancellable");
        }
        var active=TimePlanning.submitExact(f.grid,IActionSource.empty(),h.getLevel(),GOLD,ExactCount.of(10));
        h.succeedWhen(()->{
            h.assertTrue(active.isDone(),"Live request completed after cancellation burst");
            try{h.assertTrue(!active.get().simulation()&&f.stock.get(IRON)==10,"Live request plans without withdrawal");}
            catch(Exception e){h.fail("Unexpected rejection after cancelled orders: "+e);}
        });
    });}
    @GameTest(template="empty",batch="video_catalog",timeoutTicks=60)
    public static void largeCatalogReuseAndSameTickProviderInvalidation(GameTestHelper h){ready(h,f->{
        var patterns=new ArrayList<IPatternDetails>();
        for(int i=0;i<4096;i++){var stack=new ItemStack(Items.PAPER);stack.set(DataComponents.CUSTOM_NAME,Component.literal("catalog "+i));patterns.add(processing(h,IRON,AEItemKey.of(stack)));}
        patterns.add(processing(h,IRON,GOLD));var first=provider(patterns);f.grid.getCraftingService().addGlobalCraftingProvider(first);f.stock.add(IRON,100);
        long start=System.nanoTime();var cold=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),GOLD,true);int a=finish(cold);long coldNs=System.nanoTime()-start;
        var result=new ExactCraftingPlanner(cold,true).plan(GOLD,ExactCount.of(10));h.assertTrue(!result.simulation()&&result.used().get(IRON).compareTo(ExactCount.of(10))==0,"Cold real catalog plan exact");
        f.stock.set(IRON,3);start=System.nanoTime();var warm=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),GOLD,true);int b=finish(warm);long warmNs=System.nanoTime()-start;
        var missing=new ExactCraftingPlanner(warm,true).plan(GOLD,ExactCount.of(10));
        h.assertTrue(a>4096&&b<10&&missing.simulation()&&missing.used().get(IRON).compareTo(ExactCount.of(3))==0,"Only recipe metadata cached; live stock rechecked each order");
        f.grid.getCraftingService().removeGlobalCraftingProvider(first);var second=provider(List.of(processing(h,AEItemKey.of(Items.DIAMOND),GOLD)));f.grid.getCraftingService().addGlobalCraftingProvider(second);
        var changed=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),GOLD,true);finish(changed);
        var revised=new ExactCraftingPlanner(changed,true).plan(GOLD,ExactCount.of(1));
        h.assertTrue(revised.simulation()&&revised.missing().containsKey(AEItemKey.of(Items.DIAMOND))&&!revised.used().containsKey(IRON),"Same-tick remove/add invalidates old recipe index");
        System.out.println("VIDEO_CATALOG coldSteps="+a+" warmSteps="+b+" coldNs="+coldNs+" warmNs="+warmNs);h.succeed();
    });}
    @GameTest(template="empty",batch="video_components",timeoutTicks=60)
    public static void actualComponentVariantsFollowPatternRulesAndPermissions(GameTestHelper h){ready(h,f->{
        var input=new ItemStack(Items.GOLD_INGOT);input.set(DataComponents.CUSTOM_NAME,Component.literal("actual stored variant"));var actual=AEItemKey.of(input);f.stock.add(actual,12);
        @SuppressWarnings("unchecked") var recipe=(RecipeHolder<CraftingRecipe>)(Object)h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("minecraft:gold_nugget")).orElseThrow();
        var slots=new ItemStack[9];Arrays.fill(slots,ItemStack.EMPTY);slots[0]=new ItemStack(Items.GOLD_INGOT);
        var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(recipe,slots,new ItemStack(Items.GOLD_NUGGET,9),true,false),h.getLevel());
        h.assertTrue(pattern.getInputs()[0].isValid(actual,h.getLevel()),"Original AE recipe accepts named ingredient");
        f.grid.getCraftingService().addGlobalCraftingProvider(provider(List.of(pattern)));var out=AEItemKey.of(Items.GOLD_NUGGET);
        var snapshot=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),out,true);finish(snapshot);var plan=new ExactCraftingPlanner(snapshot,true).plan(out,ExactCount.of(90));
        h.assertTrue(!plan.simulation()&&plan.used().get(actual).compareTo(ExactCount.of(10))==0&&f.stock.get(actual)==12,"Actual acceptable component key reserved without mutation");
        f.deny[0]=true;snapshot=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),out,true);finish(snapshot);plan=new ExactCraftingPlanner(snapshot,true).plan(out,ExactCount.of(90));
        h.assertTrue(plan.simulation()&&plan.used().isEmpty()&&f.stock.get(actual)==12,"Visible but unextractable material never counts as owned");
        f.deny[0]=false;var strict=processing(h,GOLD,IRON);f.grid.getCraftingService().addGlobalCraftingProvider(provider(List.of(strict)));
        snapshot=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),IRON,true);finish(snapshot);plan=new ExactCraftingPlanner(snapshot,true).plan(IRON,ExactCount.of(1));
        h.assertTrue(plan.simulation(),"Strict processing component rule never weakened");h.succeed();
    });}
    @GameTest(template="empty",batch="video_catalog_async",timeoutTicks=160)
    public static void coldCatalogNoLongerLimitedToSixtyFourKeysPerTick(GameTestHelper h){ready(h,f->{
        var patterns=new ArrayList<IPatternDetails>();for(int i=0;i<4096;i++){
            var paper=new ItemStack(Items.PAPER);paper.set(DataComponents.CUSTOM_NAME,Component.literal("async catalog "+i));patterns.add(processing(h,IRON,AEItemKey.of(paper)));
        }
        patterns.add(processing(h,IRON,GOLD));f.grid.getCraftingService().addGlobalCraftingProvider(provider(patterns));f.stock.add(IRON,10);
        long tick=h.getLevel().getGameTime();var future=TimePlanning.submitExact(f.grid,IActionSource.empty(),h.getLevel(),GOLD,ExactCount.of(5),true);
        h.succeedWhen(()->{
            h.assertTrue(future.isDone(),"Asynchronous snapshot and worker eventually complete");
            try{
            var plan=future.get();h.assertTrue(!plan.simulation()&&plan.used().get(IRON).compareTo(ExactCount.of(5))==0,"Asynchronous plan has exact material ownership");
            System.out.println("VIDEO_ASYNC_CATALOG completedWithinTicks="+(h.getLevel().getGameTime()-tick));h.succeed();
        }catch(Exception failure){throw new RuntimeException(failure);}});
    });}
    @GameTest(template="empty",batch="video_byproduct",timeoutTicks=60)
    public static void cachedIndexPreservesSecondaryOutputs(GameTestHelper h){ready(h,f->{
        var diamond=AEItemKey.of(Items.DIAMOND);var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1),new GenericStack(diamond,2))),h.getLevel());
        f.grid.getCraftingService().addGlobalCraftingProvider(provider(List.of(pattern)));f.stock.add(IRON,10);
        for(int i=0;i<2;i++){var snapshot=ExactCraftingPlanner.snapshot(f.grid,IActionSource.empty(),h.getLevel(),diamond,true);finish(snapshot);h.assertTrue(snapshot.patterns(diamond).contains(pattern),"Secondary output indexed on cold and warm catalog");}
        h.succeed();
    });}
}
