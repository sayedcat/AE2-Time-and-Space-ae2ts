package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class LargeExactPlannerGameTests {
    private static AEKey key(int i){var s=new ItemStack(Items.STONE);s.set(DataComponents.DAMAGE,i);return AEItemKey.of(s);}
    private record Fixture(AEKey output,AEKey raw,Map<AEKey,List<IPatternDetails>> recipes,long leaves){}
    private static Fixture tree(GameTestHelper h,int count){
        var keys=new ArrayList<AEKey>();for(int i=0;i<=count;i++)keys.add(key(i));
        var recipes=new LinkedHashMap<AEKey,List<IPatternDetails>>();long leaves=0;
        for(int i=0;i<count;i++){
            var inputs=new ArrayList<GenericStack>();
            for(int j=1;j<=8&&8*i+j<count;j++)inputs.add(new GenericStack(keys.get(8*i+j),1));
            if(inputs.isEmpty()){inputs.add(new GenericStack(keys.get(count),1));leaves++;}
            var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(keys.get(i),1))),h.getLevel());
            recipes.put(keys.get(i),List.of(p));
        }
        return new Fixture(keys.getFirst(),keys.getLast(),recipes,leaves);
    }
    private static ExactCraftingPlanner.Source source(GameTestHelper h,Fixture f,long stock){return new ExactCraftingPlanner.Source(){
        public long available(AEKey k){return k.equals(f.raw)?stock:0;}
        public List<IPatternDetails> patterns(AEKey k){return f.recipes.getOrDefault(k,List.of());}
        public boolean canEmit(AEKey k){return false;}
        public net.minecraft.world.level.Level level(){return h.getLevel();}
    };}
    @GameTest(template="empty",timeoutTicks=300)
    public static void nineThousandRecipesPlanExactAndSummaryExceedsOldRowLimit(GameTestHelper h){
        var f=tree(h,9000);long started=System.nanoTime();
        var src=source(h,f,0);var plan=new ExactCraftingPlanner(src).plan(f.output,ExactCount.of(7));
        h.assertTrue(plan.tasks().size()==9000,"Complete 9000 unique recipes, beyond old visit budget");
        h.assertTrue(plan.tasks().values().stream().allMatch(n->n.asLong().orElseThrow()==7),"Every recipe has exact seven executions");
        h.assertTrue(plan.missing().size()==1&&plan.missing().get(f.raw).asLong().orElseThrow()==7*f.leaves,"Exact shared leaf demand with missing inventory");
        var stocked=new ExactCraftingPlanner(source(h,f,7*f.leaves)).plan(f.output,ExactCount.of(7));
        h.assertTrue(!stocked.simulation()&&stocked.used().get(f.raw).asLong().orElseThrow()==7*f.leaves,"Finite inventory reserved once without overcount");
        h.assertTrue(stocked.bytes().compareTo(plan.bytes())==0,"Availability preserves memory cost");
        var summary=ExactPlanSummary.from(plan,"7");
        h.assertTrue(summary.getEntries().size()>8192,"Large plan is not rejected by old display row limit");
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{summary.write(buffer);var decoded=appeng.menu.me.crafting.CraftingPlanSummary.read(buffer);h.assertTrue(decoded.getEntries().size()==summary.getEntries().size(),"Large confirmation survives actual packet codec within byte budget");}finally{buffer.release();}
        System.out.println("AE2TS_LARGE_PLAN recipes=9000 leaves="+f.leaves+" elapsedMs="+(System.nanoTime()-started)/1000000);
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void visitAndMemoryLimitsAbortExplicitlyAndCancellationSurvives(GameTestHelper h){
        var f=tree(h,100);int old=Config.exactPlannerMaxVisits,nodes=Config.exactPlannerMaxTreeNodes;
        try{
            Config.exactPlannerMaxVisits=10;
            try{new ExactCraftingPlanner(source(h,f,0)).plan(f.output,ExactCount.ONE);h.fail("Limit must abort");}catch(ExactCraftingPlanner.BudgetExceeded ex){h.assertTrue(ex.getMessage().contains("visit limit")&&ex.getMessage().contains("10"),"Visit-specific diagnostics");}
            Config.exactPlannerMaxVisits=old;Config.exactPlannerMaxTreeNodes=10;
            try{new ExactCraftingPlanner(source(h,f,0)).plan(f.output,ExactCount.ONE);h.fail("Memory limit must abort");}catch(ExactCraftingPlanner.BudgetExceeded ex){h.assertTrue(ex.getMessage().contains("tree node"),"Memory-specific diagnostics");}
            Config.exactPlannerMaxTreeNodes=nodes;
            Thread.currentThread().interrupt();
            try{new ExactCraftingPlanner(source(h,f,0)).plan(f.output,ExactCount.ONE);h.fail("Cancellation must abort");}catch(java.util.concurrent.CancellationException expected){}finally{Thread.interrupted();}
        }finally{Config.exactPlannerMaxVisits=old;Config.exactPlannerMaxTreeNodes=nodes;}
        h.succeed();
    }
    @GameTest(template="empty",batch="large_snapshot",timeoutTicks=20000)
    public static void realNetworkSnapshotBeyond8192AndExplicitKeyLimit(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(2,1,1,appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.setBlock(3,1,1,org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get());
        var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(2,1,1));
        h.runAtTickTime(30,()->{
            var f=tree(h,9000);var grid=host.getMainNode().getGrid();
            h.assertTrue(TimePlanning.available(grid),"Online AE2TS CPU required for async planning");
            var patterns=f.recipes.values().stream().flatMap(List::stream).toList();
            grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return patterns;}
                public boolean isBusy(){return false;}
                public boolean pushPattern(IPatternDetails p,KeyCounter[] in){return false;}
            });
            var source=appeng.api.networking.security.IActionSource.ofMachine(host);
            int old=Config.exactPlannerMaxSnapshotKeys;
            try{
                Config.exactPlannerMaxSnapshotKeys=100;var small=ExactCraftingPlanner.snapshot(grid,source,h.getLevel(),f.output);
                try{while(!small.step()){}h.fail("Resource budget must abort");}catch(ExactCraftingPlanner.BudgetExceeded ex){h.assertTrue(ex.getMessage().contains("snapshot resource")&&ex.getMessage().contains("100"),"Snapshot-specific resource diagnostics");}
            }finally{Config.exactPlannerMaxSnapshotKeys=old;}
            // Ordinary snapshots are solved directly. Only time mode can enter the async queue.
            var ordinary=ExactCraftingPlanner.prepare(grid,source,h.getLevel(),f.output,ExactCount.ONE,false);
            var future=java.util.concurrent.CompletableFuture.completedFuture(ordinary.get());
            awaitNetworkPlan(h,future,f,()->{
                var timed=TimePlanning.submitExact(grid,source,h.getLevel(),f.output,ExactCount.ONE,true);
                awaitNetworkPlan(h,timed,f,h::succeed);
            });
        });
    }
    private static void awaitNetworkPlan(GameTestHelper h,java.util.concurrent.Future<ExactCraftingPlan> future,Fixture f,Runnable done){
        h.runAfterDelay(1,()->{
            if(!future.isDone()){awaitNetworkPlan(h,future,f,done);return;}
            try{var plan=future.get();h.assertTrue(plan.tasks().size()==9000&&plan.missing().get(f.raw).asLong().orElseThrow()==f.leaves,"Actual 9001-key network snapshot and worker produce complete exact plan");}
            catch(Exception ex){throw new RuntimeException(ex);}
            done.run();
        });
    }
}
