package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MixedCraftingGameTests {
 static final AEItemKey IRON=AEItemKey.of(Items.IRON_INGOT),GOLD=AEItemKey.of(Items.GOLD_INGOT);
 @GameTest(template="hollow_empty",batch="mixed_eco_native",timeoutTicks=3000) public static void ecoPlanEcoCpu(GameTestHelper h){chain(h,"eco",false);}
 @GameTest(template="hollow_empty",batch="mixed_wheel_native",timeoutTicks=3000) public static void ecoPlanWheelCpu(GameTestHelper h){chain(h,"wheel",false);}
 @GameTest(template="hollow_empty",batch="mixed_array_native",timeoutTicks=3000) public static void ecoPlanArrayCpu(GameTestHelper h){chain(h,"array",false);}
 @GameTest(template="hollow_empty",batch="mixed_eco_exact",timeoutTicks=3000) public static void timePlanEcoCpu(GameTestHelper h){chain(h,"eco",true);}
 @GameTest(template="hollow_empty",batch="mixed_wheel_exact",timeoutTicks=3000) public static void timePlanWheelCpu(GameTestHelper h){chain(h,"wheel",true);}
 @GameTest(template="hollow_empty",batch="mixed_array_exact",timeoutTicks=3000) public static void timePlanArrayCpu(GameTestHelper h){chain(h,"array",true);}
 static Object construct(String name,Object...args){try{for(var c:Class.forName(name).getConstructors())if(c.getParameterCount()==args.length)return c.newInstance(args);throw new IllegalArgumentException(name);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static Object staticCall(String type,String name,Object...args){try{for(var m:Class.forName(type).getMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length)return m.invoke(null,args);throw new IllegalArgumentException(type+name);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 static void receiver(IGrid grid,IPatternDetails pattern,net.neoforged.neoforge.items.IItemHandler inv,AEItemKey input){
  grid.getCraftingService().addGlobalCraftingProvider(new ICraftingProvider(){
   public List<IPatternDetails> getAvailablePatterns(){return List.of(pattern);}
   public boolean isBusy(){return !inv.getStackInSlot(0).isEmpty();}
   public boolean pushPattern(IPatternDetails p,KeyCounter[] in){
    long n=in[0].get(input);if(n!=1||!inv.insertItem(0,input.toStack(1),true).isEmpty())return false;
    if(!inv.insertItem(0,input.toStack(1),false).isEmpty())throw new IllegalStateException("Simulated handoff changed");in[0].clear();return true;
   }
  });
 }
 @SuppressWarnings("unchecked") static void chain(GameTestHelper h,String cpuKind,boolean exact){
  appeng.me.cluster.MBCalculator.setModificationInProgress(null);
  var level=h.getLevel();var origin=h.absolutePos(new BlockPos(56,3,56));
  var port=EulerTimeArrayGameTests.build(h);
  for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())level.setBlock(c.at(origin,Direction.NORTH),c.block().defaultBlockState(),3);
  var factory=(org.ae2ts.ae2ts.factory.FactoryBlockEntity)level.getBlockEntity(origin);var provider=factory.provider();
  level.setBlock(provider.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  var ecoPos=origin.offset(10,0,0);var ltPos=origin.offset(12,0,0);
  level.setBlock(ecoPos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neoecoae:integrated_working_station")).defaultBlockState(),3);
  level.setBlock(ltPos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2lt:lightning_simulation_room")).defaultBlockState(),3);
  String[] ids={"computation_system_l4","computation_threading_core_l4","computation_drive"};
  if(cpuKind.equals("eco"))for(int i=0;i<3;i++)level.setBlock(origin.offset(i,0,-4),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neoecoae:"+ids[i])).defaultBlockState(),3);
  var copper=AEItemKey.of(Items.COPPER_INGOT);var diamond=AEItemKey.of(Items.DIAMOND);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(GOLD,2)),List.of(new GenericStack(diamond,3)));
  provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
  var recipes=new ArrayList<net.minecraft.world.item.crafting.RecipeHolder<?>>(level.getRecipeManager().getRecipes());recipes.removeIf(r->r.id().getNamespace().equals("mixed_test"));
  var ecoRecipe=(net.minecraft.world.item.crafting.Recipe<?>)construct("cn.dancingsnow.neoecoae.recipe.IntegratedWorkingStationRecipe",List.of(net.neoforged.neoforge.common.crafting.SizedIngredient.of(Items.IRON_INGOT,1)),new net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient(net.neoforged.neoforge.fluids.crafting.FluidIngredient.empty(),1),new ItemStack(Items.COPPER_INGOT),net.neoforged.neoforge.fluids.FluidStack.EMPTY,100,4);
  Object ltIngredient=construct("com.moakiee.ae2lt.machine.lightningchamber.recipe.LightningSimulationIngredient",net.minecraft.world.item.crafting.Ingredient.of(Items.COPPER_INGOT),1);
  Object tier;AEKey lightning;try{tier=Class.forName("com.moakiee.ae2lt.me.key.LightningKey$Tier").getEnumConstants()[0];lightning=(AEKey)Class.forName("com.moakiee.ae2lt.me.key.LightningKey").getField("HIGH_VOLTAGE").get(null);}catch(Exception e){throw new IllegalStateException(e);}
  var ltRecipe=(net.minecraft.world.item.crafting.Recipe<?>)construct("com.moakiee.ae2lt.machine.lightningchamber.recipe.LightningSimulationRecipe",1000,List.of(ltIngredient),new ItemStack(Items.GOLD_INGOT),800L,1,tier);
  recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(ResourceLocation.parse("mixed_test:eco"),ecoRecipe));
  recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(ResourceLocation.parse("mixed_test:lt"),ltRecipe));
  recipes.add(new net.minecraft.world.item.crafting.RecipeHolder<>(ResourceLocation.parse("mixed_test:factory"),new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(GOLD,2)),List.of(new GenericStack(diamond,3)),3,0)));
  level.getRecipeManager().replaceRecipes(recipes);
  boolean[] setup={false};h.runAtTickTime(90,()->{
   if(setup[0])return;setup[0]=true;
   GridHelper.createConnection(port.mainNode().getNode(),provider.getMainNode().getNode());var grid=provider.getMainNode().getGrid();
   var ecoBe=level.getBlockEntity(ecoPos);var ltBe=level.getBlockEntity(ltPos);
   for(var be:List.of(ecoBe,ltBe))GridHelper.createConnection(((IManagedGridNode)MachineReflection.call(be,"getMainNode")).getNode(),provider.getMainNode().getNode());
   var stock=new KeyCounter();stock.set(IRON,100);stock.set(lightning,100);
   grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
    public Component getDescription(){return Component.literal("Mixed chain finite inventory");}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){long v=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,v);return v;}
    public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
    public void getAvailableStacks(KeyCounter c){c.addAll(stock);}
   }));
   var ecoInput=(appeng.api.inventories.InternalInventory)MachineReflection.get(ecoBe,"inputInv");var ecoOutput=(appeng.api.inventories.InternalInventory)MachineReflection.get(ecoBe,"outputInv");
   var ltInv=(net.neoforged.neoforge.items.IItemHandlerModifiable)MachineReflection.call(ltBe,"getInventory");
   var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(copper,1))),level);
   var q=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(copper,1)),List.of(new GenericStack(GOLD,1))),level);
   receiver(grid,p,ecoInput.toItemHandler(),IRON);receiver(grid,q,ltInv,copper);
   MachineReflection.call(MachineReflection.call(ltBe,"getEnergyStorage"),"receiveEnergy",100000,false);
   AddonFeedingGameTests.Cpu addon=cpuKind.equals("array")?null:AddonFeedingGameTests.pool(h,cpuKind,origin,provider);
   ICraftingCPU selector=addon==null?port.craftingCpu().cluster:addon.selector();
   if(cpuKind.equals("eco"))appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)addon.pool());
   provider.getLogic().updatePatterns();
   h.onEachTick(()->{
    for(int i=0;i<2;i++){
     ItemStack out=i==0?ecoOutput.getStackInSlot(0):ltInv.getStackInSlot(4);if(out.isEmpty())continue;
     long accepted=grid.getStorageService().getInventory().insert(AEItemKey.of(out),out.getCount(),Actionable.MODULATE,IActionSource.empty());
     if(accepted>0){var rest=out.copy();rest.shrink((int)accepted);if(i==0)ecoOutput.setItemDirect(0,rest);else ltInv.setStackInSlot(4,rest);}
    }
   });
   boolean[] started={false};h.runAfterDelay(10,()->{
    if(started[0])return;started[0]=true;
    java.util.concurrent.Future<?> future=exact?TimePlanning.submitExact(grid,IActionSource.empty(),level,diamond,ExactCount.of(9),true)
     :(java.util.concurrent.Future<?>)staticCall("cn.dancingsnow.neoecoae.grid.crafting.planner.ECOPlanningService","begin",level,grid,IActionSource.empty(),diamond,9L,CalculationStrategy.REPORT_MISSING_ITEMS,construct("cn.dancingsnow.neoecoae.api.me.planning.ECOPlannerOptions",true,false,Set.of()));
    boolean[] submitted={false};h.succeedWhen(()->{
     if(!submitted[0]){
      h.assertTrue(future.isDone(),"Mixed chain calculated");Object plan;try{plan=future.get();}catch(Exception e){throw new IllegalStateException(e);}
      ICraftingSubmitResult result;
      if(exact){var ep=(ExactCraftingPlan)plan;h.assertFalse(ep.simulation(),"Time planner resolves all three stages: "+ep.missing());result=ExactCpuJob.submit(selector,grid,ep,IActionSource.empty());}
      else{var np=(ICraftingPlan)plan;h.assertFalse(np.simulation(),"ECO planner resolves all three stages");result=grid.getCraftingService().submitJob(np,null,selector,true,IActionSource.empty());}
      h.assertTrue(result.successful(),"Mixed order submitted "+cpuKind+" exact="+exact+" "+result.errorCode());submitted[0]=true;
     }
     if(stock.get(diamond)!=9&&h.getTick()%200==0&&addon!=null){for(var cpu:addon.children())System.out.println("MIXED WAIT "+cpuKind+" exact="+exact+" busy="+cpu.isBusy()+" output="+stock.get(diamond)+" pending="+MachineReflection.call(ExactCpuJob.logic(cpu),"getFinalJobOutput"));}
     h.assertTrue(stock.get(diamond)==9,"Mixed order completes: diamond="+stock.get(diamond)+" iron="+stock.get(IRON)+" copper="+stock.get(copper)+" gold="+stock.get(GOLD)+" factory="+factory.taskViews(0,10));
     h.assertTrue(stock.get(IRON)==94&&stock.get(lightning)==94&&stock.get(copper)==0&&stock.get(GOLD)==0,"All three real recipes conserve input, lightning and intermediate products");
     h.assertFalse(factory.hasContents(),"Factory completely drained");
     h.assertTrue(ecoInput.getStackInSlot(0).isEmpty()&&ecoOutput.getStackInSlot(0).isEmpty()&&ltInv.getStackInSlot(0).isEmpty()&&ltInv.getStackInSlot(4).isEmpty(),"Real addon machine inputs and outputs completely drained");
     h.assertTrue(addon==null?port.craftingCpu().tasks().isEmpty():addon.children().stream().noneMatch(ICraftingCPU::isBusy),"CPU releases completed mixed order");
     if(cpuKind.equals("eco"))appeng.me.cluster.MBCalculator.setModificationInProgress(null);
     System.out.println("MIXED CHAIN PASSED CPU="+cpuKind+" planner="+(exact?"time":"eco"));h.succeed();
    });
   });
  });
 }
 @GameTest(template="empty",batch="mixed_menu",timeoutTicks=400)
 public static void ecoPreviewAndTimePlanConfirmation(GameTestHelper h){
  appeng.me.cluster.MBCalculator.setModificationInProgress(null);
  var port=EulerTimeArrayGameTests.build(h);var level=h.getLevel();var origin=port.getBlockPos().east(8);
  level.setBlock(origin,AEBlocks.PATTERN_PROVIDER.block().defaultBlockState(),3);
  level.setBlock(origin.east(),AEBlocks.INTERFACE.block().defaultBlockState(),3);
  String[] ids={"computation_system_l4","computation_threading_core_l4","computation_drive"};
  for(int i=0;i<3;i++)level.setBlock(origin.offset(i,0,-4),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neoecoae:"+ids[i])).defaultBlockState(),3);
  var provider=(appeng.blockentity.crafting.PatternProviderBlockEntity)level.getBlockEntity(origin);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(IRON,1)),List.of(new GenericStack(GOLD,1)));
  provider.getLogic().getPatternInv().setItemDirect(0,encoded);
  boolean[] setup={false};h.runAtTickTime(90,()->{
   if(setup[0])return;setup[0]=true;
   GridHelper.createConnection(port.mainNode().getNode(),provider.getMainNode().getNode());
   var eco=AddonFeedingGameTests.pool(h,"eco",origin,provider);var grid=port.mainNode().getGrid();
   appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)eco.pool());
   var stock=new KeyCounter();stock.set(IRON,10000);
   grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
    public Component getDescription(){return Component.literal("Mixed finite stock");}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){long v=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,v);return v;}
    public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
    public void getAvailableStacks(KeyCounter c){c.addAll(stock);}
   }));provider.getLogic().updatePatterns();
   var player=GameTestPlayers.create(h);player.teleportTo(origin.getX()+1.5,origin.getY(),origin.getZ()+.5);
   var menu=new CraftConfirmMenu(77,player.getInventory(),(appeng.api.storage.ISubMenuHost)level.getBlockEntity(origin.east()));
   menu.setLocator(appeng.menu.locator.MenuLocators.forBlockEntity(level.getBlockEntity(origin.east())));player.containerMenu=menu;
   boolean[] started={false};h.runAfterDelay(10,()->{
    if(started[0])return;started[0]=true;
    h.assertTrue(menu.planJob(GOLD,1000,CalculationStrategy.REPORT_MISSING_ITEMS),"Real menu starts calculation");
    int[] stage={0};h.succeedWhen(()->{
     menu.broadcastChanges();h.assertTrue(menu.getPlan()!=null,"Plan completed");
     if(stage[0]==0){
      System.out.println("MIXED MENU result="+MachineReflection.get(menu,"result").getClass()+" eco="+MachineReflection.call(menu,"neoecoae$isEcoPlannerAvailable"));
      long revision=((Number)MachineReflection.get(menu,"neoecoae$diagnosticsVersion")).longValue();
      h.assertTrue((boolean)MachineReflection.call(menu,"neoecoae$lockDisplayedPlan",revision),"Actual ECO plan preview remains valid at revision "+revision);
      provider.getLogic().getPatternInv().setItemDirect(0,ItemStack.EMPTY);provider.getLogic().updatePatterns();
      h.assertFalse((boolean)MachineReflection.call(menu,"neoecoae$lockDisplayedPlan",revision),"Removing a real pattern still rejects the obsolete ECO preview");
      provider.getLogic().getPatternInv().setItemDirect(0,encoded);provider.getLogic().updatePatterns();
      stage[0]=1;((ExactOrderConfirmation)menu).ae2ts$planExact(GOLD,ExactCount.of(999),"999");
      h.assertTrue(false,"Wait for independent exact plan");
     }
     h.assertTrue(((ExactOrderConfirmation)menu).ae2ts$currentExactPlan()!=null,"Exact plan completed");
     Object before=MachineReflection.get(menu,"result");
     h.assertFalse((boolean)MachineReflection.call(menu,"neoecoae$isEcoPlannerAvailable"),"Exact summary keeps its own screen");
     h.assertTrue((boolean)MachineReflection.call(menu,"neoecoae$lockDisplayedPlan",-1L),"Time/exact screen confirmation accepted without ECO plan_changed");
     h.assertTrue(MachineReflection.get(menu,"result")==before,"Confirming the current time plan cannot restore an earlier ECO plan");
     h.assertTrue(((ICraftingPlan)MachineReflection.get(menu,"result")).finalOutput().amount()==999,"Confirmation result must be the newly displayed order999, not the prior ECO order1000");
     h.assertTrue(stock.get(IRON)==10000,"Preview checks never consume materials");
     MachineReflection.set(menu,"selectedCpu",port.craftingCpu().cluster);menu.startJob();
     h.assertTrue(stock.get(IRON)==9001,"Actual menu submission reserves999 rather than old1000");
     h.assertTrue(!port.craftingCpu().tasks().isEmpty(),"Actual array child allocated through menu");
     for(var task:new ArrayList<>(port.craftingCpu().tasks()))task.cluster.cancelJob();
     h.assertTrue(stock.get(IRON)==10000,"Menu order cancellation returns exactly999 once");
     appeng.me.cluster.MBCalculator.setModificationInProgress(null);player.containerMenu=player.inventoryMenu;level.getServer().getPlayerList().remove(player);h.succeed();
    });
   });
  });
 }
}
