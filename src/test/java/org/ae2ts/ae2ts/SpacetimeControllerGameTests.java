package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import net.minecraft.core.*;
import appeng.core.definitions.*;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.api.networking.pathing.ControllerState;
import org.ae2ts.ae2ts.block.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public class SpacetimeControllerGameTests {
 @GameTest(template="empty",timeoutTicks=180)
 public static void energyAndFallback(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(2,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  var e=a.getEnergyStorage(Direction.UP);
  h.assertTrue(e.receiveEnergy(20_000_000,true)==16_000_000&&e.getEnergyStored()==0,"FE simulation cap");
  h.assertTrue(e.receiveEnergy(20_000_000,false)==16_000_000,"FE real cap");
  h.assertTrue(a.getAEMaxPower()==32_000_000,"AE cap");
  h.runAtTickTime(45,()->{
   h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE&&!a.fallback(),"Single controller online");
   h.assertTrue(e.getEnergyStored()<16_000_000&&a.getAECurrentPower()>0,"FE converted to AE");
   h.setBlock(1,1,2,Ae2ts.SPACETIME_CONTROLLER.get());
   h.runAfterDelay(25,()->{
    h.assertTrue(!a.fallback(),"Adjacent legal controllers remain controllers");
    var identities=org.ae2ts.ae2ts.controller.DeviceStructureGroups.identities(a.getMainNode().getGrid().getNodes());
    var adjacent=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,2));
    h.assertTrue(identities.get(a.getGridNode())==identities.get(adjacent.getGridNode()),"Connected controllers form one displayed device");

    PartHelper.setPart(h.getLevel(),h.absolutePos(new BlockPos(1,1,3)),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
    h.setBlock(1,1,4,Ae2ts.SPACETIME_CONTROLLER.get());
    h.runAfterDelay(30,()->{
     h.assertTrue(a.fallback(),"Separated controller structures downgrade");
     h.assertTrue(a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.NO_CONTROLLER,"Downgrade removes controller conflict");
     h.assertTrue(a.getMainNode().getNode().getMaxChannels()==32,"Fallback carries dense channels");
     h.assertTrue(e.receiveEnergy(1,false)==0,"Fallback refuses FE");
     h.getLevel().removeBlock(h.absolutePos(new BlockPos(1,1,4)),false);
     h.runAfterDelay(30,()->{h.assertTrue(!a.fallback()&&a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE,"Removing conflict restores controller");h.succeed();});
    });
   });
  });
 }

 @GameTest(template="empty",timeoutTicks=180)
 public static void mixedControllerDenseTransit(GameTestHelper h){
  h.setBlock(1,1,1,AEBlocks.CONTROLLER.block());h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  h.setBlock(3,1,1,Ae2ts.SPACETIME_CONTROLLER.get());
  var loads=new java.util.ArrayList<appeng.api.networking.IManagedGridNode>();
  h.runAtTickTime(30,()->{
   var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(3,1,1));
   var vanilla=(appeng.blockentity.networking.ControllerBlockEntity)h.getBlockEntity(new BlockPos(1,1,1));
   var bridge=appeng.api.networking.GridHelper.createManagedNode(new Object(),new appeng.api.networking.IGridNodeListener<Object>(){public void onSaveChanges(Object o,appeng.api.networking.IGridNode n){}}).setFlags(appeng.api.networking.GridFlags.DENSE_CAPACITY);
   bridge.create(h.getLevel(),null);loads.add(bridge);
   appeng.api.networking.GridHelper.createConnection(vanilla.getGridNode(),bridge.getNode());appeng.api.networking.GridHelper.createConnection(bridge.getNode(),a.getGridNode());
   for(int k=0;k<33;k++){
    var n=appeng.api.networking.GridHelper.createManagedNode(new Object(),new appeng.api.networking.IGridNodeListener<Object>(){public void onSaveChanges(Object o,appeng.api.networking.IGridNode n){}}).setFlags(appeng.api.networking.GridFlags.REQUIRE_CHANNEL);
    n.create(h.getLevel(),null);appeng.api.networking.GridHelper.createConnection(a.getGridNode(),n.getNode());loads.add(n);
   }
   h.runAfterDelay(40,()->{
    h.assertTrue(a.fallback()&&a.getMainNode().getGrid().getPathingService().getControllerState()==ControllerState.CONTROLLER_ONLINE,"Vanilla remains controller while spacetime downgrades");
    h.assertTrue(loads.stream().skip(1).filter(n->n.getNode().isActive()).count()==32,"Dense fallback transmits exactly 32 actual channels");
    loads.forEach(appeng.api.networking.IManagedGridNode::destroy);h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=30)
 public static void energyConservationAndSave(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  double per=appeng.api.config.PowerUnit.FE.convertTo(appeng.api.config.PowerUnit.AE,1);
  a.setInternalCurrentPower(32_000_000);var e=a.getEnergyStorage(Direction.DOWN);e.receiveEnergy(16_000_000,false);a.tick();
  h.assertTrue(e.getEnergyStored()==16_000_000&&a.getAECurrentPower()==32_000_000,"Full AE retains all FE");
  a.setInternalCurrentPower(32_000_000-per*100);a.tick();h.assertTrue(e.getEnergyStored()==15_999_900&&a.getAECurrentPower()==32_000_000,"Exact conversion into available AE room");
  var tag=new net.minecraft.nbt.CompoundTag();a.saveAdditional(tag,h.getLevel().registryAccess());var b=new SpacetimeControllerEntity(a.getBlockPos(),a.getBlockState());b.loadTag(tag,h.getLevel().registryAccess());
  h.assertTrue(b.getEnergyStorage(null).getEnergyStored()==15_999_900&&b.getAECurrentPower()==32_000_000,"Both buffers persist");h.succeed();
 }

 @GameTest(template="empty",timeoutTicks=140)
 public static void nativeSizeAndCrossRules(GameTestHelper h){
  for(int x=1;x<=8;x++)h.setBlock(x,1,1,Ae2ts.SPACETIME_CONTROLLER.get());
  h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var a=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
  h.runAtTickTime(35,()->{
   h.assertTrue(a.fallback(),"Eight-wide structure violates native seven-block bound");h.getLevel().removeBlock(h.absolutePos(new BlockPos(8,1,1)),false);
   h.runAfterDelay(25,()->{
    h.assertTrue(!a.fallback(),"Seven-wide controller remains valid");
    h.setBlock(4,1,0,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(4,1,2,Ae2ts.SPACETIME_CONTROLLER.get());
    h.runAfterDelay(25,()->{h.assertTrue(a.fallback(),"Two-axis cross violates native controller shape");h.succeed();});
   });
  });
 }

 @GameTest(template="empty",timeoutTicks=110)
 public static void deviceMenuIncludesCableCentreAndAttachedParts(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var pos=h.absolutePos(new BlockPos(2,1,1));
  PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,AEParts.TERMINAL.get());
  h.setBlock(3,1,1,AEBlocks.DRIVE.block());
  h.runAtTickTime(50,()->{
   var player=GameTestPlayers.create(h);player.setPos(h.absolutePos(new BlockPos(1,1,1)).getCenter());
   var be=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
   var menu=new org.ae2ts.ae2ts.controller.ControllerDevicesMenu(1,player.getInventory(),be);player.containerMenu=menu;menu.broadcastChanges();
   menu.sample();h.assertTrue(menu.sampleSeconds==30,"Manual sample starts a 600 tick session");
   h.assertTrue(org.ae2ts.ae2ts.controller.DeviceTickSamples.remaining(be.getMainNode().getGrid(),h.getLevel().getGameTime()+600)==0,"Manual sampling expires after 600 ticks");
   var rows=menu.entries();h.assertTrue(rows.size()>=5&&rows.stream().noneMatch(r->r.header()),"Singleton device types are shown directly");
   var cable=rows.stream().filter(r->r.group().equals("ae2ts:all_cables")).findFirst().orElseThrow();
   h.assertTrue(!cable.child()&&cable.side()==-1,"Singleton cable is a direct locatable row");
   h.assertTrue(new org.ae2ts.ae2ts.terminal.TerminalFlowLocation(h.getLevel().dimension().location(),pos,null).matches(h.getLevel(),cable.icon()),"Direct cable locator validates real part item");
   player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
  });
 }
}
