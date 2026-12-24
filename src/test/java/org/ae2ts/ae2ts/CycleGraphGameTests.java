package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.world.item.Items;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CycleGraphGameTests {
    private static GenericStack s(net.minecraft.world.item.Item i,long n){return new GenericStack(AEItemKey.of(i),n);}
    private static IPatternDetails p(GameTestHelper h,List<GenericStack> in,List<GenericStack> out){return PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in,out),h.getLevel());}
    static ExactCraftingPlan plan(GameTestHelper h,List<IPatternDetails> patterns,AEKey target,Map<AEKey,Long> stock){return new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
        public long available(AEKey k){return stock.getOrDefault(k,0L);}
        public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getPrimaryOutput().what().equals(k)).toList();}
        public boolean canEmit(AEKey k){return false;}
        public boolean infinite(AEKey k){return false;}
        public net.minecraft.world.level.Level level(){return h.getLevel();}
    },true).plan(target,ExactCount.of(10));}
    @GameTest(template="empty") public static void selectedCyclicRecipesAndCodec(GameTestHelper h){
        var a=AEItemKey.of(Items.DIAMOND);var fuel=AEItemKey.of(Items.REDSTONE);
        var first=p(h,List.of(s(Items.DIAMOND,1),s(Items.REDSTONE,1)),List.of(s(Items.EMERALD,1)));
        var second=p(h,List.of(s(Items.EMERALD,1)),List.of(s(Items.DIAMOND,2)));
        var unused=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.GOLD_INGOT,1)));
        for(boolean missing:List.of(false,true)){
            var plan=plan(h,List.of(first,second,unused),a,missing?Map.of(fuel,10L):Map.of(a,1L,fuel,10L));
            var summary=ExactPlanSummary.from(plan,"10").asTimePlan();var graph=summary.cycles();
            h.assertTrue(graph.cyclic()&&graph.recipes().size()==2&&graph.materials().size()==3,"Selected two-recipe ring and external fuel only");
            h.assertTrue(!graph.materials().contains(AEItemKey.of(Items.GOLD_INGOT)),"Unused recipes omitted");
            var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{summary.write(b);var read=(ExactPlanSummary)appeng.menu.me.crafting.CraftingPlanSummary.read(b);h.assertTrue(read.cycles().equals(graph)&&read.timePlanning(),"Actual packet roundtrip preserves cycles");}finally{b.release();}
        }
        var direct=plan(h,List.of(unused),AEItemKey.of(Items.GOLD_INGOT),Map.of(AEItemKey.of(Items.IRON_INGOT),10L));
        var directGraph=ExactPlanSummary.from(direct,"10").cycles();
        h.assertTrue(!directGraph.cyclic()&&directGraph.recipes().size()==1&&directGraph.materials().size()==2,"Acyclic order includes ingredient and product relation");
        var template=TemplateCycleGameTests.pattern(h,true,true);
        var actual=plan(h,List.of(template),AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),Map.of(AEItemKey.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),1L,AEItemKey.of(Items.DIAMOND),70L,AEItemKey.of(Items.NETHERRACK),10L));
        var graph=PlanCycleGraph.from(actual);h.assertTrue(graph.cyclic()&&graph.recipes().size()==1&&graph.materials().size()==3,"Self loop with two explicit consumables");
        h.assertTrue(graph.recipes().getFirst().inputs().stream().noneMatch(PlanCycleGraph.Link::alternative),"Duplicate substitution matches are not alternative edges");h.succeed();
    }
    @GameTest(template="empty") public static void relatedBranchesHideUnplannedGlassAndMarkMultiTarget(GameTestHelper h){
        var iron=AEItemKey.of(Items.IRON_INGOT);var diamond=AEItemKey.of(Items.DIAMOND);
        var quartz=AEItemKey.of(Items.QUARTZ);var blue=AEItemKey.of(Items.BLUE_STAINED_GLASS);
        var base=p(h,List.of(s(Items.IRON_INGOT,1)),List.of(s(Items.DIAMOND,1)));
        IPatternDetails active=new IPatternDetails(){
            public AEItemKey getDefinition(){return base.getDefinition();}
            public List<GenericStack> getOutputs(){return base.getOutputs();}
            public IInput[] getInputs(){return new IInput[]{new IInput(){
                public GenericStack[] getPossibleInputs(){return new GenericStack[]{s(Items.GLASS,1),s(Items.BLUE_STAINED_GLASS,1),s(Items.IRON_INGOT,1)};}
                public long getMultiplier(){return 1;}
                public boolean isValid(AEKey key,net.minecraft.world.level.Level level){return true;}
                public AEKey getRemainingKey(AEKey key){return null;}
            }};}
        };
        var related=p(h,List.of(s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,1),s(Items.QUARTZ,1)));
        var used=Map.<AEKey,ExactCount>of(iron,ExactCount.ONE);
        var tasks=Map.<IPatternDetails,ExactCount>of(active,ExactCount.ONE);
        var plan=new ExactCraftingPlan(diamond,ExactCount.ONE,ExactCount.ONE,used,Map.of(),Map.of(),tasks,Map.of(),false);
        var graph=PlanCycleGraph.from(plan,key->key.equals(diamond)?List.of(related):List.of());
        var relatedRecipe=graph.recipes().stream().filter(r->r.pattern().equals(related.getDefinition())).findFirst().orElseThrow();
        h.assertTrue(graph.materials().contains(iron)&&graph.materials().contains(AEItemKey.of(Items.REDSTONE))&&!graph.materials().contains(AEItemKey.of(Items.GLASS))&&!graph.materials().contains(blue)&&!graph.materials().contains(quartz),
                "Related unused patterns do not expand unplanned glass ingredients or co-products");
        h.assertTrue(relatedRecipe.outputs().size()==1&&graph.materials().get(relatedRecipe.outputs().getFirst().material()).equals(diamond),
                "Related unused pattern retains only the planned product");
        var activeRecipe=graph.recipes().stream().filter(r->r.pattern().equals(active.getDefinition())).findFirst().orElseThrow();
        h.assertTrue(relatedRecipe.multiTarget()&&!activeRecipe.multiTarget(),"Dashed lines follow declared targets, independent of the number of visible outputs");
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{graph.write(b);var read=PlanCycleGraph.read(b);h.assertTrue(read.equals(graph),"Multi-target marker survives graph packet codec");}
        finally{b.release();}
        h.succeed();
    }
    @GameTest(template="empty") public static void ordinaryAePlanKeepsNativeSummaryAndRelationships(GameTestHelper h){
        h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.INTERFACE.block());
        h.runAtTickTime(10,()->ordinary(h));
    }
    private static void ordinary(GameTestHelper h){
        var first=p(h,List.of(s(Items.IRON_INGOT,2)),List.of(s(Items.GOLD_INGOT,3)));
        var second=p(h,List.of(s(Items.GOLD_INGOT,1),s(Items.REDSTONE,1)),List.of(s(Items.DIAMOND,1)));
        var used=new KeyCounter();used.add(AEItemKey.of(Items.IRON_INGOT),4);used.add(AEItemKey.of(Items.REDSTONE),6);
        var job=new appeng.crafting.CraftingPlan(s(Items.DIAMOND,6),128,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(first,2L,second,6L));
        var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new net.minecraft.core.BlockPos(1,1,1));
        var summary=appeng.menu.me.crafting.CraftingPlanSummary.fromJob(host.getActionableNode().getGrid(),appeng.api.networking.security.IActionSource.empty(),job);
        h.assertTrue(!(summary instanceof ExactPlanSummary)&&summary.getUsedBytes()==128&&!summary.isSimulation(),"Native summary stays native");
        var graph=PlanRelationships.graph(summary);
        h.assertTrue(!graph.cyclic()&&graph.recipes().size()==2&&graph.materials().size()==4,"Full ordinary recipe chain included");
        var recipe=graph.recipes().stream().filter(r->r.outputs().stream().anyMatch(l->graph.materials().get(l.material()).equals(AEItemKey.of(Items.GOLD_INGOT)))).findFirst().orElseThrow();
        h.assertTrue(recipe.executions().equals("2")&&recipe.inputs().getFirst().amount().equals("2")&&recipe.outputs().getFirst().amount().equals("3"),"Executions and per-recipe material quantities retained");
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{summary.write(b);var read=appeng.menu.me.crafting.CraftingPlanSummary.read(b);
            h.assertTrue(!(read instanceof ExactPlanSummary)&&read.getUsedBytes()==128&&read.getEntries().size()==summary.getEntries().size()&&PlanRelationships.graph(read).equals(graph),"Ordinary native summary and graph packet roundtrip");
        }finally{b.release();}h.succeed();
    }
    @GameTest(template="empty") public static void graphRejectsInvalidWireIndices(GameTestHelper h){
        var b=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
        try{b.writeBoolean(true);b.writeBoolean(false);b.writeVarInt(0);b.writeVarInt(1);b.writeUtf("1");b.writeBoolean(true);b.writeVarInt(1);b.writeVarInt(5);b.writeUtf("1");b.writeBoolean(false);
            boolean refused=false;try{PlanCycleGraph.read(b);}catch(IllegalArgumentException expected){refused=true;}h.assertTrue(refused,"Malformed material reference rejected");
        }finally{b.release();}h.succeed();
    }
}
