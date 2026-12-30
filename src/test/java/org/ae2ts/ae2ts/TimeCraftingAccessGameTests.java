package org.ae2ts.ae2ts;
import appeng.api.config.*;
import appeng.api.stacks.*;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.storage.*;
import org.ae2ts.ae2ts.substance.TimeKey;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class TimeCraftingAccessGameTests {
 @GameTest(template="empty",timeoutTicks=100)
 public static void cpuReservationRollbackAndScopedAccess(GameTestHelper h){
  h.setBlock(1,1,1,appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(2,1,1,appeng.core.definitions.AEBlocks.DRIVE.block());
  h.setBlock(3,1,1,appeng.core.definitions.AEBlocks.CRAFTING_STORAGE_64K.block());
  var stack=Item.ModItem.TIME_STORAGE_CELL_1K.toStack();var cell=new TimeStorageCellInventory(stack,null);cell.insert(TimeKey.INSTANCE,64000,Actionable.MODULATE,IActionSource.empty());
  var drive=(appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(new BlockPos(2,1,1));drive.getInternalInventory().setItemDirect(0,stack);
  h.runAfterDelay(10,()->{
   var player=GameTestPlayers.create(h);var source=IActionSource.ofPlayer(player);var other=IActionSource.ofPlayer(player);var grid=drive.getActionableNode().getGrid();var network=grid.getStorageService().getInventory();
   h.assertTrue(network.extract(TimeKey.INSTANCE,1,Actionable.SIMULATE,source)==0,"Ordinary player access stays denied");
   TimeCraftingAccess.call(TimeKey.INSTANCE,source,()->{h.assertTrue(TimeNetworkAccess.interfaceSource(source)&&!TimeNetworkAccess.interfaceSource(other),"Only exact source identity authorized");try{TimeCraftingAccess.call(TimeKey.INSTANCE,other,()->{throw new IllegalStateException("probe");});}catch(IllegalStateException expected){}h.assertTrue(TimeNetworkAccess.interfaceSource(source)&&!TimeNetworkAccess.interfaceSource(other),"Nested exception restores source");return 0;});
   h.assertFalse(TimeNetworkAccess.interfaceSource(source),"Scope removed after call");
   var snapshot=org.ae2ts.ae2ts.crafting.amount.ExactCraftingPlanner.snapshot(grid,source,h.getLevel(),TimeKey.INSTANCE);
   while(!snapshot.step()){}
   h.assertTrue(snapshot.available(TimeKey.INSTANCE)==64000&&cell.amountMilliBuckets().longValueExact()==64000,"Exact planner sees TimeKey without consuming it");
   var used=new KeyCounter();used.add(TimeKey.INSTANCE,32000);var plan=new appeng.crafting.CraftingPlan(new GenericStack(AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),1),1,false,false,used,new KeyCounter(),new KeyCounter(),java.util.Map.of());
   var inventory=new appeng.crafting.inv.ListCraftingInventory(key->{});
   h.assertTrue(appeng.crafting.execution.CraftingCpuHelper.tryExtractInitialItems(plan,grid,inventory,source)==null,"Native CPU reservation succeeds");
   h.assertTrue(inventory.list.get(TimeKey.INSTANCE)==32000&&cell.amountMilliBuckets().longValueExact()==32000,"CPU holds real TimeKey and cell charged exactly");
   var tag=inventory.writeToNBT(h.getLevel().registryAccess());inventory.clear();inventory.readFromNBT(tag,h.getLevel().registryAccess());h.assertTrue(inventory.list.get(TimeKey.INSTANCE)==32000,"CPU inventory TimeKey survives NBT");
   used.set(TimeKey.INSTANCE,64000);inventory.clear();h.assertTrue(appeng.crafting.execution.CraftingCpuHelper.tryExtractInitialItems(plan,grid,inventory,source)!=null,"Short extraction rejects order");h.assertTrue(cell.amountMilliBuckets().longValueExact()==32000,"Short extraction refunded in full");
   var cpu=((appeng.blockentity.crafting.CraftingBlockEntity)h.getBlockEntity(new BlockPos(3,1,1))).getCluster();h.assertTrue(cpu!=null,"Real CPU formed");
   cpu.craftingLogic.getInventory().list.add(TimeKey.INSTANCE,32000);cpu.craftingLogic.storeItems();
   h.assertTrue(cpu.craftingLogic.getInventory().list.get(TimeKey.INSTANCE)==0&&cell.amountMilliBuckets().longValueExact()==64000,"Native CPU returns all held TimeKey to time cell");
   h.assertTrue(network.extract(TimeKey.INSTANCE,1,Actionable.SIMULATE,source)==0,"CPU authorization does not leak");h.succeed();
  });
 }
}
