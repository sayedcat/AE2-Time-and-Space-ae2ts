package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.api.storage.cells.*;
import appeng.core.definitions.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.io.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpacetimeIOFilterGameTests {
 static final AEItemKey D=AEItemKey.of(Items.DIAMOND),G=AEItemKey.of(Items.GOLD_INGOT);
 static final Map<ItemStack,Cell> CELLS=new IdentityHashMap<>();static boolean registered;
 static class Cell implements StorageCell {
  final KeyCounter contents=new KeyCounter();
  public Component getDescription(){return Component.literal("large test cell");}
  public long insert(AEKey k,long n,Actionable m,IActionSource s){if(m==Actionable.MODULATE)contents.add(k,n);return n;}
  public long extract(AEKey k,long n,Actionable m,IActionSource s){long a=Math.min(n,contents.get(k));if(m==Actionable.MODULATE)contents.remove(k,a);return a;}
  public void getAvailableStacks(KeyCounter out){out.addAll(contents);}
  public CellState getStatus(){return contents.isEmpty()?CellState.EMPTY:CellState.NOT_EMPTY;}
  public double getIdleDrain(){return 0;}public void persist(){}
 }
 static void register(){if(registered)return;registered=true;StorageCells.addCellHandler(new ICellHandler(){
  public boolean isCell(ItemStack s){return CELLS.containsKey(s);}public StorageCell getCellInventory(ItemStack s,ISaveProvider host){return CELLS.get(s);}
 });}
 @GameTest(template="empty",batch="ioFilter",timeoutTicks=260)
 public static void ratesFiltersBudgetsAndPersistence(GameTestHelper h){
  register();var l=h.getLevel();var pos=h.absolutePos(new BlockPos(1,3,1));l.setBlock(pos,SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState(),3);
  var be=(SpacetimeIOPortBlockEntity)l.getBlockEntity(pos);l.setBlock(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  var network=new Cell();
  h.runAtTickTime(70,()->{
   var grid=be.getMainNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(network));
   for(int i=0;i<=4;i++){final int cards=i;h.runAfterDelay(i*3+1,()->{
    be.getInternalInventory().clear();be.getUpgrades().clear();for(int c=0;c<cards;c++)be.getUpgrades().addItems(AEItems.SPEED_CARD.stack());
    var stack=new ItemStack(Items.PAPER);var cell=new Cell();cell.contents.add(D,10_000_000_000L);CELLS.put(stack,cell);network.contents.reset();
    be.getInternalInventory().setItemDirect(0,stack);grid.getTickManager().sleepDevice(be.getMainNode().getNode());
    be.tickingRequest(be.getMainNode().getNode(),1);long expected=cards==0?1_000_000L:525_000_000L*cards;
    h.assertTrue(network.contents.get(D)==expected&&cell.contents.get(D)==10_000_000_000L-expected,"Full bulk transfer and conservation for "+cards+" cards");
    be.tickingRequest(be.getMainNode().getNode(),1);h.assertTrue(network.contents.get(D)==expected,"Repeat callback shares same game-tick budget");
    be.getInternalInventory().clear();CELLS.clear();
   });}
   h.runAfterDelay(19,()->{
    be.filters().setItemDirect(0,new ItemStack(Items.DIAMOND));be.setBlacklist(false);
    h.assertTrue(be.allows(D)&&!be.allows(G),"Allowlist admits only marked item");
    var stack=AEItems.ITEM_CELL_64K.stack();var cell=StorageCells.getCellInventory(stack,null);cell.insert(D,100,Actionable.MODULATE,IActionSource.empty());cell.insert(G,100,Actionable.MODULATE,IActionSource.empty());
    be.getInternalInventory().setItemDirect(0,stack);grid.getTickManager().sleepDevice(be.getMainNode().getNode());network.contents.reset();be.tickingRequest(be.getMainNode().getNode(),1);
    h.assertTrue(network.contents.get(D)==100&&network.contents.get(G)==0,"Actual native cell unload applies allowlist");
    var nbt=be.saveWithoutMetadata(l.registryAccess());var restored=new SpacetimeIOPortBlockEntity(pos,be.getBlockState());restored.loadWithComponents(nbt,l.registryAccess());
    h.assertTrue(!restored.blacklist()&&restored.allows(D)&&!restored.allows(G),"Filter mode and ghost markers survive NBT");
    var drops=new ArrayList<ItemStack>();be.addAdditionalDrops(l,pos,drops);h.assertTrue(drops.stream().noneMatch(s->s.is(Items.DIAMOND)),"Ghost markers do not create item drops");
    be.setBlacklist(true);h.assertTrue(!be.allows(D)&&be.allows(G),"Denylist excludes marked item");be.getInternalInventory().clear();
   });
   h.runAfterDelay(23,()->{
    // A real AE partition with an inverter rejects its marked diamond independently of port rules.
    var stack=AEItems.ITEM_CELL_64K.stack();var item=(IBasicCellItem)stack.getItem();item.getConfigInventory(stack).setStack(0,new GenericStack(D,1));item.getUpgrades(stack).addItems(AEItems.INVERTER_CARD.stack());
    be.setBlacklist(false);be.filters().setItemDirect(0,new ItemStack(Items.DIAMOND));be.getConfigManager().putSetting(Settings.OPERATION_MODE,OperationMode.FILL);be.getConfigManager().putSetting(Settings.FULLNESS_MODE,FullnessMode.FULL);
    network.contents.reset();network.contents.add(D,100);network.contents.add(G,100);
    be.getInternalInventory().setItemDirect(0,stack);grid.getTickManager().sleepDevice(be.getMainNode().getNode());be.tickingRequest(be.getMainNode().getNode(),1);
    h.assertTrue(StorageCells.getCellInventory(stack,null).getAvailableStacks().isEmpty()&&network.contents.get(D)==100,"Port allowlist does not bypass cell inverter rejection");
    be.setBlacklist(true);be.tickingRequest(be.getMainNode().getNode(),1);
    h.assertTrue(StorageCells.getCellInventory(stack,null).getAvailableStacks().get(G)==100&&network.contents.get(D)==100,"Both denylist and cell inverter permit only gold");
    be.getInternalInventory().clear();
    be.setBlacklist(false);be.filters().clear();h.assertTrue(!be.allows(D)&&!be.allows(G),"Empty allowlist transfers nothing");
    be.setBlacklist(true);h.assertTrue(be.allows(D)&&be.allows(G),"Empty denylist allows all items");h.succeed();
   });
  });
 }
 @GameTest(template="empty",batch="ioPower",timeoutTicks=180)
 public static void finiteEnergyLimitsTransferAndChargesExactly(GameTestHelper h){
  var l=h.getLevel();var pos=h.absolutePos(new BlockPos(1,3,1));l.setBlock(pos,SpacetimeIOPortRegistration.BLOCK.get().defaultBlockState(),3);
  var be=(SpacetimeIOPortBlockEntity)l.getBlockEntity(pos);l.setBlock(pos.above(),AEBlocks.ENERGY_CELL.block().defaultBlockState(),3);
  h.runAtTickTime(50,()->{
   var grid=be.getMainNode().getGrid();grid.getEnergyService().injectPower(10000,Actionable.MODULATE);
   h.runAfterDelay(45,()->{
    var out=new Cell();grid.getStorageService().addGlobalStorageProvider(m->m.mount(out));
    var stack=AEItems.ITEM_CELL_64K.stack();StorageCells.getCellInventory(stack,null).insert(D,20000,Actionable.MODULATE,IActionSource.empty());
    be.getInternalInventory().setItemDirect(0,stack);grid.getTickManager().sleepDevice(be.getMainNode().getNode());
    double before=grid.getEnergyService().extractAEPower(1_000_000,Actionable.SIMULATE,PowerMultiplier.ONE);
    be.tickingRequest(be.getMainNode().getNode(),1);double after=grid.getEnergyService().extractAEPower(1_000_000,Actionable.SIMULATE,PowerMultiplier.ONE);
    long moved=out.contents.get(D);h.assertTrue(moved>0&&moved<20000&&Math.abs(before-after-moved)<0.01,"Finite real AE energy charges one AE per moved item and limits throughput: moved="+moved+", before="+before+", after="+after+", active="+be.getMainNode().isActive());
    h.assertTrue(StorageCells.getCellInventory(stack,null).getAvailableStacks().get(D)+moved==20000,"Energy shortage preserves material");h.succeed();
   });
  });
 }
}
