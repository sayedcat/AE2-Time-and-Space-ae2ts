package org.ae2ts.ae2ts;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TemplateCycleGameTests {
    private static final AEItemKey TEMPLATE=AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
            DIAMOND=AEItemKey.of(Items.DIAMOND),STONE=AEItemKey.of(Items.NETHERRACK);
    static IPatternDetails pattern(GameTestHelper h,boolean substitute,boolean fluid){
        var inputs=new ItemStack[]{new ItemStack(Items.DIAMOND),TEMPLATE.toStack(),new ItemStack(Items.DIAMOND),
            new ItemStack(Items.DIAMOND),new ItemStack(Items.NETHERRACK),new ItemStack(Items.DIAMOND),
            new ItemStack(Items.DIAMOND),new ItemStack(Items.DIAMOND),new ItemStack(Items.DIAMOND)};
        var recipe=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(3,3,Arrays.asList(inputs)),h.getLevel()).orElseThrow();
        var output=recipe.value().assemble(CraftingInput.of(3,3,Arrays.asList(inputs)),h.getLevel().registryAccess());
        h.assertTrue(output.is(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)&&output.getCount()==2,"Actual vanilla template duplication recipe");
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeCraftingPattern(recipe,inputs,output,substitute,fluid),h.getLevel());
    }
    private static ExactCraftingPlan plan(GameTestHelper h,IPatternDetails p,long seed,long diamonds,long stone,long n,boolean time){
        return new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return k.equals(TEMPLATE)?seed:k.equals(DIAMOND)?diamonds:k.equals(STONE)?stone:0;}
            public List<IPatternDetails> patterns(AEKey k){return k.equals(TEMPLATE)?List.of(p):List.of();}
            public boolean canEmit(AEKey k){return false;}
            public boolean infinite(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        },time).plan(TEMPLATE,ExactCount.of(n));
    }
    private static void replay(GameTestHelper h,ExactCraftingPlan plan){
        var held=new HashMap<AEKey,Long>();plan.used().forEach((k,n)->held.put(k,n.asLong().orElseThrow()));
        var cursor=new ExactSchedule.Cursor(plan.schedule());long count=0;
        while(cursor.pattern()!=null){var p=cursor.pattern();h.assertTrue(++count<20000,"Compressed schedule replay bound");
            for(var in:p.getInputs()){
                var s=in.getPossibleInputs()[0];long n=Math.multiplyExact(s.amount(),in.getMultiplier());
                h.assertTrue(held.getOrDefault(s.what(),0L)>=n,"Physical seed and ingredients before every invocation");held.merge(s.what(),-n,Long::sum);
            }
            for(var out:p.getOutputs())held.merge(out.what(),out.amount(),Long::sum);cursor.dispatched();
        }
        h.assertTrue(count==plan.amount().asLong().orElseThrow(),"One net new template per invocation");
        held.merge(TEMPLATE,-plan.amount().asLong().orElseThrow(),Long::sum);
        for(var k:List.of(TEMPLATE,DIAMOND,STONE))h.assertTrue(held.getOrDefault(k,0L)==plan.surplus().getOrDefault(k,ExactCount.ZERO).asLong().orElseThrow(),"Independent exact conservation");
    }
    @GameTest(template="empty",timeoutTicks=1000) public static void actualVanillaRecipeBothSubstitutionSwitches(GameTestHelper h){
        for(boolean substitute:List.of(false,true))for(boolean fluid:List.of(false,true))for(boolean time:List.of(false,true)){
            var p=pattern(h,substitute,fluid);
            for(long n:new long[]{1,10,1000}){
                var result=plan(h,p,1,7*n,n,n,time);
                h.assertTrue(!result.simulation(),"One template starts any order with both switches "+substitute+"/"+fluid+" "+result.missing());
                h.assertTrue(result.used().get(TEMPLATE).asLong().orElseThrow()==1,"Reserve exactly one seed");
                h.assertTrue(result.used().get(DIAMOND).asLong().orElseThrow()==7*n&&result.used().get(STONE).asLong().orElseThrow()==n,"Actual copies pay all consumables");
                h.assertTrue(!result.schedule().isEmpty()&&!ExactPlanBridge.compatible(result),"Ordered exact execution retains seed");replay(h,result);
            }
            var empty=plan(h,p,0,7000,1000,1000,time);
            h.assertTrue(empty.simulation()&&empty.missing().get(TEMPLATE).asLong().orElseThrow()==1,"Missing startup seed is one, not 499");
            var shortFuel=plan(h,p,1,6999,1000,1000,time);
            h.assertTrue(shortFuel.simulation()&&shortFuel.missing().get(DIAMOND).asLong().orElseThrow()==1,"One missing diamond remains visible");
            var huge=plan(h,p,1,21000000000L,3000000000L,3000000000L,time);
            h.assertTrue(!huge.simulation()&&huge.schedule().size()<10,"Large order stays compressed");
        }
        System.out.println("TEMPLATE_CYCLE actual vanilla recipe; 4 switch modes x 2 planning modes; 1/10/1000 plus seed/fuel/3G");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=12000) public static void realTimeEntryExecutes1000TemplateCopies(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,appeng.core.definitions.AEBlocks.CRAFTING_STORAGE_64K.block());
        h.setBlock(1,2,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        h.runAtTickTime(80,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(2,1,1));
            var block=(appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(3,1,1));
            var grid=host.getActionableNode().getGrid();
            if(block.getActionableNode().getGrid()!=grid)appeng.api.networking.GridHelper.createConnection(block.getActionableNode(),host.getActionableNode());
            var cpu=block.getCluster();var p=pattern(h,true,true);
            var stock=new KeyCounter();stock.add(TEMPLATE,1);stock.add(DIAMOND,7000);stock.add(STONE,1000);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Template cycle fixture");}
                public long insert(AEKey k,long n,appeng.api.config.Actionable a,appeng.api.networking.security.IActionSource source){if(a==appeng.api.config.Actionable.MODULATE)stock.add(k,n);return n;}
                public long extract(AEKey k,long n,appeng.api.config.Actionable a,appeng.api.networking.security.IActionSource source){long got=Math.min(stock.get(k),n);if(a==appeng.api.config.Actionable.MODULATE)stock.remove(k,got);return got;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            int[] pushes={0};boolean[] restored={false};
            grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(p);}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails pattern,KeyCounter[] slots){
                    var got=new KeyCounter();for(var slot:slots)got.addAll(slot);
                    h.assertTrue(got.get(TEMPLATE)==1&&got.get(DIAMOND)==7&&got.get(STONE)==1,"Each real CPU dispatch includes exactly one seed and consumables");
                    pushes[0]++;h.runAfterDelay(1,()->{
                        if(pushes[0]==500&&!restored[0]){var nbt=new net.minecraft.nbt.CompoundTag();cpu.writeToNBT(nbt,h.getLevel().registryAccess());cpu.readFromNBT(nbt,h.getLevel().registryAccess());restored[0]=true;}
                        grid.getStorageService().getInventory().insert(TEMPLATE,2,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty());
                    });return true;
                }
            });
            h.runAfterDelay(5,()->{
                var source=appeng.api.networking.security.IActionSource.ofMachine(host);
                var future=TimePlanning.submit(grid,source,h.getLevel(),TEMPLATE,1000,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS,()->{throw new AssertionError("Template must not fall back to vanilla planner");});
                waitPlan(h,future,()->{try{
                    var plan=(TimePlan)future.get();h.assertTrue(plan.ordered()&&!plan.simulation(),"Real snapshot recognizes one-seed net growth");
                    var summary=CraftSummary(plan,grid,source);h.assertTrue(summary.timePlanning(),"Confirmation remains time planning");
                    var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
                    try{summary.write(buffer);h.assertTrue(appeng.menu.me.crafting.CraftingPlanSummary.read(buffer) instanceof ExactPlanSummary,"Real summary codec");}finally{buffer.release();}
                    var submitted=grid.getCraftingService().submitJob(plan,null,cpu,false,source);h.assertTrue(submitted.successful(),"Real service accepts ordered template plan");
                    pollCpu(h,cpu,stock,pushes,restored,0);
                }catch(Exception e){throw new RuntimeException(e);}},0);
            });
        });
    }
    private static ExactPlanSummary CraftSummary(TimePlan plan,appeng.api.networking.IGrid grid,appeng.api.networking.security.IActionSource source){return (ExactPlanSummary)appeng.menu.me.crafting.CraftingPlanSummary.fromJob(grid,source,plan);}
    private static void waitPlan(GameTestHelper h,java.util.concurrent.Future<?> future,Runnable ready,int ticks){h.runAfterDelay(1,()->{
        if(future.isDone()){ready.run();return;}h.assertTrue(ticks<3000,"Planning finishes");try{Thread.sleep(2);}catch(InterruptedException e){throw new RuntimeException(e);}waitPlan(h,future,ready,ticks+1);
    });}
    private static void pollCpu(GameTestHelper h,appeng.api.networking.crafting.ICraftingCPU cpu,KeyCounter stock,int[] pushes,boolean[] restored,int ticks){h.runAfterDelay(10,()->{
        if(cpu.isBusy()){h.assertTrue(ticks<10000,"1000 physical copies finish");pollCpu(h,cpu,stock,pushes,restored,ticks+10);return;}
        h.assertTrue(pushes[0]==1000&&restored[0],"All copies executed across in-flight save/reload");
        h.assertTrue(stock.get(TEMPLATE)==1001&&stock.get(DIAMOND)==0&&stock.get(STONE)==0,"1000 new templates plus original seed, exact costs");h.succeed();
    });}
}
