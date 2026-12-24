package org.ae2ts.ae2ts;

import appeng.api.AECapabilities;
import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;

@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class YggdrasilNetworkGameTests {
 private static final BlockPos POS=new BlockPos(3,2,3);
 private static YggdrasilHeartcoreBlockEntity heart(GameTestHelper h){h.setBlock(POS,YggdrasilRegistration.HEARTCORE.get());return (YggdrasilHeartcoreBlockEntity)h.getBlockEntity(POS);}
 private static void cable(GameTestHelper h,Direction side){PartHelper.setPart(h.getLevel(),h.absolutePos(POS.relative(side)),null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));}
 private static void connection(GameTestHelper h,Direction side){
  var heart=heart(h);cable(h,side);
  h.runAtTickTime(30,()->{
   h.assertTrue(heart.getMainNode().isReady(),"First tick creates actual AE node");
   h.assertTrue(heart.networkConnected(),"Real adjacent cable connects from "+side);
   var node=heart.getGridNode(side);
   h.assertTrue(node.getConnectedSides().contains(side),"Actual AE connection side matches");
   var cableHost=h.getLevel().getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST,h.absolutePos(POS.relative(side)));
   h.assertTrue(cableHost.getGridNode(side.getOpposite()).getGrid()==node.getGrid(),"Heart joins native cable grid");
   h.assertTrue(!node.isPowered()&&heart.networkConnected(),"Unpowered physical network still rooted");
   h.assertTrue(!node.hasFlag(appeng.api.networking.GridFlags.REQUIRE_CHANNEL)&&node.getIdlePowerUsage()==0,"Connection adds no channel or idle fee");
   var tag=heart.getUpdateTag(h.getLevel().registryAccess());
   h.assertTrue(tag.getBoolean("NetworkConnected"),"Compact packet includes actual connected state");
   var copy=new YggdrasilHeartcoreBlockEntity(heart.getBlockPos(),heart.getBlockState());
   copy.handleUpdateTag(tag,h.getLevel().registryAccess());
   h.assertTrue(copy.networkConnected(),"Client packet branch receives rooted state");
   h.setBlock(POS.relative(side),Blocks.AIR);
   h.runAfterDelay(4,()->{
    h.assertTrue(!heart.networkConnected()&&!heart.getUpdateTag(h.getLevel().registryAccess()).getBoolean("NetworkConnected"),"Removing cable immediately disconnects");
    copy.handleUpdateTag(heart.getUpdateTag(h.getLevel().registryAccess()),h.getLevel().registryAccess());
    h.assertTrue(!copy.networkConnected(),"Disconnected packet clears old state");h.succeed();
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=110) public static void northCable(GameTestHelper h){connection(h,Direction.NORTH);}
 @GameTest(template="empty",timeoutTicks=110) public static void southCable(GameTestHelper h){connection(h,Direction.SOUTH);}
 @GameTest(template="empty",timeoutTicks=110) public static void eastCable(GameTestHelper h){connection(h,Direction.EAST);}
 @GameTest(template="empty",timeoutTicks=110) public static void westCable(GameTestHelper h){connection(h,Direction.WEST);}
 @GameTest(template="empty",timeoutTicks=110) public static void upCable(GameTestHelper h){connection(h,Direction.UP);}
 @GameTest(template="empty",timeoutTicks=110) public static void downCable(GameTestHelper h){connection(h,Direction.DOWN);}
 @GameTest(template="empty",timeoutTicks=150) public static void saveReloadAndChunkLifecycle(GameTestHelper h){
  var heart=heart(h);cable(h,Direction.EAST);
  h.runAtTickTime(30,()->{
   h.assertTrue(heart.networkConnected(),"Initial cable attached");
   for(var side:Direction.values())h.assertTrue(h.getLevel().getCapability(AECapabilities.IN_WORLD_GRID_NODE_HOST,heart.getBlockPos())==heart&&heart.getGridNode(side)!=null,"Capability exposes six sides");
   var oldNode=heart.getGridNode(Direction.EAST);
   var saved=heart.saveWithFullMetadata(h.getLevel().registryAccess());
   h.assertTrue(!saved.contains("NetworkConnected"),"Network connectivity not persisted as stale truth");
   h.getLevel().removeBlockEntity(heart.getBlockPos());
   h.assertTrue(!heart.networkConnected()&&!heart.getMainNode().isReady(),"Removal destroys native node");
   var restored=(YggdrasilHeartcoreBlockEntity)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(heart.getBlockPos(),heart.getBlockState(),saved,h.getLevel().registryAccess());
   h.getLevel().setBlockEntity(restored);restored.onLoad();
   h.runAfterDelay(8,()->{
    h.assertTrue(restored.networkConnected()&&restored.getGridNode(Direction.EAST)!=oldNode,"Saved native node data reattaches on load");
    restored.onChunkUnloaded();
    h.assertTrue(!restored.networkConnected()&&!restored.getMainNode().isReady(),"Chunk unload detaches node");
    restored.clearRemoved();restored.onLoad();
    h.runAfterDelay(8,()->{
     h.assertTrue(restored.networkConnected(),"Same instance recovers after clearRemoved/onLoad");
     h.setBlock(POS,Blocks.AIR);
     h.assertTrue(!restored.networkConnected(),"Destroyed heart leaves no connected status");h.succeed();
    });
   });
  });
 }
 @GameTest(template="empty",timeoutTicks=100) public static void isolatedHeartAndOldStatusPacket(GameTestHelper h){
  var heart=heart(h);
  h.runAtTickTime(30,()->{
   h.assertTrue(heart.getMainNode().isReady()&&!heart.networkConnected(),"An isolated native grid is not a rooted tree");
   var tag=new net.minecraft.nbt.CompoundTag();tag.putBoolean("Growing",true);tag.putBoolean("Formed",false);
   var copy=new YggdrasilHeartcoreBlockEntity(heart.getBlockPos(),heart.getBlockState());copy.handleUpdateTag(tag,h.getLevel().registryAccess());
   h.assertTrue(copy.growing()&&!copy.formed()&&!copy.networkConnected(),"Legacy lifecycle packet defaults disconnected");
   h.assertTrue(heart.getBlockState().getLightEmission()==13,"Original brightness preserved");h.succeed();
  });
 }
}
