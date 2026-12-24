package org.ae2ts.ae2ts;

import Item.ModItem;
import java.util.*;
import appeng.api.parts.*;
import appeng.api.networking.*;
import appeng.api.networking.pathing.ChannelMode;
import appeng.api.util.*;
import appeng.core.definitions.*;
import appeng.parts.networking.CablePart;
import appeng.me.service.PathingService;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.fiber.OpticalFiberPart;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class OpticalChannelsGameTests {
 static final BlockPos CABLE=new BlockPos(2,2,2);
 static List<Item> items(){return List.of(ModItem.OPTICAL_FIBER.get(),ModItem.COVERED_OPTICAL_FIBER.get(),ModItem.SMART_OPTICAL_FIBER.get(),ModItem.DENSE_OPTICAL_FIBER.get(),ModItem.DENSE_COVERED_OPTICAL_FIBER.get());}
 static CablePart place(GameTestHelper h,Item item){
  h.setBlock(CABLE.west(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  return (CablePart)PartHelper.setPart(h.getLevel(),h.absolutePos(CABLE),null,null,(IPartItem<?>)item);
 }
 static List<IManagedGridNode> endpoints(GameTestHelper h,IGridNode node,int amount){
  var result=new ArrayList<IManagedGridNode>();
  for(int i=0;i<amount;i++){
   var end=GridHelper.createManagedNode(new Object(),new IGridNodeListener<Object>(){public void onSaveChanges(Object host,IGridNode n){}}).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(0);
   end.create(h.getLevel(),h.absolutePos(CABLE.above(4)));GridHelper.createConnection(node,end.getNode());result.add(end);
  }return result;
 }
 static long active(List<IManagedGridNode> nodes){return nodes.stream().filter(IManagedGridNode::isActive).count();}
 static void mode(IGridNode node,ChannelMode mode){((PathingService)node.getGrid().getPathingService()).setForcedChannelMode(mode);}
 @GameTest(template="empty",timeoutTicks=220,batch="opticalStorage") public static void allFiveActualStorageTransferDisconnectAndReconnect(GameTestHelper h){
  var cables=new ArrayList<CablePart>();var ends=new ArrayList<BlockPos>();int index=0;
  for(var item:items()){
   var p=new BlockPos(2+index++*6,2,2);var chunk=new ChunkPos(h.absolutePos(p));h.getLevel().setChunkForced(chunk.x,chunk.z,true);h.setBlock(p.west(),AEBlocks.CREATIVE_ENERGY_CELL.block());
   var cable=(CablePart)PartHelper.setPart(h.getLevel(),h.absolutePos(p),null,null,(IPartItem<?>)item);cables.add(cable);ends.add(p.east());
   PartHelper.setPart(h.getLevel(),h.absolutePos(p.east()),null,null,(IPartItem<?>)item);h.setBlock(p.east(2),AEBlocks.DRIVE.block());
   ((appeng.blockentity.storage.DriveBlockEntity)h.getBlockEntity(p.east(2))).getInternalInventory().setItemDirect(0,AEItems.ITEM_CELL_1K.stack());
  }
  h.runAfterDelay(65,()->{
   for(var cable:cables){h.assertTrue(cable.getGridNode()!=null,"Fixture optical node initialized "+cable.getBlockEntity().getBlockPos());mode(cable.getGridNode(),ChannelMode.DEFAULT);var inv=cable.getGridNode().getGrid().getStorageService().getInventory();var key=appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND);var source=appeng.api.networking.security.IActionSource.empty();
    h.assertTrue(cable.isPowered()&&inv.insert(key,37,appeng.api.config.Actionable.MODULATE,source)==37,"Real powered optical network inserts into remote disk");
    h.assertTrue(inv.extract(key,11,appeng.api.config.Actionable.MODULATE,source)==11,"Real optical network extracts exact items");
   }
   for(var p:ends)h.setBlock(p,net.minecraft.world.level.block.Blocks.AIR);
   h.runAfterDelay(25,()->{
    for(var cable:cables)h.assertTrue(cable.getGridNode().getGrid().getStorageService().getInventory().extract(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),99,appeng.api.config.Actionable.SIMULATE,appeng.api.networking.security.IActionSource.empty())==0,"Removing optical segment disconnects remote disk");
    for(int i=0;i<cables.size();i++)PartHelper.setPart(h.getLevel(),h.absolutePos(ends.get(i)),null,null,cables.get(i).getPartItem());
    h.runAfterDelay(35,()->{
     for(var cable:cables)h.assertTrue(cable.getGridNode().getGrid().getStorageService().getInventory().extract(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND),99,appeng.api.config.Actionable.MODULATE,appeng.api.networking.security.IActionSource.empty())==26,"Reconnect restores exact remaining disk content without duplication");h.succeed();
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=200,batch="opticalCapacity") public static void fiveItemsPlaceNativeShapesCapacityModesAndNbt(GameTestHelper h){
  var parts=new ArrayList<CablePart>();int i=0;
  for(var item:items()){
   var p=new BlockPos(2+i*3,2,2);var chunk=new ChunkPos(h.absolutePos(p));h.getLevel().setChunkForced(chunk.x,chunk.z,true);var part=(CablePart)PartHelper.setPart(h.getLevel(),h.absolutePos(p),null,null,(IPartItem<?>)item);parts.add(part);i++;
   h.assertTrue(item.getDefaultInstance().getMaxStackSize()==64&&part instanceof OpticalFiberPart,"Existing item id now creates native optical cable");
  }
  h.runAfterDelay(30,()->{
   for(var part:parts){int cap=((OpticalFiberPart)part).channelCapacity();var node=part.getGridNode();
    for(var m:List.of(ChannelMode.DEFAULT,ChannelMode.X2,ChannelMode.X3,ChannelMode.X4)){mode(node,m);h.assertTrue(node.getMaxChannels()==cap,"Optical absolute capacity "+cap+" in "+m);}
    mode(node,ChannelMode.INFINITE);h.assertTrue(node.getMaxChannels()==Integer.MAX_VALUE,"Native globally disabled channels still honored");mode(node,ChannelMode.DEFAULT);
    var nbt=new CompoundTag();part.writeToNBT(nbt,h.getLevel().registryAccess());var restored=(CablePart)((IPartItem<?>)part.getPartItem()).createPart();restored.readFromNBT(nbt,h.getLevel().registryAccess());
    h.assertTrue(restored.getPartItem()==part.getPartItem()&&((OpticalFiberPart)restored).channelCapacity()==cap,"Native cable NBT retains optical identity and capacity");
    var original=part.getPartItem();h.assertTrue(!part.changeColor(AEColor.RED,null)&&part.getPartItem()==original,"Color applicator never replaces fiber with native AE item");
    h.assertTrue(part.supportsBuses()==(cap==4?BusSupport.CABLE:BusSupport.DENSE_CABLE),"Native thin/dense bus mounting rules");
   }
   var nativePos=h.absolutePos(new BlockPos(22,2,2));var nativeChunk=new ChunkPos(nativePos);h.getLevel().setChunkForced(nativeChunk.x,nativeChunk.z,true);var nativePart=(CablePart)PartHelper.setPart(h.getLevel(),nativePos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
   h.runAfterDelay(20,()->{h.assertTrue(nativePart.getGridNode().getMaxChannels()==8,"Original AE glass capacity unchanged");h.succeed();});
  });
 }
 @GameTest(template="empty",timeoutTicks=220,batch="opticalThin") public static void controllerThinFourThenFifthRejectedAndRecovery(GameTestHelper h){controlled(h,ModItem.OPTICAL_FIBER.get(),4);}
 @GameTest(template="empty",timeoutTicks=220,batch="opticalCovered") public static void controllerCoveredFourThenFifthRejectedAndRecovery(GameTestHelper h){controlled(h,ModItem.COVERED_OPTICAL_FIBER.get(),4);}
 @GameTest(template="empty",timeoutTicks=220,batch="opticalSmart") public static void controllerSmartFourThenFifthRejectedAndRecovery(GameTestHelper h){controlled(h,ModItem.SMART_OPTICAL_FIBER.get(),4);}
 @GameTest(template="empty",timeoutTicks=220,batch="opticalDense") public static void controllerDenseEightThenNinthRejectedAndRecovery(GameTestHelper h){controlled(h,ModItem.DENSE_OPTICAL_FIBER.get(),8);}
 @GameTest(template="empty",timeoutTicks=220,batch="opticalDenseCovered") public static void controllerDenseCoveredEightThenNinthRejectedAndRecovery(GameTestHelper h){controlled(h,ModItem.DENSE_COVERED_OPTICAL_FIBER.get(),8);}
 static void controlled(GameTestHelper h,Item item,int cap){
  var part=place(h,item);h.setBlock(CABLE.east(),AEBlocks.CONTROLLER.block());
  h.runAfterDelay(30,()->{mode(part.getGridNode(),ChannelMode.DEFAULT);var ends=endpoints(h,part.getGridNode(),cap);
   h.runAfterDelay(35,()->{h.assertTrue(active(ends)==cap,"Exact capacity devices have real channels "+cap);var extra=endpoints(h,part.getGridNode(),1);ends.addAll(extra);
    h.runAfterDelay(35,()->{h.assertTrue(active(ends)==cap&&part.getGridNode().getUsedChannels()==cap,"One excess device denied without overloading "+cap);extra.getFirst().destroy();ends.removeAll(extra);
     h.runAfterDelay(35,()->{h.assertTrue(active(ends)==cap,"Removing excess restores exact-capacity network");ends.forEach(IManagedGridNode::destroy);h.succeed();});
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=220,batch="opticalAdHoc") public static void noControllerThinCannotBypassFour(GameTestHelper h){
  var part=place(h,ModItem.SMART_OPTICAL_FIBER.get());
  h.runAfterDelay(30,()->{mode(part.getGridNode(),ChannelMode.DEFAULT);var ends=endpoints(h,part.getGridNode(),4);
   h.runAfterDelay(35,()->{h.assertTrue(active(ends)==4,"Controllerless four works");var extra=endpoints(h,part.getGridNode(),1);ends.addAll(extra);
    h.runAfterDelay(35,()->{h.assertTrue(active(ends)==0,"Native ad-hoc overload semantics honor optical four-channel limit");extra.getFirst().destroy();ends.removeAll(extra);
     h.runAfterDelay(35,()->{h.assertTrue(active(ends)==4,"Ad-hoc recovers after fifth removed");ends.forEach(IManagedGridNode::destroy);h.succeed();});
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=180,batch="opticalMixed") public static void nativeConnectionsThinBottleneckAndRealStream(GameTestHelper h){
  var thin=place(h,ModItem.SMART_OPTICAL_FIBER.get());h.setBlock(CABLE.west(2),AEBlocks.CONTROLLER.block());
  h.setBlock(CABLE.west(),net.minecraft.world.level.block.Blocks.AIR);
  var nativeCable=(CablePart)PartHelper.setPart(h.getLevel(),h.absolutePos(CABLE.west()),null,null,AEParts.SMART_DENSE_CABLE.item(AEColor.TRANSPARENT));
  h.setBlock(CABLE.west().below(),AEBlocks.CREATIVE_ENERGY_CELL.block());
  var dense=(CablePart)PartHelper.setPart(h.getLevel(),h.absolutePos(CABLE.east()),null,null,(IPartItem<?>)ModItem.DENSE_OPTICAL_FIBER.get());
  h.runAfterDelay(35,()->{h.assertTrue(thin.getGridNode().getGrid()==dense.getGridNode().getGrid()&&thin.getGridNode().getGrid()==nativeCable.getGridNode().getGrid(),"Native and optical thin/dense auto-connect");mode(thin.getGridNode(),ChannelMode.DEFAULT);var ends=endpoints(h,dense.getGridNode(),8);
   h.runAfterDelay(40,()->{h.assertTrue(active(ends)==4,"Thin upstream bottleneck limits downstream dense to four");
    var bytes=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
    thin.writeToStream(bytes);thin.readFromStream(bytes);bytes.release();
    h.assertTrue(thin.getChannelsOnSide(Direction.EAST)==4,"Smart optical stream reports four actual lit channel indicators");ends.forEach(IManagedGridNode::destroy);h.succeed();
   });
  });
 }
}
