package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class YggdrasilProductionGameTests {
 private static final BlockPos POS=new BlockPos(3,2,3);
 private static final long G=1_000_000_000L;
 private static final List<AEItemKey> PRODUCTS=List.of(Items.IRON_ORE,Items.IRON_INGOT,Items.OAK_LOG,Items.OAK_LEAVES,Items.APPLE,
         Items.REDSTONE,Items.DIAMOND,Items.STICK,Items.FLINT,ModItem.Time_Crystal.get(),ModItem.LUX_CRYSTAL.get(),SpatialCrystalRegistration.CRYSTAL.get(),
         SpatialCrystalRegistration.TIME_DUST.get(),SpatialCrystalRegistration.LUX_DUST.get(),SpatialCrystalRegistration.SPATIAL_DUST.get(),
         Items.COAL,Items.CHARCOAL,Items.COMPASS,Items.GOLD_NUGGET,Items.RED_MUSHROOM,Items.BROWN_MUSHROOM,
         Items.WHEAT,Items.BONE,Items.PRISMARINE_CRYSTALS,appeng.core.definitions.AEItems.SINGULARITY.asItem(),
         appeng.core.definitions.AEItems.COLORED_PAINT_BALL.item(appeng.api.util.AEColor.RED),
         appeng.core.definitions.AEItems.COLORED_LUMEN_PAINT_BALL.item(appeng.api.util.AEColor.RED))
         .stream().map(AEItemKey::of).toList();
 private static YggdrasilHeartcoreBlockEntity setup(GameTestHelper h){
  h.setBlock(POS,YggdrasilRegistration.HEARTCORE.get());h.setBlock(POS.west(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  return (YggdrasilHeartcoreBlockEntity)h.getBlockEntity(POS);
 }
 private static YggdrasilGrowth.Tree formed(GameTestHelper h,YggdrasilHeartcoreBlockEntity heart){
  var data=YggdrasilGrowth.get(h.getLevel());var origin=heart.getBlockPos().offset(2,-32,0);
  data.plant(h.getLevel(),origin);var tree=data.at(origin);tree.stage=YggdrasilGrowth.FORMED;tree.next=Long.MAX_VALUE;
  heart.refreshStatus(tree);return tree;
 }
 private static final class Sink implements MEStorage {
  final KeyCounter counts=new KeyCounter();final Map<AEKey,Long> calls=new HashMap<>(),requests=new HashMap<>();
  final Set<AEKey> acceptedKeys=new HashSet<>(PRODUCTS);
  long perCall=Long.MAX_VALUE;boolean reject;
  public Component getDescription(){return Component.literal("Actual mounted finite production sink");}
  public long insert(AEKey k,long amount,Actionable mode,IActionSource source){
   if(!acceptedKeys.contains(k))return 0;
   if(mode==Actionable.MODULATE){calls.merge(k,1L,Long::sum);requests.put(k,amount);}
   long accepted=reject?0:Math.min(amount,Math.min(perCall,Math.max(0,Long.MAX_VALUE-counts.get(k))));
   if(mode==Actionable.MODULATE)counts.add(k,accepted);return accepted;
  }
  public void getAvailableStacks(KeyCounter out){out.addAll(counts);}
 }
 private static Sink sink(YggdrasilHeartcoreBlockEntity heart){
  var sink=new Sink();heart.getMainNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(sink));return sink;
 }
 @GameTest(template="empty",timeoutTicks=150) public static void oneGEachCadenceAndRealAeScheduler(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   h.assertTrue(heart.networkConnected()&&heart.getMainNode().isActive(),"Actual connected powered grid");
   formed(h,heart);var sink=sink(heart);heart.production().attempt();heart.production().attempt();
   for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==G&&sink.calls.get(key)==1,"Each item receives one billion once: "+key);
   h.runAfterDelay(19,()->{
    heart.production().attempt();for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==G,"Not before 20t");
   });
   h.runAfterDelay(21,()->{
    for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==2*G,"AE scheduler performs next 20t output: "+key);
    h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=150) public static void partialAcceptanceRejectAndNoBacklog(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   formed(h,heart);var sink=sink(heart);sink.perCall=17;heart.production().attempt();
   for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==17&&sink.requests.get(key)==G,"Only actual partial amount exists");
   sink.reject=true;
   h.runAfterDelay(21,()->{
    for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==17,"Rejected output disappears without hidden stock");
    sink.reject=false;sink.perCall=Long.MAX_VALUE;
   });
   h.runAfterDelay(41,()->{
    for(var key:PRODUCTS)h.assertTrue(sink.counts.get(key)==G+17,"Next cycle adds one billion, no backfill");
    var tag=heart.saveWithoutMetadata(h.getLevel().registryAccess());
    h.assertTrue(!tag.contains("Items")&&!tag.contains("Returns"),"No generated output inventory persisted");h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=130) public static void saturatesCountsAndDeduplicatesTaggedItems(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   formed(h,heart);var sink=sink(heart);sink.counts.add(PRODUCTS.get(0),Long.MAX_VALUE-11);
   sink.counts.add(PRODUCTS.get(1),Long.MAX_VALUE);heart.production().attempt();
   h.assertTrue(sink.counts.get(PRODUCTS.get(0))==Long.MAX_VALUE&&sink.requests.get(PRODUCTS.get(0))==11,"Only available long range inserted near cap");
   h.assertTrue(!sink.calls.containsKey(PRODUCTS.get(1)),"Already full item skipped");
   for(var key:PRODUCTS.subList(2,PRODUCTS.size()))h.assertTrue(sink.calls.get(key)==1&&sink.counts.get(key)==G,"Distinct items output once even if several tags match");h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=150) public static void lifecycleAndConnectionStopProduction(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   var sink=sink(heart);heart.production().attempt();h.assertTrue(sink.counts.isEmpty(),"Hand placed unformed core never generates");
   var tree=formed(h,heart);tree.stage=YggdrasilGrowth.GROW;heart.production().attempt();
   h.assertTrue(sink.counts.isEmpty(),"Initial incomplete growth never outputs");
   tree.stage=YggdrasilGrowth.REPAIR;heart.production().attempt();h.assertTrue(sink.counts.isEmpty(),"Repair pauses output");
   tree.stage=YggdrasilGrowth.SCAN;heart.refreshStatus(tree);heart.production().attempt();
   h.assertTrue(sink.counts.get(PRODUCTS.get(0))==G,"Already formed validation scan retains eligibility");
   tree.stage=YggdrasilGrowth.REPAIR;
   h.runAfterDelay(21,()->{
    h.assertTrue(sink.counts.get(PRODUCTS.get(0))==G,"No scheduler production during repair");
    tree.stage=YggdrasilGrowth.FORMED;h.setBlock(POS.west(),Blocks.AIR);
   });
   h.runAfterDelay(42,()->{
    heart.production().attempt();h.assertTrue(!heart.networkConnected()&&sink.counts.get(PRODUCTS.get(0))==G,"Disconnect stops output");h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=120) public static void outputCooldownPersistsAndNoCatchup(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   formed(h,heart);var sink=sink(heart);heart.production().attempt();
   var tag=heart.saveWithoutMetadata(h.getLevel().registryAccess());
   h.assertTrue(tag.getLong("YggdrasilNextOutput")==h.getLevel().getGameTime()+20,"Exact output deadline persisted");
   heart.loadWithComponents(tag,h.getLevel().registryAccess());heart.production().attempt();
   h.assertTrue(sink.counts.get(PRODUCTS.get(0))==G,"Reload same tick does not duplicate batch");
   tag.putLong("YggdrasilNextOutput",h.getLevel().getGameTime()-20000);heart.loadWithComponents(tag,h.getLevel().registryAccess());
   heart.production().attempt();heart.production().attempt();
   h.assertTrue(sink.counts.get(PRODUCTS.get(0))==2*G,"Old overdue clock attempts one batch only");h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=120) public static void catalogIncludesSevenFamiliesAndOnlyItems(GameTestHelper h){
  var catalog=YggdrasilProducts.items();
  for(var key:PRODUCTS)h.assertTrue(catalog.contains(key),"Required category item "+key);
  h.assertTrue(catalog.contains(AEItemKey.of(ModItem.ENTROPY.get())),"Modded item in nested c:ingots tag is included");
  h.assertTrue(catalog.stream().filter(k->k.equals(AEItemKey.of(Items.IRON_INGOT))).count()==1,"Item in foods, ingots, dusts and gems deduplicated");
  h.assertTrue(!catalog.contains(AEItemKey.of(Items.STONE))&&!catalog.contains(AEItemKey.of(Items.AIR)),"Unrelated items excluded");
  h.assertTrue(catalog==YggdrasilProducts.items(),"Catalog list reused across trees and cycles");h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=180) public static void nativeFiniteDriveCapacityAndFullRejection(GameTestHelper h){
  var heart=setup(h);h.setBlock(POS.east(),AEBlocks.DRIVE.block());
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.east());
  var cell=appeng.core.definitions.AEItems.ITEM_CELL_1K.stack();drive.getInternalInventory().setItemDirect(0,cell);
  h.runAtTickTime(80,()->{
   formed(h,heart);heart.production().attempt();
   var inventory=appeng.api.storage.StorageCells.getCellInventory(cell,null);
   var first=inventory.getAvailableStacks();long count=0;
   for(var entry:first)count+=entry.getLongValue();
   long accepted=count;
   h.assertTrue(accepted>0&&accepted<=8192,"Actual native 1k cell respects capacity for billion-size request");
   h.runAfterDelay(21,()->{
    long after=0;for(var entry:inventory.getAvailableStacks())after+=entry.getLongValue();
    h.assertTrue(after==accepted,"Full native cell adds nothing on next cycle");
    h.assertTrue(heart.getMainNode().isActive(),"Full storage never removes actual node");h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=120) public static void connectedUnpoweredDoesNotGenerate(GameTestHelper h){
  h.setBlock(POS,YggdrasilRegistration.HEARTCORE.get());
  appeng.api.parts.PartHelper.setPart(h.getLevel(),h.absolutePos(POS.east()),null,null,
          appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
  var heart=(YggdrasilHeartcoreBlockEntity)h.getBlockEntity(POS);
  h.runAtTickTime(60,()->{
   formed(h,heart);var sink=sink(heart);heart.production().attempt();
   h.assertTrue(heart.networkConnected()&&!heart.getMainNode().isActive()&&sink.counts.isEmpty(),"Rooted Jade state does not bypass native network power");h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=120) public static void fluidCatalogAndOptionalResources(GameTestHelper h){
  var catalog=YggdrasilProducts.resources(h.getLevel().registryAccess());
  h.assertTrue(catalog.containsAll(PRODUCTS)&&catalog.contains(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE),"Items and real time key included");
  h.assertTrue(catalog.contains(AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER))
          &&catalog.contains(AEFluidKey.of(net.minecraft.world.level.material.Fluids.LAVA)),"Untagged vanilla source fluids included");
  h.assertTrue(catalog.stream().filter(AEFluidKey.class::isInstance).count()==net.minecraft.core.registries.BuiltInRegistries.FLUID.stream()
          .filter(f->f!=net.minecraft.world.level.material.Fluids.EMPTY&&f.isSource(f.defaultFluidState())).count(),"Exactly one key per registered source fluid");
  h.assertTrue(catalog.stream().noneMatch(k->k.getId().getPath().startsWith("flowing_")),"No duplicate flowing fluids");
  h.assertTrue(catalog.size()==new HashSet<>(catalog).size()&&catalog==YggdrasilProducts.resources(h.getLevel().registryAccess()),"Shared deduplicated catalog");
  for(var color:appeng.api.util.AEColor.values())if(color!=appeng.api.util.AEColor.TRANSPARENT){
   h.assertTrue(catalog.contains(AEItemKey.of(appeng.core.definitions.AEItems.COLORED_PAINT_BALL.item(color)))
           &&catalog.contains(AEItemKey.of(appeng.core.definitions.AEItems.COLORED_LUMEN_PAINT_BALL.item(color))),"Both paint tags include actual color: "+color);
  }
  YggdrasilProducts.tagsUpdated(null);
  var rebuilt=YggdrasilProducts.resources(h.getLevel().registryAccess());
  h.assertTrue(rebuilt!=catalog&&rebuilt.equals(catalog),"Tag reload invalidates shared item and resource caches");
  boolean lightning=net.neoforged.fml.ModList.get().isLoaded("ae2lt");
  h.assertTrue(catalog.stream().anyMatch(k->k.getId().toString().equals("data_energistics:data_flow"))==Boolean.getBoolean("ae2ts.yggDataFixture"),"Data Flow registered protocol fixture resolved only when present");
  for(String id:List.of("ae2lt:high_voltage_lightning","ae2lt:extreme_high_voltage_lightning"))
   h.assertTrue(catalog.stream().anyMatch(k->k.getId().toString().equals(id))==lightning,"Installed lightning codec resolved only when present: "+id);
  if(net.neoforged.fml.ModList.get().isLoaded("mekanism")){
   for(String id:List.of("mekanism:pellet_polonium","mekanism:pellet_plutonium","mekanism:pellet_antimatter"))
    h.assertTrue(catalog.contains(AEItemKey.of(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)))),"Actual MEK pellet tag: "+id);
  }
  h.assertTrue(!catalog.contains(AEItemKey.of(appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.asItem())),"Only normal singularity, no fabricated quantum pair");
  h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=160) public static void actualCosmicDriveReceivesAllResourceKinds(GameTestHelper h){
  var heart=setup(h);h.setBlock(POS.east(),AEBlocks.DRIVE.block());
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.east());
  var disk=org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.ITEM.toStack();drive.getInternalInventory().setItemDirect(0,disk);
  h.runAtTickTime(80,()->{
   formed(h,heart);heart.production().attempt();
   var cell=(org.ae2ts.ae2ts.storage.cosmic.CosmicCellInventory)appeng.api.storage.StorageCells.getCellInventory(disk,null);
   var catalog=YggdrasilProducts.resources(h.getLevel().registryAccess());
   for(var key:catalog)h.assertTrue(cell.exactAmount(key).equals(java.math.BigInteger.valueOf(G)),"Actual disk receives one batch: "+key);
   var network=heart.getMainNode().getGrid().getStorageService().getInventory();var time=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
   h.assertTrue(network.extract(time,1,Actionable.MODULATE,IActionSource.ofMachine(heart))==0,"Tree cannot withdraw time");
   h.assertTrue(network.insert(time,1,Actionable.MODULATE,IActionSource.empty())==0,"Unrelated source still cannot insert time");
   var saved=(net.minecraft.nbt.CompoundTag)disk.save(h.getLevel().registryAccess());
   var restored=ItemStack.parseOptional(h.getLevel().registryAccess(),saved);
   var reloaded=(org.ae2ts.ae2ts.storage.cosmic.CosmicCellInventory)appeng.api.storage.StorageCells.getCellInventory(restored,null);
   h.assertTrue(reloaded.exactAmount(time).equals(java.math.BigInteger.valueOf(G)),"Generated time survives disk NBT round trip");
   h.runAfterDelay(21,()->{
    for(var key:catalog)h.assertTrue(cell.exactAmount(key).equals(java.math.BigInteger.valueOf(2*G)),"Scheduler repeats each resource exactly: "+key);
    h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=160) public static void finiteTimeCellAndFluidCellRejectExcess(GameTestHelper h){
  var heart=setup(h);h.setBlock(POS.east(),AEBlocks.DRIVE.block());
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(POS.east());
  var timeDisk=ModItem.TIME_STORAGE_CELL_1K.toStack();var fluidDisk=appeng.core.definitions.AEItems.FLUID_CELL_1K.stack();
  drive.getInternalInventory().setItemDirect(0,timeDisk);drive.getInternalInventory().setItemDirect(1,fluidDisk);
  h.runAtTickTime(80,()->{
   formed(h,heart);heart.production().attempt();
   var cell=(org.ae2ts.ae2ts.storage.TimeStorageCellInventory)appeng.api.storage.StorageCells.getCellInventory(timeDisk,null);
   h.assertTrue(cell.amountMilliBuckets().equals(java.math.BigInteger.valueOf(1_024_000)),"Finite time cell fills exact native mB capacity");
   var fluids=appeng.api.storage.StorageCells.getCellInventory(fluidDisk,null);var before=fluids.getAvailableStacks();
   long total=0;for(var entry:before){h.assertTrue(entry.getKey() instanceof AEFluidKey,"Fluid cell never stores items or machine resources");total+=entry.getLongValue();}
   final long accepted=total;h.assertTrue(accepted>0&&accepted<=8_192_000,"Native 1k fluid capacity");
   h.runAfterDelay(21,()->{
    h.assertTrue(cell.amountMilliBuckets().equals(java.math.BigInteger.valueOf(1_024_000)),"Full time disk cannot accumulate excess");
    long after=0;for(var entry:fluids.getAvailableStacks())after+=entry.getLongValue();h.assertTrue(after==accepted,"Full fluid disk rejects next batch");h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=150) public static void fluidAndLightningOverflowPartialAndNoBacklog(GameTestHelper h){
  var heart=setup(h);
  h.runAtTickTime(80,()->{
   formed(h,heart);var sink=sink(heart);
   var keys=YggdrasilProducts.resources(h.getLevel().registryAccess()).stream()
           .filter(k->k instanceof AEFluidKey||k.getType().getId().toString().equals("ae2lt:lightning")
                   ||k.getId().toString().equals("data_energistics:data_flow")).toList();
   sink.acceptedKeys.addAll(keys);sink.perCall=17;
   for(var key:keys)sink.counts.add(key,Long.MAX_VALUE-11);
   heart.production().attempt();
   for(var key:keys)h.assertTrue(sink.counts.get(key)==Long.MAX_VALUE&&sink.requests.get(key)==11&&sink.calls.get(key)==1,"Non-item overflow cap and distinct output: "+key);
   for(var key:keys)sink.counts.set(key,0);
   h.runAfterDelay(21,()->{
    for(var key:keys)h.assertTrue(sink.counts.get(key)==17&&sink.requests.get(key)==G,"Non-item partial capacity: "+key);
    sink.perCall=Long.MAX_VALUE;
   });
   h.runAfterDelay(41,()->{
    for(var key:keys)h.assertTrue(sink.counts.get(key)==G+17,"Rejected non-item amount never accumulates debt: "+key);
    h.succeed();
   });
  });
 }
}
