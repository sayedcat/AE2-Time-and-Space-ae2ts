package org.ae2ts.ae2ts;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.vector.work.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.ae2ts.ae2ts.substance.TimeKey;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class AddonWorkAuditGameTests {
 static long time(TimeTechInterfaceBlockEntity host){long n=0;for(int i=0;i<9;i++)if(host.getReturnInventory().getKey(i)==TimeKey.INSTANCE)n+=host.getReturnInventory().getAmount(i);return n;}
 static void link(TimeTechInterfaceBlockEntity host,BlockEntity target){while(host.vectorConnections().outputMode()!=org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT)host.vectorConnections().cycleMode(true);for(var face:Direction.values()){int p=host.vectorConnections().reserve(face);if(p!=0){if(!host.vectorConnections().connect(p,target.getBlockPos(),Direction.UP))throw new AssertionError("link");while(!host.vectorConnections().settings(p).inputEnabled()||!host.vectorConnections().settings(p).input().accepts(TimeKey.INSTANCE))host.vectorConnections().cyclePortMode(p,false);WorkTimeCollection.refresh(host);if(WorkTimeCollection.participants(target,false).isEmpty())throw new AssertionError("no active collector: "+host.timeLogic().online()+" "+host.vectorConnections().settings(p));return;}}throw new AssertionError("ports");}
 @GameTest(template="empty",timeoutTicks=180)
 public static void allOptionalMachinesTransformAndExactProgressReports(GameTestHelper h){
  h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
  for(String name:java.util.List.of("brewing.BrewingProcessor","fishing.FishingProcessor","dissolution.DissolutionProcessor","fusion.CoreProcessor","processing.InfusionProcessor","laser.FluidLaserProcessor","latex.LatexProcessor","hammer.HammerWork","sieve.SieveWork","factory.FactoryProcessor","reactor.ReactorProcessor","energizing.EnergizingProcessor","occultism.MysticProcessor")){try{Class.forName("com.appliedmoremachines."+name);}catch(ClassNotFoundException e){throw new RuntimeException(e);}}
  for(String type:java.util.List.of("com.appliedmoremachines.AdaptiveCompactFactoryBlockEntity","com.appliedmoremachines.BeeGeneBankBlockEntity","com.appliedmoremachines.BeeNestBlockEntity","com.appliedmoremachines.brewing.BrewingProcessor","com.appliedmoremachines.dissolution.DissolutionProcessor","com.appliedmoremachines.EmpowererBlockEntity","com.appliedmoremachines.energizing.EnergizingProcessor","com.appliedmoremachines.factory.FactoryProcessor","com.appliedmoremachines.fishing.FishingProcessor","com.appliedmoremachines.fusion.CoreProcessor","com.appliedmoremachines.TimeCrystalGrowerBlockEntity","com.appliedmoremachines.hammer.HammerWork","com.appliedmoremachines.processing.InfusionProcessor","com.appliedmoremachines.laser.FluidLaserProcessor","com.appliedmoremachines.latex.LatexProcessor","com.appliedmoremachines.latex.LatexProcessor","com.appliedmoremachines.occultism.MysticProcessor","com.appliedmoremachines.reactor.ReactorProcessor","com.appliedmoremachines.ReconstructorBlockEntity","com.appliedmoremachines.sieve.SieveWork","com.appliedmoremachines.WorldInteractionBlockEntity")){try{Class.forName(type);}catch(ClassNotFoundException e){throw new RuntimeException(e);}}
  // Load every registered BE type of the seven audited addons: required optional hooks must transform.
  for(var type:BuiltInRegistries.BLOCK_ENTITY_TYPE){var id=BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);if(java.util.Set.of("extendedae","advanced_ae","ae2cs","ae2lt","data_energistics","neoecoae","ae2mm").contains(id.getNamespace()))for(var block:type.getValidBlocks()){type.create(h.absolutePos(new BlockPos(20,1,1)),block.defaultBlockState());break;}}
  String[] ids={"neoecoae:integrated_working_station","advanced_ae:reaction_chamber","ae2lt:lightning_simulation_room","ae2lt:lightning_assembly_chamber","ae2mm:ae_brewing","data_energistics:data_integrated_charger"};
  for(int i=0;i<ids.length;i++){var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(ids[i]));h.assertTrue(block!=net.minecraft.world.level.block.Blocks.AIR,"Registered "+ids[i]);h.setBlock(5,1,1+i*2,block);}
  h.runAtTickTime(80,()->{
   var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));h.assertTrue(host.getMainNode().isActive(),"Real collector powered");
   for(int i=0;i<4;i++){var be=h.getBlockEntity(new BlockPos(5,1,1+i*2));link(host,be);}
   var eco=h.getBlockEntity(new BlockPos(5,1,1));host.getReturnInventory().clear();WorkTimeCollection.progressed(eco,1);h.assertTrue(time(host)==500,"Collector baseline reaches real return inventory");host.getReturnInventory().clear();MachineReflection.set(eco,"processingTime",0);MachineReflection.call(eco,"setProcessingTime",200);
   h.assertTrue(time(host)==50000,"ECO default200 progress: time="+time(host)+" field="+AddonWorkReports.number(eco,"processingTime",-1)+" total="+AddonWorkReports.call(eco,"getMaxProcessingTime",-1)+" class="+eco.getClass().getName());
   long same=time(host);MachineReflection.call(eco,"setProcessingTime",0);h.assertTrue(time(host)==same,"ECO reset never creates time");
   var aae=h.getBlockEntity(new BlockPos(5,1,3));host.getReturnInventory().clear();MachineReflection.set(aae,"processingTime",0);MachineReflection.call(aae,"setProcessingTime",200);h.assertTrue(time(host)==50000,"Existing AAE remains250mB per progress");
   for(int i=2;i<4;i++){var be=h.getBlockEntity(new BlockPos(5,1,1+i*2));host.getReturnInventory().clear();MachineReflection.set(be,"consumedEnergy",0L);
    // Real locked recipe records are instantiated using their actual canonical constructors below.
    var field=be.getClass();Object locked=lockRecipe(be,2000L);MachineReflection.set(be,"lockedRecipe",locked);
    MachineReflection.call(be,"addConsumedEnergy",1000L);h.assertTrue(time(host)==2500,"LT half paid energy gives5 base ticks: "+time(host));MachineReflection.call(be,"addConsumedEnergy",1000L);h.assertTrue(time(host)==5000,"LT total10 base ticks independent of segmentation");
   }
   host.getReturnInventory().clear();var grow=h.getBlockEntity(new BlockPos(5,1,9));link(host,grow);AddonWorkReports.progress(grow,0,4,4,160);h.assertTrue(time(host)==80000,"Full upgraded duration normalized to160 ticks");
   long old=time(host);AddonWorkReports.progress(grow,4,4,4,160);AddonWorkReports.progress(grow,4,0,4,160);h.assertTrue(time(host)==old,"Idle and reset no time");h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=180)
 public static void actualMmBrewingRecipeIncludesFinalTickNoPowerAndBlockedOutput(GameTestHelper h){
  h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,TimeTechInterfaceRegistration.TIME_BLOCK.get());
  var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2mm:ae_brewing"));h.assertTrue(block!=net.minecraft.world.level.block.Blocks.AIR,"Actual brewing block registered");h.setBlock(5,1,1,block);
  h.runAtTickTime(80,()->{
   var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));var be=h.getBlockEntity(new BlockPos(5,1,1));link(host,be);
   var inv=(net.minecraft.world.Container)be;var proc=MachineReflection.get(be,"processing");var energy=MachineReflection.get(be,"energy");
   var water=net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION,net.minecraft.world.item.alchemy.Potions.WATER);
   for(int i=0;i<3;i++)inv.setItem(i,water.copy());inv.setItem(3,new ItemStack(Items.NETHER_WART));
   java.util.function.ToLongBiFunction<ItemStack,appeng.api.config.Actionable> sink=(item,mode)->item.getCount();
   Runnable tick=()->MachineReflection.call(proc,"tick",be,energy,h.getLevel().potionBrewing(),true,40,sink);
   WorkTimeAcceleration.tick(be,tick);h.assertTrue(time(host)==0,"Real valid recipe without energy makes no time");
   MachineReflection.call(energy,"injectAEPower",16000d,appeng.api.config.Actionable.MODULATE);
   for(int i=0;i<39;i++)WorkTimeAcceleration.tick(be,tick);
   h.assertTrue(time(host)==195000,"39/40 upgraded: time="+time(host)+" progress="+AddonWorkReports.number(proc,"ticks",-1)+" duration="+AddonWorkReports.number(proc,"duration",-1));
   WorkTimeAcceleration.tick(be,tick);h.assertTrue(time(host)==200000&&inv.getItem(0).isEmpty()&&inv.getItem(4).is(Items.POTION),"Actual brew completed, final reset counts once,400 base ticks total");
   WorkTimeAcceleration.tick(be,tick);h.assertTrue(time(host)==200000,"Completed idle recipe not recollected");
   for(int i=0;i<3;i++)inv.setItem(i,water.copy());inv.setItem(3,new ItemStack(Items.NETHER_WART));for(int i=4;i<7;i++)inv.setItem(i,new ItemStack(Items.COBBLESTONE,64));
   MachineReflection.call(energy,"injectAEPower",16000d,appeng.api.config.Actionable.MODULATE);WorkTimeAcceleration.tick(be,tick);h.assertTrue(time(host)==200000,"Blocked real output prevents collection");h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=180)
 public static void realCrystalScienceAndDataRecipesCollectFinalResetOnce(GameTestHelper h){
  String[] ids={"ae2cs:quartz_grindstone","data_energistics:data_reassembler"};
  for(int i=0;i<2;i++){h.setBlock(1,1,1+i*4,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1+i*4,TimeTechInterfaceRegistration.TIME_BLOCK.get());var block=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(ids[i]));h.assertTrue(block!=net.minecraft.world.level.block.Blocks.AIR,"Registered "+ids[i]);h.setBlock(5,1,1+i*4,block);}
  h.setBlock(4,1,5,AEBlocks.CREATIVE_ENERGY_CELL.block());
  h.runAtTickTime(80,()->{
   for(int i=0;i<2;i++){
    var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(2,1,1+i*4));var be=h.getBlockEntity(new BlockPos(5,1,1+i*4));link(host,be);
    if(i==0){
     var recipe=h.getLevel().getRecipeManager().getRecipes().stream().filter(r->r.value().getClass().getSimpleName().equals("CrystalPulverizerRecipe")).findFirst().orElseThrow();var rec=recipe.value();var input=(net.neoforged.neoforge.common.crafting.SizedIngredient)MachineReflection.call(rec,"input");var inv=(appeng.api.inventories.InternalInventory)MachineReflection.call(be,"getInputInv");inv.setItemDirect(0,input.getItems()[0].copy());
     long energy=((Number)MachineReflection.call(rec,"energyCost")).longValue();MachineReflection.call(be,"injectAEPower",100000d,appeng.api.config.Actionable.MODULATE);
     for(int j=0;j<1000;j++){MachineReflection.call(be,"serverTick");if(time(host)>=AddonWorkReports.ceil(energy,200)*500)break;}
     h.assertTrue(time(host)==AddonWorkReports.ceil(energy,200)*500,"Real crystal grind full energy normalized incl final reset: "+time(host));
    }else{
     var inv=(appeng.api.inventories.InternalInventory)MachineReflection.call(be,"getInternalInventory");inv.setItemDirect(0,new ItemStack(Items.STICK));
     for(int j=0;j<500;j++)WorkTimeAcceleration.tick(be,()->MachineReflection.call(be,"serverTick"));
     h.assertTrue(time(host)==20000,"Real data processing recipe reports exact40 base ticks: "+time(host));h.assertTrue(inv.getStackInSlot(0).isEmpty()&&java.util.stream.IntStream.range(0,inv.size()).anyMatch(slot->inv.getStackInSlot(slot).is(Items.DIAMOND)),"Data recipe actually consumed stick and produced diamond");
    }
   }h.succeed();
  });
 }
 static Object lockRecipe(Object be,long energy){try{var f=be.getClass().getDeclaredField("lockedRecipe");var c=f.getType().getDeclaredConstructors()[0];c.setAccessible(true);Object[] args=new Object[c.getParameterCount()];Class<?>[] ts=c.getParameterTypes();for(int i=0;i<ts.length;i++){args[i]=ts[i]==long.class?energy:ts[i]==int.class?1:ts[i]==ResourceLocation.class?ResourceLocation.parse("ae2ts:audit"):ts[i]==ItemStack.class?new ItemStack(Items.DIAMOND):ts[i]==int[].class?new int[be.getClass().getSimpleName().contains("Assembly")?9:3]:ts[i].isEnum()?ts[i].getEnumConstants()[0]:java.util.List.class.isAssignableFrom(ts[i])?java.util.List.of():null;}return c.newInstance(args);}catch(Exception e){throw new RuntimeException(e);}}
}

