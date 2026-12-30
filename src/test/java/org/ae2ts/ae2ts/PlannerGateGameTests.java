package org.ae2ts.ae2ts;

import appeng.api.networking.GridHelper;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.crafting.CraftAmountMenu;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlannerGateGameTests {
    @GameTest(template="empty",batch="planner_gate_spatial",timeoutTicks=360)
    public static void spatialArrayAloneUsesNativePreview(GameTestHelper h) {
        EquivalentMatterGameTests.setup(h,0,8,false,f->{
            var input=AEItemKey.of(Items.OAK_LOG);
            var output=AEItemKey.of(Items.OAK_PLANKS);
            var slots=EquivalentMatterGameTests.slots();
            slots[0]=new ItemStack(Items.OAK_LOG);
            f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",slots,new ItemStack(Items.OAK_PLANKS,4)));
            f.stock().add(input,250);
            h.assertTrue(f.grid().getCraftingService().getCpus().isEmpty()&&!TimePlanning.available(f.grid()),"Spatial array cannot grant time planning");
            var rejected=TimePlanning.submitExact(f.grid(),IActionSource.empty(),h.getLevel(),output,ExactCount.of(1000));
            h.assertTrue(rejected.isDone()&&TimePlanning.state(rejected)==0,"Direct exact requests never enter the queue");
            var pos=f.port().getBlockPos().offset(5,0,0);
            h.getLevel().setBlock(pos,AEBlocks.INTERFACE.block().defaultBlockState(),3);
            h.runAfterDelay(5,()->{
                var host=(InterfaceBlockEntity)h.getLevel().getBlockEntity(pos);
                GridHelper.createConnection(f.port().getActionableNode(),host.getActionableNode());
                h.runAfterDelay(35,()->{
                    var player=GameTestPlayers.create(h);
                    player.setPos(pos.getCenter());
                    CraftAmountMenu.open(player,MenuLocators.forBlockEntity(host),output,1);
                    var amount=(CraftAmountMenu)player.containerMenu;
                    OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(amount.containerId,"1e40",false,false));
                    h.assertTrue(player.containerMenu==amount&&f.stock().get(input)==250,"Beyond-long request is rejected intact");
                    amount.confirm(1000,false,true);
                    var menu=(CraftConfirmMenu)player.containerMenu;
                    awaitPreview(h,player,menu,()->{
                        h.assertTrue(!(menu.getPlan() instanceof ExactPlanSummary)&&!TimePlanningMenu.active(menu)
                                &&((ExactOrderConfirmation)menu).ae2ts$currentExactPlan()==null,"AE preview remains native");
                        h.assertTrue(!menu.isAutoStart() && f.stock().get(input)==250 && f.stock().get(output)==0,"Next only previews");
                        h.assertTrue(((TimePlanningMenu)menu).ae2ts$planningState()==TimePlanningMenu.NATIVE_INSTANT,"Only the execution hint is sent");
                        if(net.neoforged.fml.ModList.get().isLoaded("neoecoae")){
                            var revision=MachineReflection.call(menu,"neoecoae$getDisplayedPlanRevision");
                            h.assertTrue((boolean)MachineReflection.call(menu,"neoecoae$lockDisplayedPlan",revision),
                                    "NeoEcoAE accepts its displayed plan revision "+revision);
                        }
                        menu.startJob();
                        h.assertTrue(player.containerMenu!=menu && f.stock().get(input)==0 && f.stock().get(output)==1000,"Start settles AE recipe exactly once");
                        menu.startJob();
                        h.assertTrue(f.stock().get(output)==1000,"Old preview cannot repeat");
                        h.runAfterDelay(6,()->{
                            f.stock().add(input,750_000_000);
                            CraftAmountMenu.open(player,MenuLocators.forBlockEntity(host),output,1);
                            OrderAmountNetwork.handle(player,new OrderAmountNetwork.Request(player.containerMenu.containerId,"3000000000",false,false));
                            var large=(CraftConfirmMenu)player.containerMenu;
                            awaitPreview(h,player,large,()->{
                                var result=(appeng.api.networking.crafting.ICraftingPlan)MachineReflection.get(large,"result");
                                h.assertTrue(!(result instanceof TimePlan)&&result.finalOutput().amount()==3_000_000_000L
                                        &&!result.simulation()&&f.stock().get(input)==750_000_000,"AE service preserves long amounts without truncation");
                                player.closeContainer();
                                player.discard();
                                h.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest(template="empty",batch="planner_gate_eco",timeoutTicks=550)
    public static void ecoOnlyPreviewRemainsOwnedByEco(GameTestHelper h) {
        if(!net.neoforged.fml.ModList.get().isLoaded("neoecoae")){h.succeed();return;}
        EquivalentMatterGameTests.setup(h,0,8,false,f->{
            var input=AEItemKey.of(Items.OAK_LOG);
            var output=AEItemKey.of(Items.OAK_PLANKS);
            var slots=EquivalentMatterGameTests.slots();
            slots[0]=new ItemStack(Items.OAK_LOG);
            f.publish(EquivalentMatterGameTests.craft(h,"oak_planks",slots,new ItemStack(Items.OAK_PLANKS,4)));
            f.stock().add(input,250);
            var origin=f.port().getBlockPos().offset(5,0,0);
            var level=h.getLevel();
            level.setBlock(origin,AEBlocks.INTERFACE.block().defaultBlockState(),3);
            var ids=new String[]{"computation_system_l4","computation_threading_core_l4","computation_drive"};
            for(int i=0;i<ids.length;i++){
                var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("neoecoae:"+ids[i]));
                level.setBlock(origin.offset(i,0,-4),block.defaultBlockState(),3);
            }
            h.runAfterDelay(15,()->{
                var host=(InterfaceBlockEntity)level.getBlockEntity(origin);
                GridHelper.createConnection(f.port().getActionableNode(),host.getActionableNode());
                Object cluster;
                try {
                    var type=Class.forName("cn.dancingsnow.neoecoae.multiblock.cluster.NEComputationCluster");
                    cluster=type.getConstructor(net.minecraft.core.BlockPos.class,net.minecraft.core.BlockPos.class)
                            .newInstance(origin.offset(0,0,-4),origin.offset(2,0,-4));
                } catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
                for(int i=0;i<ids.length;i++){
                    var be=level.getBlockEntity(origin.offset(i,0,-4));
                    MachineReflection.call(cluster,"addBlockEntity",be);
                    MachineReflection.call(be,"updateCluster",cluster);
                    var node=(appeng.api.networking.IManagedGridNode)MachineReflection.call(be,"getMainNode");
                    GridHelper.createConnection(node.getNode(),host.getActionableNode());
                }
                var cell=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("neoecoae:eco_computation_cell_l4"));
                MachineReflection.call(level.getBlockEntity(origin.offset(2,0,-4)),"setCellStack",new ItemStack(cell));
                MachineReflection.call(cluster,"updateFormed",true);
                h.runAfterDelay(35,()->{
                    var cpus=f.grid().getCraftingService().getCpus();
                    h.assertTrue(cpus.contains(MachineReflection.call(cluster,"getFakeCPU"))&&!TimePlanning.available(f.grid()),
                            "Online NeoEcoAE CPU must not activate AE2TS planning: "+cpus);
                    var player=GameTestPlayers.create(h);
                    player.setPos(origin.getCenter());
                    CraftAmountMenu.open(player,MenuLocators.forBlockEntity(host),output,1);
                    ((CraftAmountMenu)player.containerMenu).confirm(1000,false,false);
                    var menu=(CraftConfirmMenu)player.containerMenu;
                    awaitPreview(h,player,menu,()->{
                        h.assertTrue(!(menu.getPlan() instanceof ExactPlanSummary)&&!TimePlanningMenu.active(menu)
                                &&!(MachineReflection.get(menu,"result") instanceof TimePlan),"No AE2TS plan on an ECO-only grid");
                        var revision=(long)MachineReflection.get(menu,"neoecoae$diagnosticsVersion");
                        var displayed=(java.util.Map<?,?>)MachineReflection.get(menu,"neoecoae$displayedPlans");
                        h.assertTrue(displayed.containsKey(revision) && (boolean)MachineReflection.call(menu,"neoecoae$lockDisplayedPlan",revision),
                                "NeoEcoAE accepts the transmitted plan revision "+revision+" in "+displayed.keySet());
                        menu.startJob();
                        h.assertTrue(player.containerMenu!=menu && f.stock().get(input)==0 && f.stock().get(output)==1000,
                                "ECO confirmation completes the spatial order once");
                        player.discard();
                        h.succeed();
                    });
                });
            });
        });
    }

    private static void awaitPreview(GameTestHelper h,ServerPlayer player,CraftConfirmMenu menu,Runnable next) {
        menu.broadcastChanges();
        h.assertTrue(menu.isValidMenu()&&player.containerMenu==menu,"Confirmation stays open");
        if(menu.getPlan()!=null)next.run();
        else h.runAfterDelay(1,()->awaitPreview(h,player,menu,next));
    }

    @GameTest(template="empty",batch="planner_gate_change",timeoutTicks=460)
    public static void addingAndRemovingOwnCpuSwitchesPlanner(GameTestHelper h) {
        EquivalentMatterGameTests.setup(h,0,7,true,f->{
            var output=AEItemKey.of(Items.GOLD_INGOT);
            var input=AEItemKey.of(Items.GOLD_BLOCK);
            f.publish(EquivalentMatterGameTests.gold(h));
            f.stock().add(input,2);
            var grid=f.grid();
            h.assertTrue(!grid.getCraftingService().getCpus().isEmpty()&&!TimePlanning.available(grid),"Ordinary CPUs do not enable time planning");
            var terminal=f.port().getBlockPos().offset(5,0,0);
            h.getLevel().setBlock(terminal,AEBlocks.INTERFACE.block().defaultBlockState(),3);
            h.runAfterDelay(5,()->{
                var host=(InterfaceBlockEntity)h.getLevel().getBlockEntity(terminal);
                GridHelper.createConnection(f.port().getActionableNode(),host.getActionableNode());
                h.runAfterDelay(35,()->{
                    var player=GameTestPlayers.create(h);
                    player.setPos(terminal.getCenter());
                    appeng.menu.MenuOpener.open(CraftConfirmMenu.TYPE,player,MenuLocators.forBlockEntity(host));
                    var menu=(CraftConfirmMenu)player.containerMenu;
                    checkCpuChanges(h,f,player,menu,output,input);
                });
            });
        });
    }
    private static void checkCpuChanges(GameTestHelper h,EquivalentMatterGameTests.Fixture f,ServerPlayer player,
                                        CraftConfirmMenu menu,AEItemKey output,AEItemKey input) {
        ((ExactOrderConfirmation)menu).ae2ts$planExact(output,ExactCount.of(10),"5*2");
        awaitPreview(h,player,menu,()->{
            h.assertTrue(!(MachineReflection.get(menu,"result") instanceof TimePlan)
                    &&!(menu.getPlan() instanceof ExactPlanSummary),"Explicit requests use AE when only an AE CPU exists");
            var pos=f.port().getBlockPos().offset(3,0,-1);
            h.getLevel().setBlock(pos,SpacetimeCraftingRegistration.BLOCK.get().defaultBlockState(),3);
            h.runAfterDelay(50,()->{
                h.assertTrue(TimePlanning.available(f.grid()),"Online spacetime crafting unit enables time planning");
                menu.setPlan(null);
                h.assertTrue(menu.planJob(output,10,CalculationStrategy.REPORT_MISSING_ITEMS),"Replan started");
                awaitPreview(h,player,menu,()->{
                    h.assertTrue(MachineReflection.get(menu,"result") instanceof TimePlan && TimePlanningMenu.active(menu),"Service routes to time planning");
                    var queued=f.grid().getCraftingService().beginCraftingCalculation(h.getLevel(),IActionSource::empty,output,10,
                            CalculationStrategy.REPORT_MISSING_ITEMS);
                    h.assertTrue(TimePlanning.state(queued)>0,"Second request initially eligible");
                    h.getLevel().removeBlock(pos,false);
                    h.runAfterDelay(50,()->{
                        h.assertTrue(!TimePlanning.available(f.grid()),"Removing last mod CPU disables time planning");
                        h.assertTrue(queued.isDone() && !queued.isCancelled() && !(queued.resultNow() instanceof TimePlan)
                                && TimePlanning.state(queued)==0,"Losing the last CPU before calculation resumes the native service");
                        menu.startJob();
                        awaitPreview(h,player,menu,()->{
                            h.assertTrue(!(MachineReflection.get(menu,"result") instanceof TimePlan)
                                    &&!TimePlanningMenu.active(menu)&&f.stock().get(input)==2,"Old confirmation refreshes with AE and spends nothing");
                            player.discard();
                            h.succeed();
                        });
                    });
                });
            });
        });
    }
}
