package org.ae2ts.ae2ts;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class PlanningPatternGameTests {
    private static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT),DIAMOND=AEItemKey.of(Items.DIAMOND);
    private static ItemStack pattern(AEKey in,AEKey out){return PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(in,1)),List.of(new GenericStack(out,1)));}
    private static void summary(CraftConfirmMenu menu){menu.setPlan(new ExactPlanSummary(ExactCount.of(10),"1",false,List.of(new CraftingPlanSummaryEntry(IRON,1,0,0))).asTimePlan());}
    @GameTest(template="empty",timeoutTicks=240)
    public static void realCpuCompletesEditedBranchAndReturnsExtra(GameTestHelper h){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,AEBlocks.INTERFACE.block());h.setBlock(3,1,1,AEBlocks.CRAFTING_STORAGE_64K.block());
        h.runAtTickTime(80,()->{
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var cpu=((appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1))).getCluster();var grid=host.getActionableNode().getGrid();
            var stock=new KeyCounter();stock.add(GOLD,20);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("branch inventory");}
                public long extract(AEKey k,long n,appeng.api.config.Actionable a,appeng.api.networking.security.IActionSource source){long take=Math.min(stock.get(k),n);if(a==appeng.api.config.Actionable.MODULATE)stock.remove(k,take);return take;}
                public long insert(AEKey k,long n,appeng.api.config.Actionable a,appeng.api.networking.security.IActionSource source){if(a==appeng.api.config.Actionable.MODULATE)stock.add(k,n);return n;}
                public void getAvailableStacks(KeyCounter out){out.addAll(stock);}
            }));
            var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(GOLD,2)),List.of(new GenericStack(IRON,3))),h.getLevel());int[] fired={0};
            grid.getCraftingService().addGlobalCraftingProvider(new appeng.api.networking.crafting.ICraftingProvider(){
                public List<appeng.api.crafting.IPatternDetails> getAvailablePatterns(){return List.of(p);}public boolean isBusy(){return false;}
                public boolean pushPattern(appeng.api.crafting.IPatternDetails pattern,KeyCounter[] input){fired[0]++;h.runAfterDelay(1,()->grid.getStorageService().getInventory().insert(IRON,3,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty()));return true;}
            });
            var plan=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
                public long available(AEKey k){return stock.get(k);}public List<appeng.api.crafting.IPatternDetails> patterns(AEKey k){return k.equals(IRON)?List.of(p):List.of();}
                public Collection<appeng.api.crafting.IPatternDetails> allPatterns(){return List.of(p);}public boolean canEmit(AEKey k){return false;}public net.minecraft.world.level.Level level(){return h.getLevel();}
            },true).plan(IRON,ExactCount.of(10),Map.of(p.getDefinition(),ExactCount.of(7)));
            h.assertTrue(ExactCpuJob.submit(cpu,grid,plan,appeng.api.networking.security.IActionSource.empty()).successful(),"Real CPU accepts whole branch plan");
            h.runAfterDelay(60,()->{h.assertTrue(fired[0]==7&&!cpu.isBusy()&&stock.get(GOLD)==6&&stock.get(IRON)==21,"Exactly7 firings pay14 gold and return10 target plus11 extra iron");h.succeed();});
        });
    }
    @GameTest(template="empty")
    public static void editedBranchKeepsTargetAndSurplus(GameTestHelper h){
        var block=AEItemKey.of(Items.IRON_BLOCK);var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
        var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(block,1)),List.of(new GenericStack(iron,9))),h.getLevel());
        var q=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(gold,2)),List.of(new GenericStack(block,1))),h.getLevel());
        var planner=new ExactCraftingPlanner(new ExactCraftingPlanner.Source(){
            public long available(AEKey key){return key.equals(gold)?100:0;}
            public List<appeng.api.crafting.IPatternDetails> patterns(AEKey key){return key.equals(iron)?List.of(p):key.equals(block)?List.of(q):List.of();}
            public Collection<appeng.api.crafting.IPatternDetails> allPatterns(){return List.of(p,q);}
            public boolean canEmit(AEKey key){return false;}public net.minecraft.world.level.Level level(){return h.getLevel();}
        },true);
        var plan=planner.plan(iron,ExactCount.of(90),Map.of(p.getDefinition(),ExactCount.of(20)));
        h.assertTrue(!plan.simulation()&&plan.amount().asLong().orElseThrow()==90,"Original final order remains90");
        h.assertTrue(plan.tasks().get(p).asLong().orElseThrow()==20&&plan.tasks().get(q).asLong().orElseThrow()==20,"Edited branch20 firings and upstream20 blocks");
        h.assertTrue(plan.used().get(gold).asLong().orElseThrow()==40&&plan.surplus().get(iron).asLong().orElseThrow()==90,"40 gold consumed,90 extra iron retained");
        h.assertTrue(!plan.schedule().isEmpty(),"Explicit executable witness retains all surplus-producing work");
        var graph=PlanCycleGraph.from(plan);h.assertTrue(graph.recipes().stream().anyMatch(r->p.getDefinition().equals(r.pattern())&&r.executions().equals("20")),"Stable recipe identity and real executions on graph");
        var reduced=planner.plan(iron,ExactCount.of(90),Map.of(p.getDefinition(),ExactCount.of(5)));
        h.assertTrue(reduced.simulation()&&reduced.missing().get(iron).asLong().orElseThrow()==45,"Insufficient forced branch reports missing45 rather than silently overrules edit");h.succeed();
    }
    @GameTest(template="empty")
    public static void nativeJeiRecipeFamilies(GameTestHelper h){
        var grid=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));grid.set(0,new ItemStack(Items.OAK_LOG));
        var input=net.minecraft.world.item.crafting.CraftingInput.ofPositioned(3,3,grid).input();
        var recipe=h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
        var original=PatternDetailsHelper.encodeCraftingPattern(recipe,grid.toArray(ItemStack[]::new),new ItemStack(Items.OAK_PLANKS,4),false,false);
        var stone=PlanningPatternEdit.encode(original,List.of(new ItemStack(Items.STONE)),List.of(new ItemStack(Items.STONE_BRICK_SLAB)),false,false,h.getLevel());
        var p=PatternDetailsHelper.decodePattern(stone,h.getLevel());h.assertTrue(p instanceof appeng.crafting.pattern.AEStonecuttingPattern&&p.getPrimaryOutput().what().equals(AEItemKey.of(Items.STONE_BRICK_SLAB))&&p.getPrimaryOutput().amount()==2,"Selected stonecutting recipe, real output count");
        var smith=PlanningPatternEdit.encode(stone,List.of(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),new ItemStack(Items.DIAMOND_SWORD),new ItemStack(Items.NETHERITE_INGOT)),List.of(new ItemStack(Items.DIRT)),false,false,h.getLevel());
        p=PatternDetailsHelper.decodePattern(smith,h.getLevel());h.assertTrue(p instanceof appeng.crafting.pattern.AESmithingTablePattern&&p.getPrimaryOutput().what().equals(AEItemKey.of(Items.NETHERITE_SWORD)),"Smithing real result ignores forged output");
        h.assertTrue(PlanningPatternEdit.encode(smith,List.of(GenericStack.wrapInItemStack(new GenericStack(IRON,1))),List.of(),false,false,h.getLevel()).isEmpty(),"Native family rejects generic processing input");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void craftingEditUsesRealRecipeAndTrimmedGrid(GameTestHelper h){
        var grid=new ArrayList<ItemStack>(Collections.nCopies(9,ItemStack.EMPTY));
        grid.set(6,new ItemStack(Items.OAK_PLANKS));grid.set(7,new ItemStack(Items.OAK_PLANKS));grid.set(8,new ItemStack(Items.OAK_PLANKS));
        var input=net.minecraft.world.item.crafting.CraftingInput.ofPositioned(3,3,grid).input();
        var recipe=h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,input,h.getLevel()).orElseThrow();
        var original=PatternDetailsHelper.encodeCraftingPattern(recipe,grid.toArray(ItemStack[]::new),new ItemStack(Items.OAK_SLAB,6),false,false);
        grid.set(6,new ItemStack(Items.BIRCH_PLANKS,64));grid.set(7,new ItemStack(Items.BIRCH_PLANKS,64));grid.set(8,new ItemStack(Items.BIRCH_PLANKS,64));
        var encoded=PlanningPatternEdit.encode(original,grid,List.of(new ItemStack(Items.DIAMOND,99)),true,true,h.getLevel());
        var result=(appeng.crafting.pattern.AECraftingPattern)PatternDetailsHelper.decodePattern(encoded,h.getLevel());
        h.assertTrue(result.getPrimaryOutput().what().equals(AEItemKey.of(Items.BIRCH_SLAB))&&result.getPrimaryOutput().amount()==6,"Server derives real six slabs, ignores forged output");
        h.assertTrue(result.canSubstitute()&&result.canSubstituteFluids(),"Both substitution flags preserved");
        h.assertTrue(result.getSparseInputs().stream().filter(Objects::nonNull).allMatch(s->s.amount()==1),"Ghost stack counts normalize to one per crafting slot");
        grid.set(7,ItemStack.EMPTY);h.assertTrue(PlanningPatternEdit.encode(original,grid,List.of(),false,false,h.getLevel()).isEmpty(),"Invalid crafting grid rejected");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=500,batch="planning_pattern_edit")
    public static void realPatternEditAutomaticallyReplansGraph(GameTestHelper h){
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(100,160,100));
        var state=AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState()
                .setValue(AccessPortBlock.FACING,net.minecraft.core.Direction.UP);
        var chunks=new HashSet<net.minecraft.world.level.ChunkPos>();
        for(var cell:RecursiveTimeEntropyBlueprint.cells(state)){
            var chunk=new net.minecraft.world.level.ChunkPos(origin.offset(cell.offset()));
            if(chunks.add(chunk)){level.setChunkForced(chunk.x,chunk.z,true);level.getChunk(chunk.x,chunk.z);}
        }
        level.setBlock(origin,state,2);
        for(var cell:RecursiveTimeEntropyBlueprint.cells(state))level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
        var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
        var center=RecursiveTimeEntropyBlueprint.rear(port);
        level.setBlock(center,TimeCoreRegistration.REVERSAL.block().get().defaultBlockState(),3);
        port.modules.setItem(0,new ItemStack(TimeUnitRegistration.MEMORY.item().get(),12));
        port.modules.setItem(1,new ItemStack(TimeUnitRegistration.PARALLEL.item().get(),10));
        port.modules.setItem(3,new ItemStack(TimeUnitRegistration.ENTROPY_REDUCTION.item().get(),50));
        port.setSwitchedOn(true);
        var terminal=center.below();
        level.setBlock(terminal,AEBlocks.INTERFACE.block().defaultBlockState(),3);
        level.setBlock(terminal.below(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        level.setBlock(terminal.east(),AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
        h.runAtTickTime(100,()->{
            port.refreshCubeAnimation();port.craftingCpu().refresh();
            h.assertTrue(org.ae2ts.ae2ts.block.TimeArrayCraftingCpu.presentOn(port.mainNode().getGrid()),"Actual online time array");
            var provider=(PatternProviderBlockEntity)level.getBlockEntity(terminal.east());var inv=provider.getLogic().getPatternInv();inv.setItemDirect(0,pattern(GOLD,IRON));
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)level.getBlockEntity(terminal);
            var player=GameTestPlayers.create(h);player.teleportTo(terminal.getX()+.5,terminal.getY(),terminal.getZ()+1.5);
            var menu=new CraftConfirmMenu(74,player.getInventory(),host);player.containerMenu=menu;
            var exact=(ExactOrderConfirmation)menu;exact.ae2ts$planExact(IRON,ExactCount.of(10),"10");
            int[] stage={0};Object[] old={null};
            h.succeedWhen(()->{
                menu.broadcastChanges();
                h.assertTrue(menu.isValidMenu(),"Menu stays valid throughout edit/replan");
                h.assertTrue(menu.getPlan()!=null,"Async summary ready");
                if(stage[0]==0){
                    var before=PlanRelationships.graph(menu.getPlan());h.assertTrue(before.materials().contains(GOLD),"Original graph uses gold");old[0]=menu.getPlan();
                    var session=PlanningPatterns.select(menu,IRON,1);h.assertTrue(session!=null,"Actual plan editable");for(int i=0;i<50&&session.scanning();i++)session.advance(menu);
                    ((PlanningPatternMenu)menu).ae2ts$patternSession(session);var entry=session.view().outputs().getFirst();
                    h.assertTrue(session.edit(menu,player,1,entry.handle(),entry.stack(),List.of(new ItemStack(Items.REDSTONE,2)),List.of(new ItemStack(Items.IRON_INGOT,3)),false,false),"Real provider pattern saved");stage[0]=1;
                }
                h.assertTrue(menu.getPlan()!=old[0]&&!((PlanningPatternMenu)menu).ae2ts$patternsDirty(),"Automatic replan completed");
                var graph=PlanRelationships.graph(menu.getPlan());if(stage[0]<3)h.assertTrue(graph.materials().contains(AEItemKey.of(Items.REDSTONE))&&!graph.materials().contains(GOLD),"Updated graph replaces gold with redstone");
                var plan=exact.ae2ts$currentExactPlan();if(stage[0]==1){h.assertTrue(plan.amount().asLong().orElseThrow()==10&&plan.tasks().values().iterator().next().asLong().orElseThrow()==4,"Original order preserved; new output count recalculates four batches");
                h.assertTrue(plan.missing().get(AEItemKey.of(Items.REDSTONE)).asLong().orElseThrow()==8,"Replan requires exactly eight redstone");}
                if(stage[0]==1){old[0]=menu.getPlan();exact.ae2ts$branchCount(plan.tasks().keySet().iterator().next().getDefinition(),ExactCount.of(7));stage[0]=2;h.assertTrue(false,"Wait branch replan");}
                var branch=exact.ae2ts$currentExactPlan();
                if(stage[0]==2){h.assertTrue(branch.amount().asLong().orElseThrow()==10&&branch.tasks().values().iterator().next().asLong().orElseThrow()==7,"Real menu branch edit retains target10 and forces7 batches");
                h.assertTrue(branch.missing().get(AEItemKey.of(Items.REDSTONE)).asLong().orElseThrow()==14&&branch.surplus().get(IRON).asLong().orElseThrow()==11,"Menu branch replan exposes14 materials and11 surplus");}
                if(stage[0]==2){
                    old[0]=menu.getPlan();var session=PlanningPatterns.select(menu,IRON,3);for(int i=0;i<50&&session.scanning();i++)session.advance(menu);
                    ((PlanningPatternMenu)menu).ae2ts$patternSession(session);var entry=session.view().outputs().getFirst();
                    h.assertTrue(session.edit(menu,player,3,entry.handle(),entry.stack(),List.of(new ItemStack(Items.DIAMOND,2)),List.of(new ItemStack(Items.IRON_INGOT,6)),false,false),"Pattern can change after branch quantity edit");stage[0]=3;h.assertTrue(false,"Wait replaced branch replan");
                }
                var replacement=exact.ae2ts$currentExactPlan();
                h.assertTrue(replacement.amount().asLong().orElseThrow()==10&&replacement.tasks().values().iterator().next().asLong().orElseThrow()==4,"Changed output3->6 preserves branch target21 rounded to24 in4 batches");
                h.assertTrue(replacement.missing().get(DIAMOND).asLong().orElseThrow()==8&&replacement.surplus().get(IRON).asLong().orElseThrow()==14,"Replacement branch consumes8 diamonds and retains14 surplus");
                player.containerMenu=player.inventoryMenu;level.getServer().getPlayerList().remove(player);
                for(var chunk:chunks)level.setChunkForced(chunk.x,chunk.z,false);
            });
        });
    }
    @GameTest(template="empty")
    public static void removedStepHidesExclusiveResourcesKeepsSharedAndExactCounts(GameTestHelper h){
        var removed=PatternDetailsHelper.decodePattern(pattern(GOLD,IRON),h.getLevel());
        var retained=PatternDetailsHelper.decodePattern(pattern(GOLD,DIAMOND),h.getLevel());
        var rows=List.<CraftingPlanSummaryEntry>of(new ExactPlanSummary.Entry(IRON,ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(100)),
                new ExactPlanSummary.Entry(GOLD,ExactCount.ZERO,ExactCount.of(200),ExactCount.ZERO),
                new ExactPlanSummary.Entry(DIAMOND,ExactCount.ZERO,ExactCount.ZERO,ExactCount.of(100)));
        var original=new ExactPlanSummary(ExactCount.of(6016),"100",false,rows).withTarget(IRON).asTimePlan().asInstantCompletion();
        var filtered=PlanningPatterns.withoutRemoved(original,List.of(removed,retained),List.of(removed));
        h.assertTrue(filtered instanceof ExactPlanSummary e&&e.timePlanning()&&e.instantCompletion()&&IRON.equals(e.target())&&e.exactBytes().compareTo(ExactCount.of(6016))==0,"Exact metadata and target preserved");
        h.assertTrue(filtered.getEntries().size()==2&&filtered.getEntries().stream().noneMatch(e->e.getWhat().equals(IRON)),"Removed output disappears");
        h.assertTrue(filtered.getEntries().stream().anyMatch(e->e.getWhat().equals(GOLD)),"Shared input remains");
        var all=PlanningPatterns.withoutRemoved(original,List.of(removed,retained),List.of(removed,retained));
        h.assertTrue(all.getEntries().isEmpty(),"All exclusive inputs and outputs disappear");h.succeed();
    }
    @GameTest(template="empty",templateNamespace="ae2ts",timeoutTicks=180)
    public static void realPatternsCategoriesPagesAndExtraction(GameTestHelper h) {
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get());h.setBlock(3,1,1,AEBlocks.INTERFACE.block());
        h.runAtTickTime(80,()->{
            var provider=(PatternProviderBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var inv=provider.getLogic().getPatternInv();
            for(int i=0;i<10;i++)inv.setItemDirect(i,pattern(GOLD,IRON));
            inv.setItemDirect(10,pattern(IRON,DIAMOND));inv.setItemDirect(11,pattern(IRON,IRON));
            var player=GameTestPlayers.create(h);player.teleportTo(h.absolutePos(new BlockPos(3,1,1)).getX()+0.5,h.absolutePos(new BlockPos(3,1,1)).getY(),h.absolutePos(new BlockPos(3,1,1)).getZ()+0.5);
            var host=(appeng.blockentity.misc.InterfaceBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
            var menu=new CraftConfirmMenu(73,player.getInventory(),host);player.containerMenu=menu;((TimePlanningMenu)menu).ae2ts$planningState(2);summary(menu);
            try {
                var timeSummary=menu.getPlan();
                for(int state:new int[]{0,1,2,3}){
                    ((TimePlanningMenu)menu).ae2ts$planningState(state);
                    menu.setPlan(new CraftingPlanSummary(10,false,timeSummary.getEntries()));
                    h.assertTrue(!TimePlanningMenu.active(menu)&&!PlanningPatterns.allowed(menu,player)
                            &&PlanningPatterns.select(menu,IRON,1)==null,"Ordinary/addon summary rejected despite stale time planning state="+state);
                    menu.setPlan(new ExactPlanSummary(ExactCount.of(10),"1",false,timeSummary.getEntries()));
                    h.assertTrue(!TimePlanningMenu.active(menu)&&PlanningPatterns.select(menu,IRON,1)==null,"Exact amount alone does not enable time pattern management");
                }
                menu.setPlan(timeSummary);
                h.assertTrue(PlanningPatterns.allowed(menu,player),"Real powered host and valid player");
                PlanningPatternNetwork.handle(player,new PlanningPatternNetwork.Request(menu.containerId,1,0,IRON,0,false));
                h.assertTrue(((PlanningPatternMenu)menu).ae2ts$patternView()!=null&&!((PlanningPatternMenu)menu).ae2ts$patternView().outputs().isEmpty(),"Initial request returns editable patterns without waiting for menu tick");
                var session=PlanningPatterns.select(menu,IRON,1);h.assertTrue(session!=null,"Plan material selectable");
                for(int i=0;i<50&&session.scanning();i++)session.advance(menu);
                var view=session.view();h.assertTrue(!view.scanning()&&view.outputCount()==11&&view.inputCount()==2,"Exact outputs, inputs and dual relation");
                h.assertTrue(view.outputs().size()==8&&view.inputs().size()==2,"Bounded real pattern pages");
                session.page(false,1);view=session.view();h.assertTrue(view.outputs().size()==3&&view.outputPage()==1,"Second page");
                int handle=view.outputs().getFirst().handle();
                var bridge=(PlanningPatternMenu)menu;bridge.ae2ts$patternSession(session);
                var editEntry=view.outputs().getFirst();var replacementInputs=List.of(new ItemStack(Items.REDSTONE,2));var replacementOutputs=List.of(new ItemStack(Items.IRON_INGOT,3));
                h.assertTrue(!session.edit(menu,player,999,editEntry.handle(),editEntry.stack(),replacementInputs,replacementOutputs,false,false),"Edit rejects stale revision");
                h.assertTrue(!session.edit(menu,player,1,editEntry.handle(),ItemStack.EMPTY,replacementInputs,replacementOutputs,false,false),"Edit rejects forged expected pattern");
                h.assertTrue(!session.edit(menu,player,1,editEntry.handle(),editEntry.stack(),List.of(),replacementOutputs,false,false),"Invalid encoding leaves actual slot unchanged");
                h.assertTrue(session.edit(menu,player,1,editEntry.handle(),editEntry.stack(),replacementInputs,replacementOutputs,false,false),"Actual remote processing pattern edited in place");
                var edited=PatternDetailsHelper.decodePattern(inv.getStackInSlot(8),h.getLevel());
                h.assertTrue(edited.getPrimaryOutput().amount()==3&&edited.getInputs()[0].getPossibleInputs()[0].amount()*edited.getInputs()[0].getMultiplier()==2,"Actual re-encoded input and output quantities");
                h.assertTrue(!session.edit(menu,player,1,editEntry.handle(),editEntry.stack(),replacementInputs,replacementOutputs,false,false),"Replay cannot overwrite newer pattern");
                h.assertTrue(bridge.ae2ts$patternsDirty(),"Edited plan blocks ordering until replan");
                // Restore this fixture's original pattern, then start a fresh query for original extraction regression.
                inv.setItemDirect(8,editEntry.stack());session=PlanningPatterns.select(menu,IRON,2);for(int i=0;i<50&&session.scanning();i++)session.advance(menu);session.page(false,1);view=session.view();handle=view.outputs().getFirst().handle();bridge.ae2ts$patternSession(session);
                menu.setPlan(new CraftingPlanSummary(10,false,timeSummary.getEntries()));
                PlanningPatternNetwork.handle(player,new PlanningPatternNetwork.Request(menu.containerId,2,2,null,handle,true));
                h.assertTrue(!session.take(menu,player,2,handle,true)&&!inv.getStackInSlot(8).isEmpty(),"Stale session and forged packet cannot extract in other planners");
                bridge.ae2ts$patternRemoved(pattern(GOLD,IRON));bridge.ae2ts$patternsChanged();
                menu.broadcastChanges();
                h.assertTrue(bridge.ae2ts$patternSession()==null&&!bridge.ae2ts$patternsDirty()
                        &&menu.getPlan().getEntries().size()==1,"Other planning clears session and neither filters rows nor triggers replan");
                menu.setPlan(timeSummary);
                h.assertTrue(!session.take(menu,player,999,handle,false),"Reject stale revision");
                menu.setCarried(new ItemStack(Items.STICK));h.assertTrue(!session.take(menu,player,2,handle,false),"Occupied cursor no swaps");menu.setCarried(ItemStack.EMPTY);
                h.assertTrue(session.take(menu,player,2,handle,false),"Real cursor extraction");
                h.assertTrue(menu.getCarried().is(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem()),"Actual encoded pattern delivered");
                h.assertTrue(inv.getStackInSlot(8).isEmpty(),"Exact provider slot removed");
                h.assertTrue(!session.take(menu,player,2,handle,true),"Replayed take never duplicates");
                menu.setCarried(ItemStack.EMPTY);
                int second=session.view().outputs().getFirst().handle();
                h.assertTrue(session.take(menu,player,2,second,true),"Shift extraction to actual inventory");
                h.assertTrue(player.getInventory().countItem(appeng.core.definitions.AEItems.PROCESSING_PATTERN.asItem())==1,"One real inventory pattern");
                h.assertTrue(((PlanningPatternMenu)menu).ae2ts$patternsDirty(),"Old plan blocked after remote edit");
                summary(menu);((PlanningPatternMenu)menu).ae2ts$patternRemoved(pattern(GOLD,IRON));
                h.assertTrue(menu.getPlan().getEntries().isEmpty(),"Repeated edits reapply filter to a new summary");
                h.assertTrue(menu.getPlan().getEntries().stream().noneMatch(e->e.getWhat().equals(IRON)),"Removed recipe resource disappears immediately");
                summary(menu); // New standalone query fixture, after validating removal on the prior plan.
                var other=PlanningPatterns.select(menu,IRON,2);for(int i=0;i<50&&other.scanning();i++)other.advance(menu);
                h.assertTrue(other.view().outputCount()==9,"Fresh query sees real removals");
                int stale=other.view().outputs().getFirst().handle();inv.setItemDirect(0,pattern(DIAMOND,GOLD));
                h.assertTrue(!other.take(menu,player,2,stale,true),"Changed encoded slot rejected");
                for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
                int full=other.view().outputs().get(1).handle();h.assertTrue(!other.take(menu,player,2,full,true),"Full inventory preserves remote pattern");
                h.assertTrue(PlanningPatterns.select(menu,DIAMOND,3)==null,"Cannot query key outside visible plan");
                provider.getMainNode().destroy();h.assertTrue(!other.take(menu,player,2,full,false),"Disconnected provider rejected");
                h.succeed();
            }finally{menu.setCarried(ItemStack.EMPTY);player.containerMenu=player.inventoryMenu;h.getLevel().getServer().getPlayerList().remove(player);}
        });
    }
}
