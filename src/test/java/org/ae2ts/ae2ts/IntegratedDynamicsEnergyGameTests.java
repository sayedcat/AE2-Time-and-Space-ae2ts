package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.ae2ts.ae2ts.dimension.*;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class IntegratedDynamicsEnergyGameTests {
 public static ItemStack battery(){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("integrateddynamics:energy_battery")));}
 private static Class<?> api(String name)throws Exception{return Class.forName("org.cyclops.integrateddynamics.capability.energystorage."+name);}
 private static void setCapacity(Object e,int capacity)throws Exception{api("IEnergyStorageCapacity").getMethod("setCapacity",int.class).invoke(e,capacity);}
 private static void setEnergy(Object e,int amount)throws Exception{api("IEnergyStorageMutable").getMethod("setEnergy",int.class).invoke(e,amount);}
 @GameTest(template="empty") public static void realBatteryPreservesBothExtendedInterfaces(GameTestHelper h)throws Exception{
  var stack=battery();var energy=stack.getCapability(Capabilities.EnergyStorage.ITEM);
  h.assertTrue(energy!=null&&api("IEnergyStorageCapacity").isInstance(energy),"Real queried battery remains castable to capacity interface");
  h.assertTrue(api("IEnergyStorageMutable").isInstance(energy),"Real queried battery preserves mutable sibling interface");
  h.assertTrue(Class.forName("org.cyclops.integrateddynamics.capability.energystorage.EnergyStorageItemBlockEnergyContainer").isInstance(energy),"Concrete battery class remains available to native tooltip");
  setCapacity(energy,16000000);setEnergy(energy,1234567);
  h.assertTrue(energy.getMaxEnergyStored()==16000000&&energy.getEnergyStored()==1234567,"Extended configuration writes original stack data");
  h.assertTrue(energy.receiveEnergy(100,false)==100&&energy.extractEnergy(50,false)==50&&energy.getEnergyStored()==1234617,"Overworld actual FE transfer still works");h.succeed();
 }
 @GameTest(template="empty") public static void originalCreativeBatteryEntriesBuildWithoutCastCrash(GameTestHelper h)throws Exception{
  CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
  var entries=BuiltInRegistries.CREATIVE_MODE_TAB.stream().flatMap(t->t.getDisplayItems().stream()).filter(s->s.is(battery().getItem())).toList();
  h.assertTrue(entries.size()>=4,"Native creative builder makes multiple empty/full capacities");
  var sizes=new HashSet<Integer>();boolean empty=false,full=false;
  for(var stack:entries){var e=stack.getCapability(Capabilities.EnergyStorage.ITEM);sizes.add(e.getMaxEnergyStored());empty|=e.getEnergyStored()==0;full|=e.getEnergyStored()==e.getMaxEnergyStored();}
  h.assertTrue(sizes.size()>=2&&empty&&full,"Native creative variants keep capacities and stored power");h.succeed();
 }
 @GameTest(template="empty") public static void heldCachedBatteryBlocksInRealmAndResumes(GameTestHelper h)throws Exception{
  var stack=battery();var energy=stack.getCapability(Capabilities.EnergyStorage.ITEM);setCapacity(energy,1000000);setEnergy(energy,10000);
  var p=GameTestPlayers.create(h);try{
   CollapseRules.owner(stack,p);p.teleportTo(h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY),0,20,0,0,0);
   h.assertTrue(!energy.canReceive()&&!energy.canExtract()&&energy.receiveEnergy(100,false)==0&&energy.extractEnergy(100,false)==0,"Previously cached real battery blocks transfers after entering realm");
   h.assertTrue(energy.receiveEnergy(100,true)==0&&energy.extractEnergy(100,true)==0&&energy.getEnergyStored()==10000,"Simulation also blocked without erasing stored energy");
   p.teleportTo(h.getLevel(),0,200,0,0,0);
   h.assertTrue(energy.extractEnergy(100,false)==100&&energy.getEnergyStored()==9900,"Same cached capability resumes outside realm");
  }finally{p.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}h.succeed();
 }
 @GameTest(template="empty") public static void scopedBatteryAndBlockEnergyKeepStoredData(GameTestHelper h)throws Exception{
  var realm=h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);var stack=battery();var energy=stack.getCapability(Capabilities.EnergyStorage.ITEM);setEnergy(energy,5000);
  CollapseRules.in(realm,()->{h.assertTrue(energy.receiveEnergy(1,false)==0&&energy.extractEnergy(1,false)==0,"Scoped item energy refuses transfer");});
  h.assertTrue(energy.getEnergyStored()==5000,"Scoped restriction keeps actual battery components");
  var pos=new BlockPos(45,20,45);realm.setBlockAndUpdate(pos,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("integrateddynamics:energy_battery")).defaultBlockState());
  var blockEnergy=realm.getCapability(Capabilities.EnergyStorage.BLOCK,pos,Direction.UP);
  h.assertTrue(blockEnergy!=null&&blockEnergy.receiveEnergy(100,false)==0&&blockEnergy.extractEnergy(100,false)==0,"Real Integrated Dynamics battery block remains power restricted");realm.removeBlock(pos,false);h.succeed();
 }
 public interface ExtraEnergy extends IEnergyStorage {int configuredCapacity();}
 public interface Sibling {String label();}
 public static class Parent implements ExtraEnergy {
  public int configuredCapacity(){return 7654321;}public int getEnergyStored(){return 50;}public int getMaxEnergyStored(){return configuredCapacity();}
  public int receiveEnergy(int n,boolean s){return n;}public int extractEnergy(int n,boolean s){return n;}public boolean canExtract(){return true;}public boolean canReceive(){return true;}
 }
 public static class Child extends Parent implements Sibling {public String label(){return "original";}}
 @GameTest(template="empty") public static void inheritedAndSiblingInterfacesRemainAvailable(GameTestHelper h){
  var cap=ItemCapability.createVoid(ResourceLocation.parse("ae2ts:test_inherited_energy"),IEnergyStorage.class);var blocked=new java.util.concurrent.atomic.AtomicBoolean(false);
  var result=CollapseRules.protect(cap,new Child(),blocked::get);
  h.assertTrue(result instanceof ExtraEnergy&&result instanceof Sibling,"Inherited extension and unrelated public interface survive decoration");
  h.assertTrue(((ExtraEnergy)result).configuredCapacity()==7654321&&((Sibling)result).label().equals("original"),"Extension methods delegate to actual target");
  blocked.set(true);h.assertTrue(((IEnergyStorage)result).extractEnergy(10,false)==0,"Base energy transfer remains blocked on full-interface proxy");h.succeed();
 }
}
