package org.ae2ts.ae2ts;
import java.util.*;
import java.lang.reflect.Proxy;
import appeng.api.config.*;
import appeng.api.crafting.*;
import appeng.api.networking.*;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.crafting.amount.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class AddonFeedingGameTests {
 record Cpu(Object pool,ICraftingCPU selector,String kind){
  @SuppressWarnings("unchecked") List<ICraftingCPU> children(){return (List<ICraftingCPU>)MachineReflection.call(pool,kind.equals("wheel")?"getActiveCpus":"getActiveCPUs");}
  ICraftingSubmitResult submit(IGrid grid,ICraftingPlan plan){return (ICraftingSubmitResult)MachineReflection.call(pool,"submitJob",grid,plan,IActionSource.empty(),null);}
 }
 static Cpu pool(GameTestHelper h,String kind,BlockPos origin,appeng.blockentity.crafting.PatternProviderBlockEntity target){
  var grid=target.getMainNode().getGrid();Object container;ICraftingCPU selector;boolean wheel=kind.equals("wheel");
  if(kind.equals("quantum")){
   var anchor=h.getLevel().getBlockEntity(origin.offset(0,0,-4));
   GridHelper.createConnection(((appeng.api.networking.security.IActionHost)anchor).getActionableNode(),target.getMainNode().getNode());
   container=MachineReflection.call(anchor,"getCluster");
   if(container==null){
    try{container=Class.forName("net.pedroksl.advanced_ae.common.cluster.AdvCraftingCPUCluster").getConstructor(BlockPos.class,BlockPos.class).newInstance(anchor.getBlockPos(),anchor.getBlockPos());}
    catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    MachineReflection.call(container,"addBlockEntity",anchor);MachineReflection.call(container,"done");MachineReflection.call(anchor,"updateStatus",container);MachineReflection.call(container,"updateStatus",true);
   }
   selector=(ICraftingCPU)MachineReflection.call(container,"getRemainingCapacityCPU");return new Cpu(container,selector,kind);
  }
  if(wheel){
                try{
                    var hostType=Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuPoolHost");
                    Object[] pool={null};
                    var host=Proxy.newProxyInstance(hostType.getClassLoader(),new Class<?>[]{hostType},(proxy,method,args)->switch(method.getName()){
                        case "isCpuActive" -> true;case "getGrid" -> grid;case "getLevel" -> h.getLevel();
                        case "getActionSource" -> IActionSource.empty();case "getDisplayName" -> Component.literal("Exact pool test");
                        case "getTimeWheelCraftingCpuPool","getExtendedCraftingCpuCluster" -> pool[0];
                        case "markCpuDirty" -> null;
                        default -> java.lang.reflect.InvocationHandler.invokeDefault(proxy,method,args);
                    });
                    pool[0]=Class.forName("com.moakiee.ae2lt.crafting.timewheel.TimeWheelCraftingCpuPool")
                            .getConstructors()[0].newInstance(host,4096L,1,16L,false);
                    container=pool[0];selector=(ICraftingCPU)container;
                    var providerType=Class.forName("com.moakiee.thunderbolt.api.crafting.cpu.ExtendedCraftingCpuClusterProvider");
                    var managed=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){public void onSaveChanges(Object owner,IGridNode node){}});
                    managed.addService((Class)providerType,(IGridNodeService)host).setExposedOnSides(EnumSet.noneOf(Direction.class));
                    managed.create(h.getLevel(),origin.above(2));
                    GridHelper.createConnection(managed.getNode(),target.getMainNode().getNode());
                }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            }else{
                try{
                    var clusterType=Class.forName("cn.dancingsnow.neoecoae.multiblock.cluster.NEComputationCluster");
                    container=clusterType.getConstructor(BlockPos.class,BlockPos.class).newInstance(origin.offset(0,0,-4),origin.offset(2,0,-4));
                    for(int i=0;i<3;i++){
                        var be=h.getLevel().getBlockEntity(origin.offset(i,0,-4));
                        MachineReflection.call(container,"addBlockEntity",be);MachineReflection.call(be,"updateCluster",container);
                        var managed=(IManagedGridNode)MachineReflection.call(be,"getMainNode");
                        GridHelper.createConnection(managed.getNode(),target.getMainNode().getNode());
                    }
                    var drive=h.getLevel().getBlockEntity(origin.offset(2,0,-4));
                    MachineReflection.call(drive,"setCellStack",new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("neoecoae:eco_computation_cell_l4"))));
                    MachineReflection.call(container,"updateFormed",true);
                    selector=(ICraftingCPU)MachineReflection.call(container,"getFakeCPU");
                }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
            }
  return new Cpu(container,selector,kind);
 }
 @GameTest(template="hollow_empty",batch="addon_factory",timeoutTicks=250) public static void factory(GameTestHelper h){run(h,false,false);}
 @GameTest(template="hollow_empty",batch="addon_hollow",timeoutTicks=250) public static void hollow(GameTestHelper h){run(h,true,false);}
 @GameTest(template="hollow_empty",batch="addon_factory_exact",timeoutTicks=250) public static void factoryExact(GameTestHelper h){run(h,false,true);}
 @GameTest(template="hollow_empty",batch="addon_hollow_exact",timeoutTicks=250) public static void hollowExact(GameTestHelper h){run(h,true,true);}
 private static void run(GameTestHelper h,boolean large,boolean exact){
  run(h,large,exact,2);
 }
 static void loadMachineChunks(GameTestHelper h,BlockPos origin,boolean large){
  var level=h.getLevel();
  var layout=org.ae2ts.ae2ts.hollow.HollowBlueprint.open();
  level.setChunkForced(origin.getX()>>4,origin.getZ()>>4,true);
  int radius=large?layout.radius():32,front=large?Math.min(-32,layout.minDepth()):-32,back=large?layout.maxDepth():56;
  for(int x=(origin.getX()-radius)>>4;x<=(origin.getX()+radius)>>4;x++)
   for(int z=(origin.getZ()+front)>>4;z<=(origin.getZ()+back)>>4;z++){
    level.setChunkForced(x,z,true);level.getChunk(x,z);
   }
 }
 static void run(GameTestHelper h,boolean large,boolean exact,long copies){
  String kind=System.getProperty("ae2ts.feedingCpu","quantum");var level=h.getLevel();var origin=h.absolutePos(new BlockPos(56,3,56));
  loadMachineChunks(h,origin,large);
  if(large)for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())level.setBlock(c.at(origin,Direction.NORTH),c.block().defaultBlockState(),3);
  else for(var c:org.ae2ts.ae2ts.factory.FactoryStructure.cells())level.setBlock(c.at(origin,Direction.NORTH),c.block().defaultBlockState(),3);
  var host=level.getBlockEntity(origin);var target=large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)host).provider():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)host).provider();
  level.setBlock(target.getBlockPos().north(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  if(kind.equals("quantum"))level.setBlock(origin.offset(0,0,-4),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("advanced_ae:quantum_storage_128")).defaultBlockState(),3);
  if(kind.equals("eco")){String[] ids={"computation_system_l4","computation_threading_core_l4","computation_drive"};for(int i=0;i<3;i++)level.setBlock(origin.offset(i,0,-4),BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neoecoae:"+ids[i])).defaultBlockState(),3);}
  var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);
  var encoded=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,192)),List.of(new GenericStack(gold,12)));
  target.getLogic().getPatternInv().setItemDirect(0,encoded);target.getLogic().updatePatterns();
  var recipes=new ArrayList<RecipeHolder<?>>(level.getRecipeManager().getRecipes());recipes.removeIf(r->r.id().equals(ResourceLocation.parse("addon_feeding:test")));
  // Bulk completion uses an inherited recipe so the test respects real machine
  // batch sizes. Native tier-four processing is covered by the two-copy cases.
  var recipe=copies>2
   ?new org.ae2ts.ae2ts.machine.BatchRecipe("injector",List.of(new org.ae2ts.ae2ts.machine.BatchRecipe.Input(net.minecraft.world.item.crafting.Ingredient.of(Items.IRON_INGOT),64)),new ItemStack(Items.GOLD_INGOT,4),3,0,0)
   :new org.ae2ts.ae2ts.factory.FactoryRecipe(List.of(new GenericStack(iron,64)),List.of(new GenericStack(gold,4)),3,0);
  recipes.add(new RecipeHolder<>(ResourceLocation.parse("addon_feeding:test"),recipe));level.getRecipeManager().replaceRecipes(recipes);
  h.runAtTickTime(70,()->{
   h.assertTrue(level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(origin)),"Machine chunk ticking");
   h.assertTrue(target.getMainNode().getNode()!=null,"Provider grid node ready");
   var fixture=pool(h,kind,origin,target);var grid=target.getMainNode().getGrid();var stock=new KeyCounter();long initial=Math.max(6400,192*copies+6400);stock.add(iron,initial);
   if(copies>2&&kind.equals("wheel"))MachineReflection.call(fixture.pool(),"reconfigure",1_048_576L,65535,Long.MAX_VALUE,true);
   grid.getStorageService().addGlobalStorageProvider(m->m.mount(new MEStorage(){
    public Component getDescription(){return Component.literal("Addon machine stock");}
    public long extract(AEKey k,long n,Actionable a,IActionSource s){long got=Math.min(n,stock.get(k));if(a==Actionable.MODULATE)stock.remove(k,got);return got;}
    public long insert(AEKey k,long n,Actionable a,IActionSource s){if(a==Actionable.MODULATE)stock.add(k,n);return n;}
    public void getAvailableStacks(KeyCounter c){c.addAll(stock);}
   }));target.getLogic().updatePatterns();
   h.runAfterDelay(10,()->{
    boolean eco=kind.equals("eco");if(eco)appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)fixture.pool());
    try{
     h.assertTrue(grid.getCraftingService().getCpus().contains(fixture.selector()),"Real addon selector discoverable "+kind);
     var pattern=PatternDetailsHelper.decodePattern(encoded,level);var used=new KeyCounter();used.add(iron,192*copies);
     if(copies>2){
      Object provider=target.getLogic();
      h.assertTrue(Class.forName("com.moakiee.thunderbolt.api.crafting.batch.IBatchCraftingProvider").isInstance(provider),"Real machine provider exposes Thunderbolt contract");
      h.assertTrue(((Number)MachineReflection.call(provider,"getBatchCapacity",pattern)).longValue()>=copies,"Provider advertises arithmetic capacity");
      var invalid=new KeyCounter();invalid.add(iron,191);var template=new KeyCounter[]{invalid};
      h.assertTrue(((Number)MachineReflection.call(provider,"pushBatch",pattern,template,copies)).longValue()==copies&&invalid.get(iron)==191,"Invalid ratio refuses entire batch without changing template");
      var valid=new KeyCounter();valid.add(iron,192);
      h.assertTrue(((Number)MachineReflection.call(provider,"pushBatch",pattern,new KeyCounter[]{valid},Long.MAX_VALUE)).longValue()==Long.MAX_VALUE&&valid.get(iron)==192,"Overflow refuses entire batch without changing template");
     }
     var plan=new appeng.crafting.CraftingPlan(new GenericStack(gold,12*copies),1024,false,false,used,new KeyCounter(),new KeyCounter(),Map.of(pattern,copies));
     ICraftingSubmitResult result;
     if(exact){var ep=new ExactCraftingPlan(gold,ExactCount.of(12*copies),ExactCount.of(1024),Map.of(iron,ExactCount.of(192*copies)),Map.of(),Map.of(),Map.of(pattern,ExactCount.of(copies)),Map.of(),false);result=ExactCpuJob.submit(fixture.selector(),grid,ep,IActionSource.empty());}
     else result=fixture.submit(grid,plan);
     h.assertTrue(result.successful(),"Addon admits real machine order "+kind+" exact="+exact+" "+result.errorCode());
     var cpu=fixture.children().getFirst();var logic=ExactCpuJob.logic(cpu);
     if(copies>2&&kind.equals("wheel")){
      MachineReflection.call(fixture.pool(),"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
      var views=large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)host).taskViews(0,10):((org.ae2ts.ae2ts.factory.FactoryBlockEntity)host).taskViews(0,10);
      h.assertTrue(views.size()==1&&views.getFirst().remaining()==3*copies,"One CPU update hands off all 4096 copies as one durable task");
     }
     for(int i=0;i<40;i++){
      MachineReflection.call(logic,"tickCraftingLogic",grid.getEnergyService(),grid.getCraftingService());
      if(large)((org.ae2ts.ae2ts.hollow.HollowBlockEntity)host).tick();else ((org.ae2ts.ae2ts.factory.FactoryBlockEntity)host).tick();
     }
     h.runAfterDelay(40,()->{
      h.assertTrue(!cpu.isBusy()&&stock.get(iron)==initial-192*copies&&stock.get(gold)==12*copies,"Addon CPU completes exact batch "+kind+" exact="+exact+" busy="+cpu.isBusy()+" in="+stock.get(iron)+" out="+stock.get(gold));
      h.assertFalse(large?((org.ae2ts.ae2ts.hollow.HollowBlockEntity)host).hasContents():((org.ae2ts.ae2ts.factory.FactoryBlockEntity)host).hasContents(),"Machine idle after addon completion");
      // Cancel a second native allocation before dispatch: only held inputs return.
      var usedCancel=new KeyCounter();usedCancel.add(iron,192);
      var cancelPlan=new appeng.crafting.CraftingPlan(new GenericStack(gold,12),1024,false,false,usedCancel,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
      if(eco)appeng.me.cluster.MBCalculator.setModificationInProgress((appeng.me.cluster.IAECluster)fixture.pool());
      var cancelResult=fixture.submit(grid,cancelPlan);h.assertTrue(cancelResult.successful(),"Follow-up order admits after completion: "+cancelResult.errorCode());
      var canceled=fixture.children().stream().filter(ICraftingCPU::isBusy).findFirst().orElseThrow();
      h.assertTrue(stock.get(iron)==initial-192*copies-192,"Second order reserves exact materials");canceled.cancelJob();
      var cancelLogic=ExactCpuJob.logic(canceled);MachineReflection.call(cancelLogic,"storeItems");
      h.assertTrue(stock.get(iron)==initial-192*copies&&stock.get(gold)==12*copies,"Cancellation before dispatch returns inputs once without extra output");
      if(eco)appeng.me.cluster.MBCalculator.setModificationInProgress(null);
      if(copies>2){
       var scaled=CpuFillGameTests.scaled(pattern,iron,192*7,gold,12*7,h);
       var physical=new KeyCounter();physical.set(iron,192*7-1);
       h.assertTrue(!target.getLogic().pushPattern(scaled,new KeyCounter[]{physical})&&physical.get(iron)==192*7-1,"Reject short physical batch without taking ownership");
       physical.set(iron,192*7);
       h.assertTrue(target.getLogic().pushPattern(scaled,new KeyCounter[]{physical})&&physical.isEmpty(),"Matching scaled order handed to installed pattern");
       h.runAfterDelay(20,()->{
        h.assertTrue(stock.get(gold)==12*(copies+7)&&stock.get(iron)==initial-192*copies,"Scaled pattern applied exactly once");
        h.succeed();
       });return;
      }
      System.out.println("ADDON FEEDING PASSED "+kind+" hollow="+large+" exact="+exact+" copies="+copies);h.succeed();
     });
    }catch(ClassNotFoundException e){throw new IllegalStateException(e);}
   });
  });
 }
}
