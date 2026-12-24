package org.ae2ts.ae2ts;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class RelatedBranchGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),ORE=AEItemKey.of(Items.IRON_ORE),
            NUGGET=AEItemKey.of(Items.IRON_NUGGET),BLOCK=AEItemKey.of(Items.IRON_BLOCK);
    private static IPatternDetails pattern(GameTestHelper h,AEKey input,long count,AEKey output,long result){
        return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(input,count)),List.of(new GenericStack(output,result))),h.getLevel());
    }
    private static ExactCraftingPlanner.Source source(GameTestHelper h,List<IPatternDetails> recipes){
        return new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return k.equals(ORE)?100:k.equals(NUGGET)?900:k.equals(BLOCK)?100:0;}
            public List<IPatternDetails> patterns(AEKey k){return recipes.stream().filter(p->p.getOutputs().stream().anyMatch(s->s.what().equals(k))).toList();}
            public Collection<IPatternDetails> allPatterns(){return recipes;}
            public boolean canEmit(AEKey k){return false;}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
    }
    @GameTest(template="empty")
    public static void threeIronRoutesIncludeUnusedZeroBranchesAndRoundtrip(GameTestHelper h){
        var ore=pattern(h,ORE,1,IRON,1);var nuggets=pattern(h,NUGGET,9,IRON,1);var blocks=pattern(h,BLOCK,1,IRON,9);
        var unrelated=pattern(h,AEItemKey.of(Items.DIRT),1,AEItemKey.of(Items.DIAMOND),1);
        var source=source(h,List.of(ore,nuggets,blocks,unrelated));var plan=new ExactCraftingPlanner(source).plan(IRON,ExactCount.of(18));
        h.assertTrue(plan.tasks().size()==1,"Baseline planner chooses one route");
        var graph=PlanCycleGraph.from(plan,source::patterns);
        h.assertTrue(graph.recipes().size()==3&&graph.recipes().stream().filter(r->r.executions().equals("0")).count()==2,
                "All three iron routes appear, two unused routes have zero executions");
        int target=graph.materials().indexOf(IRON);
        h.assertTrue(graph.recipes().stream().allMatch(r->r.outputs().stream().anyMatch(out->out.material()==target)),"All branches point to the same iron node");
        h.assertTrue(!graph.materials().contains(AEItemKey.of(Items.DIAMOND))&&!graph.cyclic(),"Unrelated recipes omitted and unused routes do not create executable cycles");
        var summary=ExactPlanSummary.from(plan,"18",graph).asTimePlan();
        h.assertTrue(summary.getEntries().stream().noneMatch(row->row.getWhat().equals(NUGGET)||row.getWhat().equals(BLOCK)),"Display-only routes do not reserve materials or alter summary");
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{summary.write(b);var read=(ExactPlanSummary)appeng.menu.me.crafting.CraftingPlanSummary.read(b);
            h.assertTrue(read.cycles().equals(graph)&&b.readableBytes()==0,"Real summary wire roundtrip retains unused branches and identities");
        }finally{b.release();}
        var edited=new ExactCraftingPlanner(source).plan(IRON,ExactCount.of(18),Map.of(nuggets.getDefinition(),ExactCount.of(9),blocks.getDefinition(),ExactCount.ONE));
        h.assertTrue(!edited.simulation()&&edited.amount().compareTo(ExactCount.of(18))==0&&edited.tasks().size()==2
                &&edited.used().get(NUGGET).compareTo(ExactCount.of(81))==0&&edited.used().get(BLOCK).compareTo(ExactCount.ONE)==0
                &&!edited.used().containsKey(ORE),"Unused routes become 9 nugget batches plus 1 block batch, target stays18");
        var updated=PlanCycleGraph.from(edited,source::patterns);
        h.assertTrue(updated.recipes().stream().anyMatch(r->r.pattern().equals(ore.getDefinition())&&r.executions().equals("0")),"Previously used route remains editable after switching");
        var disabled=new ExactCraftingPlanner(source).plan(IRON,ExactCount.of(18),Map.of(ore.getDefinition(),ExactCount.ZERO,nuggets.getDefinition(),ExactCount.ZERO));
        h.assertTrue(!disabled.simulation()&&disabled.tasks().get(blocks).compareTo(ExactCount.of(2))==0,"Zero branches stay disabled while unassigned route supplies remainder");
        var rounded=new ExactCraftingPlanner(source).plan(IRON,ExactCount.of(18),Map.of(blocks.getDefinition(),ExactCount.of(19).divideCeiling(9)));
        h.assertTrue(rounded.tasks().get(blocks).compareTo(ExactCount.of(3))==0&&rounded.surplus().get(IRON).compareTo(ExactCount.of(9))==0,"Nonmultiple rounds to complete batches and surplus is accounted");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void alternativesStayBoundedAndDoNotExpandTheirOwnSuppliers(GameTestHelper h){
        var ore=pattern(h,ORE,1,IRON,1);var plan=new ExactCraftingPlanner(source(h,List.of(ore))).plan(IRON,ExactCount.of(18));
        var alternatives=new ArrayList<IPatternDetails>();alternatives.add(ore);
        for(int i=1;i<300;i++)alternatives.add(pattern(h,NUGGET,i,IRON,1));
        int[] calls={0};var graph=PlanCycleGraph.from(plan,key->{calls[0]++;return alternatives;});
        h.assertTrue(graph.truncated()&&graph.recipes().size()==PlanCycleGraph.MAX_RECIPES&&calls[0]==1,"Alternative enumeration remains bounded, active recipe retained first");
        h.assertTrue(graph.recipes().getFirst().executions().equals("18"),"Executed recipe precedes display alternatives");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void actualNetworkSnapshotUnusedBranchAuthorizationAndOfflineRejection(GameTestHelper h){
        var pos=new net.minecraft.core.BlockPos(1,2,1);
        h.setBlock(pos,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.setBlock(pos.east(),appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.runAtTickTime(15,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(pos.east());var grid=host.getMainNode().getGrid();
            var ore=pattern(h,ORE,1,IRON,1);var nuggets=pattern(h,NUGGET,9,IRON,1);var blocks=pattern(h,BLOCK,1,IRON,9);
            var provider=new appeng.api.networking.crafting.ICraftingProvider(){
                public List<IPatternDetails> getAvailablePatterns(){return List.of(ore,nuggets,blocks);}
                public boolean isBusy(){return false;}public boolean pushPattern(IPatternDetails p,KeyCounter[] inputs){return false;}
            };
            grid.getCraftingService().addGlobalCraftingProvider(provider);
            var future=TimePlanning.submitExact(grid,appeng.api.networking.security.IActionSource.empty(),h.getLevel(),IRON,ExactCount.of(18),true);
            h.succeedWhen(()->{
                h.assertTrue(future.isDone(),"Wait real sliced snapshot and worker");
                ExactCraftingPlan plan;try{plan=future.get();}catch(Exception e){throw new RuntimeException(e);}
                var graph=TimePlanning.relationships(future,plan);
                h.assertTrue(graph.recipes().size()==3,"Real asynchronous snapshot retains all iron producers");
                var player=GameTestPlayers.create(h);player.teleportTo(h.absolutePos(pos.east()).getX()+.5,h.absolutePos(pos).getY(),h.absolutePos(pos).getZ()+.5);
                var menu=new appeng.menu.me.crafting.CraftConfirmMenu(82,player.getInventory(),host);player.containerMenu=menu;
                try{
                    menu.setPlan(ExactPlanSummary.from(plan,"18",graph).asTimePlan());
                    h.assertTrue(PlanningPatterns.allowed(menu,player),"Real powered menu authorizes its player");
                    var unused=graph.recipes().stream().filter(r->r.executions().equals("0")).findFirst().orElseThrow();
                    h.assertTrue(PlanningPatternNetwork.branchPattern(menu,unused.pattern(),IRON)!=null,"Displayed unused online branch accepted");
                    h.assertTrue(PlanningPatternNetwork.branchPattern(menu,unused.pattern(),BLOCK)==null,"Forged output rejected");
                    var unrelated=pattern(h,ORE,2,IRON,3);
                    h.assertTrue(PlanningPatternNetwork.branchPattern(menu,unrelated.getDefinition(),IRON)==null,"Undisplayed forged pattern rejected");
                    grid.getCraftingService().removeGlobalCraftingProvider(provider);
                    h.assertTrue(PlanningPatternNetwork.branchPattern(menu,unused.pattern(),IRON)==null,"Same-frame offline producer cannot authorize an old displayed branch");
                }finally{player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);}
            });
        });
    }
}
