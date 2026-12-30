package org.ae2ts.ae2ts;
import appeng.api.config.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.terminal.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class AssociatedStorageGameTests {
 private record Fixture(SpacetimeInventoryTerminalPart terminal,DriveBlockEntity drive,net.minecraft.server.level.ServerPlayer player,SpacetimeInventoryMenu menu,BlockPos barrel){}
 private static Fixture setup(GameTestHelper h,int cells){
  h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());var p=h.absolutePos(new BlockPos(2,1,1));
  PartHelper.setPart(h.getLevel(),p,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  var terminal=PartHelper.setPart(h.getLevel(),p,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
  h.setBlock(3,1,1,AEBlocks.DRIVE.block());var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(3,1,1));
  for(int slot=0;slot<cells;slot++){var cell=AEItems.ITEM_CELL_4K.stack();StorageCells.getCellInventory(cell,null).insert(AEItemKey.of(Items.IRON_INGOT),100+slot,Actionable.MODULATE,IActionSource.empty());drive.getInternalInventory().setItemDirect(slot,cell);}
  h.setBlock(2,1,3,Blocks.BARREL);var barrel=(BarrelBlockEntity)h.getBlockEntity(new BlockPos(2,1,3));barrel.setItem(0,new ItemStack(Items.IRON_INGOT,37));barrel.setItem(1,new ItemStack(Items.GOLD_INGOT,12));
  PartHelper.setPart(h.getLevel(),p.south(),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));PartHelper.setPart(h.getLevel(),p.south(),Direction.SOUTH,null,AEParts.STORAGE_BUS.get());
  terminal.marker().setItemDirect(0,new ItemStack(Items.IRON_INGOT));return new Fixture(terminal,drive,null,null,h.absolutePos(new BlockPos(2,1,3)));
 }
 private static Fixture open(GameTestHelper h,Fixture seed){
  var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.setNoGravity(true);player.setPos(seed.terminal().getBlockEntity().getBlockPos().getCenter());
  seed.terminal().onUseWithoutItem(player,player.position());
  return new Fixture(seed.terminal(),seed.drive(),player,(SpacetimeInventoryMenu)player.containerMenu,seed.barrel());
 }
 private static void done(GameTestHelper h,Fixture f){h.getLevel().getServer().getPlayerList().remove(f.player());h.succeed();}
 private record Subnet(Fixture seed,appeng.parts.storagebus.StorageBusPart bus,DriveBlockEntity drive,BlockPos iface){}
 private static Subnet subnet(GameTestHelper h){
  var seed=setup(h,0);h.getLevel().removeBlock(seed.barrel(),false);
  var p=h.absolutePos(new BlockPos(4,1,3));PartHelper.setPart(h.getLevel(),p,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  var bus=PartHelper.setPart(h.getLevel(),p,Direction.EAST,null,AEParts.STORAGE_BUS.get());
  h.setBlock(5,1,3,AEBlocks.INTERFACE.block());h.setBlock(6,1,3,AEBlocks.DRIVE.block());h.setBlock(6,1,4,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var drive=(DriveBlockEntity)h.getBlockEntity(new BlockPos(6,1,3));var cell=AEItems.ITEM_CELL_4K.stack();
  StorageCells.getCellInventory(cell,null).insert(AEItemKey.of(Items.IRON_INGOT),107,Actionable.MODULATE,IActionSource.empty());drive.getInternalInventory().setItemDirect(0,cell);
  h.runAtTickTime(20,()->appeng.api.networking.GridHelper.createConnection(seed.terminal().getActionableNode(),bus.getGridNode()));
  return new Subnet(seed,bus,drive,h.absolutePos(new BlockPos(5,1,3)));
 }
 @GameTest(template="empty",timeoutTicks=190)
 public static void visibleSubnetTrafficIsCountedExactlyOnce(GameTestHelper h){
  var s=subnet(h);
  h.runAfterDelay(65,()->{
   var f=open(h,s.seed());
   var main=f.terminal().getMainNode().getGrid().getStorageService().getInventory();
   var sub=s.drive().getActionableNode().getGrid().getStorageService().getInventory();
   var iron=AEItemKey.of(Items.IRON_INGOT);
   var from=IActionSource.ofMachine(s.drive());
   var ledger=f.terminal().flows();
   h.assertTrue(main!=sub&&main.getAvailableStacks().get(iron)==107&&ledger.rows.isEmpty(),"Mounted stock is not new production");
   sub.insert(iron,60,Actionable.SIMULATE,from);
   h.assertTrue(ledger.rows.isEmpty(),"No subnet simulation traffic");
   h.assertTrue(sub.insert(iron,19,Actionable.MODULATE,from)==19&&sub.extract(iron,4,Actionable.MODULATE,from)==4,"Child input and output");
   h.assertTrue(ledger.input.total.longValueExact()==19&&ledger.output.total.longValueExact()==4
       &&ledger.rows.values().stream().anyMatch(r->r.source.icon().equals("ae2:drive")),"Child source and simultaneous transfers reach parent");
   h.assertTrue(main.insert(iron,8,Actionable.MODULATE,from)==8&&main.extract(iron,2,Actionable.MODULATE,from)==2,"Parent reaches child");
   h.assertTrue(ledger.input.total.longValueExact()==27&&ledger.output.total.longValueExact()==6,"Parent transfers are not doubled");
   var disk=s.drive().getCellInventory(0);
   disk.insert(iron,3,Actionable.MODULATE,from);
   disk.extract(iron,1,Actionable.MODULATE,from);
   h.assertTrue(ledger.input.total.longValueExact()==30&&ledger.output.total.longValueExact()==7,"Directly operated mounted cell");
   h.runAfterDelay(6,()->{
    f.menu().broadcastChanges();
    var face=f.terminal().faceDisplay();
    h.assertTrue(face.stock().equals("130")&&face.netRate().equals("+23")&&f.menu().inputRate.equals("30")
        &&f.menu().outputRate.equals("7"),"World and menu show real stock and net growth: "+face);
    h.assertTrue(TerminalFlowTracker.recent(f.terminal()).stream().anyMatch(row->row.key.equals(iron)
        &&row.ledger.input.total.longValueExact()==30),"All-items history includes the child once");
    s.bus().getConfig().setStack(0,new appeng.api.stacks.GenericStack(AEItemKey.of(Items.GOLD_INGOT),1));
    h.runAfterDelay(24,()->{
     sub.insert(iron,9,Actionable.MODULATE,from);
     h.assertTrue(main.getAvailableStacks().get(iron)==0&&ledger.input.total.longValueExact()==30
         &&ledger.output.total.longValueExact()==7&&f.terminal().faceDisplay().netRate().equals("0"),"A filter hides transfers and never produces a negative spike");
     s.bus().getConfig().setStack(0,null);
     h.runAfterDelay(12,()->{
      sub.insert(iron,3,Actionable.MODULATE,from);
      h.assertTrue(ledger.input.total.longValueExact()==33,"Removing filter restores tracking without replay");
      h.getLevel().removeBlock(s.iface(),false);
      h.runAfterDelay(12,()->{
       s.drive().getActionableNode().getGrid().getStorageService().getInventory().insert(iron,11,Actionable.MODULATE,from);
       h.assertTrue(ledger.input.total.longValueExact()==33,"Disconnected network is no longer tracked");
       done(h,f);
      });
     });
    });
   });
  });
 }

 @GameTest(template="empty",timeoutTicks=150)
 public static void twoStorageBusesShareOneFlowHistory(GameTestHelper h){
  var s=subnet(h);
  var p=h.absolutePos(new BlockPos(4,2,3));
  PartHelper.setPart(h.getLevel(),p,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  var other=PartHelper.setPart(h.getLevel(),p,Direction.EAST,null,AEParts.STORAGE_BUS.get());
  h.setBlock(5,2,3,AEBlocks.INTERFACE.block());
  PartHelper.setPart(h.getLevel(),h.absolutePos(new BlockPos(6,2,3)),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  h.runAfterDelay(65,()->{
   var t=s.seed().terminal();
   var sub=s.drive().getActionableNode().getGrid().getStorageService().getInventory();
   var main=t.getMainNode().getGrid().getStorageService().getInventory();
   var logs=AEItemKey.of(Items.OAK_LOG);
   var source=IActionSource.ofMachine(s.drive());
   h.assertTrue(main!=sub&&s.bus().getInternalHandler()==sub&&other.getInternalHandler()==sub
       &&other.getGridNode().getGrid()==t.getMainNode().getGrid(),"Both live storage buses expose the same child network");
   t.marker().setItemDirect(0,logs.toStack());
   sub.insert(logs,21,Actionable.MODULATE,source);
   main.insert(logs,9,Actionable.MODULATE,source);
   main.extract(logs,3,Actionable.MODULATE,source);
   h.assertTrue(t.flows().input.total.longValueExact()==30&&t.flows().output.total.longValueExact()==3,
       "Parallel routes neither double-credit nor suppress parent and child oak log transfers");
   h.getLevel().removeBlock(s.iface(),false);
   h.runAfterDelay(16,()->{
    var current=s.drive().getActionableNode().getGrid().getStorageService().getInventory();
    current.insert(logs,4,Actionable.MODULATE,source);
    h.assertTrue(t.flows().input.total.longValueExact()==34,"Remaining bus continues to report oak log input");
    h.succeed();
   });
  });
 }

 @SuppressWarnings("unchecked")
 @GameTest(template="empty",timeoutTicks=170)
 public static void extendedAeVoidCellGeneratesInsideSubnet(GameTestHelper h) throws ReflectiveOperationException {
  if(!net.neoforged.fml.ModList.get().isLoaded("extendedae")){h.succeed();return;}
  var s=subnet(h);
  var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("extendedae:void_cell"));
  var cell=new ItemStack(item);
  var mode=Class.forName("com.glodblock.github.extendedae.api.VoidMode").getField("MATTER_BALLS").get(null);
  var component=Class.forName("com.glodblock.github.extendedae.common.EAESingletons").getField("VOID_MODE").get(null);
  cell.set((net.minecraft.core.component.DataComponentType<Object>)component,mode);
  long cost=(int)mode.getClass().getMethod("getPower").invoke(mode);
  var logs=AEItemKey.of(Items.OAK_LOG);
  var balls=AEItemKey.of(AEItems.MATTER_BALL.asItem());
  ((appeng.api.storage.cells.ICellWorkbenchItem)item).getConfigInventory(cell).setStack(0,new appeng.api.stacks.GenericStack(logs,1));
  s.drive().getInternalInventory().setItemDirect(0,cell);
  var terminal=s.seed().terminal();
  terminal.marker().setItemDirect(0,balls.toStack());
  var position=h.absolutePos(new BlockPos(6,2,3));
  PartHelper.setPart(h.getLevel(),position,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  var local=PartHelper.setPart(h.getLevel(),position,Direction.NORTH,null,SpacetimeInventoryTerminalRegistration.ITEM.get());
  local.marker().setItemDirect(0,balls.toStack());
  h.runAfterDelay(65,()->{
   var net=s.drive().getActionableNode().getGrid().getStorageService().getInventory();
   var main=terminal.getMainNode().getGrid().getStorageService().getInventory();
   var source=IActionSource.ofMachine(s.drive());
   var ledger=terminal.flows();
   h.assertTrue(cost>1&&net.insert(logs,cost,Actionable.SIMULATE,source)==cost&&ledger.rows.isEmpty(),"EAE simulation does not generate");
   net.insert(logs,cost-1,Actionable.MODULATE,source);
   h.assertTrue(ledger.rows.isEmpty(),"Partial void energy is not a product");
   net.insert(logs,2*cost+1,Actionable.MODULATE,source);
   h.assertTrue(ledger.input.total.longValueExact()==3&&ledger.rows.containsKey("extendedae:void_cell"),"Three real EAE matter balls credited at the source");
   main.insert(logs,cost*2,Actionable.MODULATE,source);
   h.assertTrue(main.extract(balls,2,Actionable.MODULATE,source)==2,"Immediate extraction of converted product");
   h.assertTrue(ledger.input.total.longValueExact()==5&&ledger.output.total.longValueExact()==2,"Production and extraction counted separately once");
   h.assertTrue(local.getMainNode().getGrid().getStorageService().getInventory()==net
       &&local.flows().input.total.longValueExact()==5&&local.flows().output.total.longValueExact()==2,
       "Terminal on void cell's own network independently records the same amounts");
   h.assertTrue(TerminalFlowTracker.recent(terminal).stream().anyMatch(r->r.key.equals(logs)&&r.ledger.input.total.longValueExact()==cost*5),
       "Original voided oak logs tracked once, independently of product");
   h.runAfterDelay(6,()->{
    var face=terminal.faceDisplay();
    h.assertTrue(face.stock().equals("3")&&face.netRate().equals("+3"),"Real EAE stock and rate: "+face);
    var removed=s.drive().getCellInventory(0);
    s.drive().getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
    h.runAfterDelay(8,()->{
     removed.insert(logs,cost,Actionable.MODULATE,source);
     h.assertTrue(ledger.input.total.longValueExact()==5,"Removed cell stops reporting immediately");
     h.succeed();
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=160)
 public static void tracesRealDiskThroughInterfaceAndRejectsDisconnectedPath(GameTestHelper h){
  var s=subnet(h);h.runAfterDelay(65,()->{var f=open(h,s.seed());
   h.assertTrue(s.drive().getActionableNode().getGrid()!=f.terminal().getActionableNode().getGrid(),"Separate real subnet");
   f.menu().setStorageView(true);f.menu().broadcastChanges();var rows=f.menu().associatedRows();
   h.assertTrue(rows.size()==1&&rows.getFirst().amount().equals("107")&&rows.getFirst().icon().equals("ae2:drive"),"Subnetwork real disk replaces empty source list: "+rows);
   var token=rows.getFirst().token();h.assertTrue(f.menu().storageLocationRequest(token).pos().equals(s.drive().getBlockPos()),"Locate actual subnet drive");
   h.getLevel().removeBlock(s.iface(),false);h.assertTrue(f.menu().storageLocationRequest(token)==null,"Removed interface invalidates path before refresh");
   h.runAfterDelay(25,()->{f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().isEmpty(),"Disconnected source disappears");done(h,f);});
  });
 }
 @GameTest(template="empty",timeoutTicks=170)
 public static void subnetFilterAndDiskReplacementNeverLeakLocations(GameTestHelper h){
  var s=subnet(h);h.runAfterDelay(65,()->{var f=open(h,s.seed());f.menu().setStorageView(true);f.menu().broadcastChanges();var row=f.menu().associatedRows().getFirst();
   s.bus().getConfig().setStack(0,new appeng.api.stacks.GenericStack(AEItemKey.of(Items.GOLD_INGOT),1));
   h.runAfterDelay(25,()->{f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().isEmpty()&&f.menu().storageLocationRequest(row.token())==null,"Bus extraction filter hides subnet iron");
    s.bus().getConfig().setStack(0,null);
    h.runAfterDelay(25,()->{f.menu().broadcastChanges();var current=f.menu().associatedRows().getFirst();s.drive().getInternalInventory().setItemDirect(0,ItemStack.EMPTY);
     h.assertTrue(f.menu().storageLocationRequest(current.token())==null,"Subnetwork removed disk token rejected");done(h,f);
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=180)
 public static void bigIntegerDiskAssociationUsesRealMountedListing(GameTestHelper h){
  var id=net.minecraft.resources.ResourceLocation.parse("extendedae_plus:infinity_biginteger_cell");
  if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)){h.succeed();return;}
  var seed=setup(h,0);h.getLevel().removeBlock(seed.barrel(),false);
  var key=AEItemKey.of(Items.OAK_PLANKS);var cell=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id));
  seed.drive().getInternalInventory().setItemDirect(0,cell);seed.terminal().marker().setItemDirect(0,new ItemStack(Items.OAK_PLANKS));
  h.runAfterDelay(65,()->{var f=open(h,seed);var grid=f.terminal().getMainNode().getGrid();var net=grid.getStorageService().getInventory();
   for(int i=0;i<600;i++)h.assertTrue(net.insert(key,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty())==Long.MAX_VALUE,"Actual arbitrary precision disk accepts output");
   f.menu().setStorageView(true);f.menu().broadcastChanges();var rows=f.menu().associatedRows();
   h.assertTrue(net.getAvailableStacks().get(key)>0&&rows.size()==1,"Large real disk must remain associated: "+rows+" cell="+f.drive().getCellInventory(0).getAvailableStacks().get(key));
   h.assertTrue(f.menu().storageLocationRequest(rows.getFirst().token())!=null,"Large disk remains locatable");done(h,f);
  });
 }
 @GameTest(template="empty",timeoutTicks=180)
 public static void infiniteCellRemainsAssociatedAfterHugeSpatialReturns(GameTestHelper h){
  var seed=setup(h,0);var key=AEItemKey.of(Items.OAK_PLANKS);
  var cell=org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.get().getDefaultInstance();
  ((org.ae2ts.ae2ts.storage.SpacetimeCellItem)cell.getItem()).getConfigInventory(cell).setStack(0,new appeng.api.stacks.GenericStack(key,1));
  seed.drive().getInternalInventory().setItemDirect(0,cell);seed.terminal().marker().setItemDirect(0,new ItemStack(Items.OAK_PLANKS));
  h.runAfterDelay(65,()->{var f=open(h,seed);var grid=f.terminal().getMainNode().getGrid();
   var net=grid.getStorageService().getInventory();
   h.assertTrue(net.getAvailableStacks().get(key)==Long.MAX_VALUE,"Real drive advertises infinite planks");
   f.menu().setStorageView(true);f.menu().broadcastChanges();
   h.assertTrue(f.menu().associatedRows().size()==1&&f.menu().associatedRows().getFirst().amount().equals(Long.toString(Long.MAX_VALUE)),"Infinite drive must be associated before return, got "+f.menu().associatedRows()+" providers="+((TerminalStorageView)grid.getStorageService()).ae2ts$storageProviders());
   for(int i=0;i<600;i++)h.assertTrue(net.insert(key,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty())==Long.MAX_VALUE,"Huge product return accepted by actual infinite disk");
   h.runAfterDelay(25,()->{f.menu().broadcastChanges();var rows=f.menu().associatedRows();
    h.assertTrue(net.getAvailableStacks().get(key)==Long.MAX_VALUE&&rows.size()==1&&rows.getFirst().amount().equals(Long.toString(Long.MAX_VALUE)),"Huge returned stock retains associated cell: "+rows);
    h.assertTrue(f.menu().storageLocationRequest(rows.getFirst().token())!=null,"Actual infinite disk locatable");done(h,f);
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=150)
 public static void sourceOnlyInfiniteCellCannotAdvertiseOrAcceptUnstoredProducts(GameTestHelper h){
  var seed=setup(h,0);var key=AEItemKey.of(Items.OAK_PLANKS);var log=AEItemKey.of(Items.OAK_LOG);
  h.getLevel().removeBlock(seed.barrel(),false);
  var cell=org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.get().getDefaultInstance();
  org.ae2ts.ae2ts.storage.SpacetimeCellRegistration.ITEM.get().getConfigInventory(cell).setStack(0,new appeng.api.stacks.GenericStack(log,1));
  seed.drive().getInternalInventory().setItemDirect(0,cell);seed.terminal().marker().setItemDirect(0,new ItemStack(Items.OAK_PLANKS));
  h.runAfterDelay(65,()->{var f=open(h,seed);var storage=f.terminal().getMainNode().getGrid().getStorageService();var net=storage.getInventory();
   long accepted=net.insert(key,Long.MAX_VALUE,Actionable.MODULATE,IActionSource.empty());
   h.assertTrue(accepted==0,"Input-only virtual disk refuses unmarked output; accepted="+accepted+" stock="+net.getAvailableStacks()+" providers="+((TerminalStorageView)storage).ae2ts$storageProviders());
   h.assertTrue(net.getAvailableStacks().get(key)==0&&storage.getCachedInventory().get(key)==0,"Refused planks must not appear in actual or cached network");
   f.menu().setStorageView(true);f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().isEmpty(),"No invented storage location");done(h,f);
  });
 }
 @GameTest(template="empty",timeoutTicks=150)
 public static void listsActualCellsAndExternalContainerWithoutChangingAnything(GameTestHelper h){
  var seed=setup(h,2);h.runAfterDelay(65,()->{var f=open(h,seed);
   h.assertTrue(f.terminal().getMainNode().isActive(),"Fixture online");var ledger=f.terminal().flows().input.total;
   h.assertTrue(f.player().containerMenu==f.menu()&&f.menu().stillValid(f.player()),"Menu remains open and player stays nearby");f.menu().setStorageView(true);f.menu().broadcastChanges();var rows=f.menu().associatedRows();
   h.assertTrue(rows.size()==3,"Two real disks and one barrel, got "+rows+" providers="+((TerminalStorageView)f.terminal().getMainNode().getGrid().getStorageService()).ae2ts$storageProviders());
   h.assertTrue(rows.stream().anyMatch(r->r.slot()==0&&r.amount().equals("100")&&r.disk().equals("ae2:item_storage_cell_4k")),"First disk model and exact quantity");
   h.assertTrue(rows.stream().anyMatch(r->r.slot()==1&&r.amount().equals("101")),"Second disk independently located");
   var container=rows.stream().filter(r->r.icon().equals("minecraft:barrel")).findFirst().orElseThrow();
   h.assertTrue(container.amount().equals("37")&&f.menu().storageLocationRequest(container.token()).pos().equals(f.barrel()),"External inventory locates barrel instead of cable/bus");
   h.assertTrue(f.terminal().flows().input.total.equals(ledger)&&f.terminal().flows().output.total.signum()==0,"Lookup never records fake transfers");
   h.assertTrue(((BarrelBlockEntity)h.getLevel().getBlockEntity(f.barrel())).getItem(0).getCount()==37,"Actual container untouched");
   h.assertTrue(f.menu().storageLocationRequest("forged")==null&&f.menu().storageLocationRequest("x".repeat(65))==null,"Reject forged and oversized tokens");done(h,f);
  });
 }
 @GameTest(template="empty",timeoutTicks=160)
 public static void diskRemovalAndContainerReplacementRejectOldTokens(GameTestHelper h){
  var seed=setup(h,2);h.runAfterDelay(65,()->{var f=open(h,seed);
   h.assertTrue(f.player().containerMenu==f.menu()&&f.menu().stillValid(f.player()),"Menu remains open and player stays nearby");f.menu().setStorageView(true);f.menu().broadcastChanges();var rows=f.menu().associatedRows();
   var disk=rows.stream().filter(r->r.slot()==0).findFirst().orElseThrow();var barrel=rows.stream().filter(r->r.icon().equals("minecraft:barrel")).findFirst().orElseThrow();
   f.drive().getInternalInventory().setItemDirect(0,ItemStack.EMPTY);h.getLevel().removeBlock(f.barrel(),false);
   h.assertTrue(f.menu().storageLocationRequest(disk.token())==null&&f.menu().storageLocationRequest(barrel.token())==null,"Removed disk and target rejected even before UI refresh");
   h.getLevel().setBlock(f.barrel(),Blocks.BARREL.defaultBlockState(),3);((BarrelBlockEntity)h.getLevel().getBlockEntity(f.barrel())).setItem(0,new ItemStack(Items.IRON_INGOT,20));
   h.assertTrue(f.menu().storageLocationRequest(barrel.token())==null,"Same block type at same position cannot reuse stale target identity");
   h.runAfterDelay(35,()->{f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().stream().noneMatch(r->r.slot()==0)&&f.menu().associatedRows().stream().anyMatch(r->r.icon().equals("minecraft:barrel")&&r.amount().equals("20")),"Refresh reflects remaining disk and replacement container");done(h,f);});
  });
 }
 @GameTest(template="empty",timeoutTicks=180)
 public static void independentPaginationOnlyAllowsVisibleTargets(GameTestHelper h){
  var seed=setup(h,9);h.runAfterDelay(65,()->{var f=open(h,seed);
   h.assertTrue(f.player().containerMenu==f.menu()&&f.menu().stillValid(f.player()),"Menu remains open and player stays nearby");f.menu().setStorageView(true);f.menu().broadcastChanges();h.assertTrue(f.menu().storagePages==2&&f.menu().associatedRows().size()==6,"Six visible rows and second page");
   var first=f.menu().associatedRows().getFirst();f.menu().storagePage(1);var last=f.menu().associatedRows();
   h.assertTrue(last.size()==4&&last.stream().anyMatch(r->r.slot()==8),"Ninth disk reachable");
   h.assertTrue(f.menu().storageLocationRequest(first.token())==null,"Offscreen token cannot locate");
   var row=last.getLast();h.assertTrue(f.menu().storageLocationRequest(row.token())!=null,"Visible valid disk locatable");
   f.player().closeContainer();h.assertTrue(f.menu().storageLocationRequest(row.token())==null,"Closed menu refuses stale operation");f.menu().setStorageView(false);h.assertTrue(f.menu().storageView,"Closed menu cannot switch page");done(h,f);
  });
 }
 @GameTest(template="empty",timeoutTicks=170)
 public static void markerChangeOfflineAndOtherNetworksDoNotLeakResults(GameTestHelper h){
  var seed=setup(h,1);h.setBlock(7,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(8,1,1,AEBlocks.DRIVE.block());var other=(DriveBlockEntity)h.getBlockEntity(new BlockPos(8,1,1));var cell=AEItems.ITEM_CELL_4K.stack();StorageCells.getCellInventory(cell,null).insert(AEItemKey.of(Items.IRON_INGOT),999,Actionable.MODULATE,IActionSource.empty());other.getInternalInventory().setItemDirect(0,cell);
  h.runAfterDelay(65,()->{var f=open(h,seed);h.assertTrue(f.player().containerMenu==f.menu()&&f.menu().stillValid(f.player()),"Menu remains open and player stays nearby");f.menu().setStorageView(true);f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().size()==2&&f.menu().associatedRows().stream().noneMatch(r->r.amount().equals("999")),"Other network storage absent");
   var token=f.menu().associatedRows().getFirst().token();f.terminal().marker().setItemDirect(0,new ItemStack(Items.GOLD_INGOT));h.assertTrue(f.menu().storageLocationRequest(token)==null,"Changed marker invalidates old location immediately");
   h.runAfterDelay(2,()->{f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().size()==1&&f.menu().associatedRows().getFirst().amount().equals("12"),"New marker lists gold in barrel only");
    f.terminal().marker().setItemDirect(0,ItemStack.EMPTY);h.runAfterDelay(2,()->{f.menu().broadcastChanges();h.assertTrue(f.menu().associatedRows().isEmpty(),"Empty marker clears storage list");done(h,f);});
   });
  });
 }
}

