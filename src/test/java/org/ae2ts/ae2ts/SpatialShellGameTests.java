package org.ae2ts.ae2ts;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class SpatialShellGameTests {
 @GameTest(template="empty",timeoutTicks=180,batch="spatialFullShell")
 public static void all3792ShellBlocksDropAndControllerRemains(GameTestHelper h){
  var port=port(h);var l=h.getLevel();var o=port.getBlockPos();
  for(var c:SpatialStructure.cells())l.setBlock(o.offset(c.offset()),c.block().defaultBlockState(),2);
  h.assertTrue(SpatialStructure.shell(l,o),"Complete 3792 block shell built");
  var player=GameTestPlayers.create(h);player.setGameMode(GameType.SURVIVAL);player.setPos(o.getCenter());
  h.assertTrue(SpatialShellDismantle.dismantle(player,port),"Full shell dismantles in survival");
  h.assertTrue(SpatialStructure.cells().stream().allMatch(c->l.isEmptyBlock(o.offset(c.offset()))),"Every fixed shell block removed");
  h.assertTrue(l.getBlockEntity(o)==port&&!port.spatial().formed()&&!port.spatialVisualFormed(),"Controller remains and visual formation stops");
  h.assertTrue(l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(o).inflate(4)).stream().mapToInt(e->e.getItem().getCount()).sum()==3792,"All 3792 materials drop without loss or duplicate");
  l.getServer().getPlayerList().remove(player);h.succeed();
 }
 private static AccessPortBlockEntity port(GameTestHelper h){
  var o=h.absolutePos(new BlockPos(0,80,0));for(int x=(o.getX()+SpatialStructure.MIN_OFFSET)>>4;x<=(o.getX()+SpatialStructure.MAX_OFFSET)>>4;x++)for(int z=(o.getZ()+SpatialStructure.MIN_OFFSET)>>4;z<=(o.getZ()+SpatialStructure.MAX_OFFSET)>>4;z++){h.getLevel().setChunkForced(x,z,true);h.getLevel().getChunk(x,z);}
  h.getLevel().setBlock(o,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);return (AccessPortBlockEntity)h.getLevel().getBlockEntity(o);
 }
 @GameTest(template="empty",timeoutTicks=120,batch="spatialShell")
 public static void rightClickPartialShellDismantlesOnlyBlueprintAndKeepsCenter(GameTestHelper h){
  var port=port(h);var l=h.getLevel();var o=port.getBlockPos();var cells=SpatialStructure.cells();
  var matching=new ArrayList<SpatialStructure.Cell>(cells.subList(0,3));
  matching.add(cells.stream().max(Comparator.comparingInt(c->Math.abs(c.offset().getX())+Math.abs(c.offset().getY())+Math.abs(c.offset().getZ()))).orElseThrow());
  for(var c:matching)l.setBlock(o.offset(c.offset()),c.block().defaultBlockState(),3);
  var replaced=o.offset(cells.get(4).offset());l.setBlock(replaced,Blocks.DIRT.defaultBlockState(),3);
  var middle=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
  for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++){var p=o.offset(x,y,z);if(!p.equals(o))l.setBlock(p,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);middle.put(p,l.getBlockState(p));}
  var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);player.setNoGravity(true);player.setPos(o.getCenter());
  l.getBlockState(o).useWithoutItem(l,player,new BlockHitResult(o.getCenter(),Direction.NORTH,o,false));
  h.assertTrue(player.containerMenu instanceof SpatialPortMenu,"Right click opens unformed/offline port");var menu=(SpatialPortMenu)player.containerMenu;
  h.assertTrue(!menu.clickMenuButton(player,999),"Unknown command refused");
  h.assertTrue(menu.clickMenuButton(player,SpatialPortMenu.DISMANTLE_SHELL),"Actual menu button removes partial shell");
  for(var c:matching)h.assertTrue(l.isEmptyBlock(o.offset(c.offset())),"Matching shell removed");
  for(var e:middle.entrySet())h.assertTrue(l.getBlockState(e.getKey()).equals(e.getValue()),"Every central cell remains");
  h.assertTrue(l.getBlockState(replaced).is(Blocks.DIRT),"Unrelated replacement preserved");
  h.assertTrue(l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(o).inflate(4)).stream().mapToInt(e->e.getItem().getCount()).sum()==4,"Actual four material drops retained");
  h.assertTrue(!menu.clickMenuButton(player,0),"Repeated click cannot duplicate drops");player.closeContainer();h.assertTrue(!menu.clickMenuButton(player,0),"Closed menu refuses stale click");l.getServer().getPlayerList().remove(player);h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=120,batch="spatialProtected")
 public static void protectionDeniesWholeOperationBeforeAnyShellChanges(GameTestHelper h){
  var port=port(h);var l=h.getLevel();var o=port.getBlockPos();var cells=SpatialStructure.cells().subList(0,3);for(var c:cells)l.setBlock(o.offset(c.offset()),c.block().defaultBlockState(),3);
  var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);player.setPos(o.getCenter());
  java.util.function.Consumer<net.neoforged.neoforge.event.level.BlockEvent.BreakEvent> deny=e->{if(e.getPos().equals(o.offset(cells.getLast().offset())))e.setCanceled(true);};
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(deny);
  try{h.assertTrue(!SpatialShellDismantle.dismantle(player,port),"Protection veto refuses dismantle");for(var c:cells)h.assertTrue(l.getBlockState(o.offset(c.offset())).is(c.block()),"No earlier shell cells removed");}finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(deny);}
  player.setPos(o.getCenter().add(20,0,0));h.assertTrue(!SpatialShellDismantle.dismantle(player,port),"Far player refused");l.getServer().getPlayerList().remove(player);h.succeed();
 }
}
