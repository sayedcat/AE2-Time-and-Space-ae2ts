package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MysticalCropGameTests {
 private static final BlockPos POS=new BlockPos(3,2,3);
 private static final String MOD="mysticalagriculture:";
 private static Block block(String name){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(MOD+name));}
 private static AEItemKey key(String name){return AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse(MOD+name)));}
 private static TimeTechInterfaceBlockEntity setup(GameTestHelper h,int tier,boolean itemCell,String name){
  h.getLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_RANDOMTICKING).set(0,h.getLevel().getServer());
  h.setBlock(POS.below(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  h.setBlock(POS,tier==0?TimeTechInterfaceRegistration.TIME_BLOCK.get():tier==1?TimeTechInterfaceRegistration.CATCHUP_BLOCK.get():TimeTechInterfaceRegistration.SURPASS_BLOCK.get());
  h.setBlock(POS.above(),AEBlocks.DRIVE.block());
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.above());
  drive.getInternalInventory().setItemDirect(0,Item.ModItem.TIME_STORAGE_CELL_256K.toStack());
  if(itemCell)drive.getInternalInventory().setItemDirect(1,AEItems.ITEM_CELL_64K.stack());
  h.assertTrue(block(name+"_crop")!=Blocks.AIR,"Real MA crop exists: "+name);
  h.setBlock(POS.east().below(),Blocks.FARMLAND);h.setBlock(POS.east(),block(name+"_crop"));
  return (TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
 }
 private static appeng.api.storage.MEStorage network(TimeTechInterfaceBlockEntity host){return host.timeLogic().grid().getStorageService().getInventory();}
 private static long balance(TimeTechInterfaceBlockEntity host){return network(host).extract(TimeKey.INSTANCE,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source());}
 private static long amount(TimeTechInterfaceBlockEntity host,AEItemKey key){long n=network(host).extract(key,Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source());for(int i=0;i<9;i++)if(key.equals(host.getReturnInventory().getKey(i)))n+=host.getReturnInventory().getAmount(i);return n;}
 private static void cycle(GameTestHelper h,Runnable r){int delay=(int)Math.floorMod(-h.getLevel().getGameTime(),10);h.runAfterDelay(delay==0?10:delay,r);}
 @GameTest(template="empty",batch="ma_enumeration",timeoutTicks=160)
 public static void realSulfurDiamondAndInferiumMatureProducts(GameTestHelper h){
  setup(h,0,false,"sulfur");h.runAtTickTime(80,()->{
   for(var name:java.util.List.of("sulfur","diamond","inferium")){
    var crop=(CropBlock)block(name+"_crop");
    for(int age=0;age<=crop.getMaxAge();age++){
     var state=crop.getStateForAge(age);var products=TimeCropProduction.products(h.getLevel(),h.absolutePos(POS.east()),state);
     h.assertTrue(products.contains(key(name+"_essence"))&&products.contains(key(name+"_seeds")),"Real "+name+" maturity preview includes essence and seeds at age "+age+": "+products);
     h.assertTrue(name.equals("inferium")?!products.contains(key("fertilized_essence")):products.contains(key("fertilized_essence")),"Fertilized rare branch matches MA override: "+name);
    }
   }h.succeed();
  });
 }
 @GameTest(template="empty",batch="ma_time",timeoutTicks=200)
 public static void sulfurEssenceActuallyEntersDrive(GameTestHelper h){paid(h,0,30_000,1000,true);}
 @GameTest(template="empty",batch="ma_catchup",timeoutTicks=200)
 public static void catchupSulfurEssence100k(GameTestHelper h){paid(h,1,300_000,100_000,true);}
 @GameTest(template="empty",batch="ma_surpass",timeoutTicks=200)
 public static void surpassSulfurRetainsAll5M(GameTestHelper h){paid(h,2,1_000_000,5_000_000,true);}
 private static void paid(GameTestHelper h,int tier,long cost,long count,boolean storage){
  var host=setup(h,tier,storage,"sulfur");var pos=h.absolutePos(POS.east());
  h.runAtTickTime(80,()->{network(host).insert(TimeKey.INSTANCE,cost,Actionable.MODULATE,host.timeLogic().source());cycle(h,()->{
   host.returnItemsToNetwork();host.returnItemsToNetwork();
   h.assertTrue(balance(host)==0,"Charge one real time batch, tier="+tier+" balance="+balance(host)+" online="+host.getMainNode().isActive()+" essence="+amount(host,key("sulfur_essence")));
   for(var name:java.util.List.of("sulfur_essence","sulfur_seeds","fertilized_essence"))h.assertTrue(amount(host,key(name))==count,"Every MA product conserved, network plus buffer: "+name+"="+amount(host,key(name)));
   h.assertTrue(network(host).extract(key("sulfur_essence"),Long.MAX_VALUE,Actionable.SIMULATE,host.timeLogic().source())>0,"Sulfur essence really enters item cell");
   h.assertTrue(TimeCropProduction.frozen(h.getLevel(),pos),"Paid MA crop freezes without world harvest");
   var state=h.getLevel().getBlockState(pos);h.getLevel().setBlock(pos,((CropBlock)state.getBlock()).getStateForAge(1),2);
   h.assertTrue(h.getLevel().getBlockState(pos).equals(state),"MA direct growth blocked during paid interval");
   h.runAfterDelay(10,()->{host.returnItemsToNetwork();h.assertTrue(!TimeCropProduction.frozen(h.getLevel(),pos),"No-time next cycle resumes MA growth");h.getLevel().setBlock(pos,((CropBlock)state.getBlock()).getStateForAge(1),2);h.assertTrue(h.getLevel().getBlockState(pos).getValue(CropBlock.AGE)==1,"MA crop age can increase after expiry");h.succeed();});
  });});
 }
 @GameTest(template="empty",batch="ma_capacity",timeoutTicks=200)
 public static void insufficientTimeAndFullBufferDoNotChargeOrFreeze(GameTestHelper h){
  var host=setup(h,0,false,"sulfur");var pos=h.absolutePos(POS.east());
  h.runAtTickTime(80,()->{network(host).insert(TimeKey.INSTANCE,29_999,Actionable.MODULATE,host.timeLogic().source());cycle(h,()->{
   host.returnItemsToNetwork();h.assertTrue(balance(host)==29_999&&host.getReturnInventory().isEmpty()&&!TimeCropProduction.frozen(h.getLevel(),pos),"Not enough time leaves MA untouched");
   network(host).insert(TimeKey.INSTANCE,1,Actionable.MODULATE,host.timeLogic().source());
   for(int i=0;i<8;i++)host.getReturnInventory().setStack(i,new GenericStack(AEItemKey.of(net.minecraft.world.item.Items.IRON_INGOT),Integer.MAX_VALUE));
   h.runAfterDelay(10,()->{host.returnItemsToNetwork();h.assertTrue(balance(host)==30_000&&!TimeCropProduction.frozen(h.getLevel(),pos),"Must reserve all MA product slots before charging");
    host.getReturnInventory().clear();h.runAfterDelay(10,()->{host.returnItemsToNetwork();h.assertTrue(balance(host)==0&&amount(host,key("sulfur_essence"))==1000,"Freeing buffer allows next exact batch");
     var saved=host.saveWithoutMetadata(h.getLevel().registryAccess());host.getReturnInventory().clear();host.loadTag(saved,h.getLevel().registryAccess());h.assertTrue(amount(host,key("sulfur_essence"))==1000,"MA pending essence survives NBT");h.succeed();});
   });
  });});
 }
}
