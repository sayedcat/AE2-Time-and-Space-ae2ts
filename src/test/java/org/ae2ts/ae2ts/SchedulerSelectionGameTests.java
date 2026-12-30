package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import Item.ModItem;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class SchedulerSelectionGameTests {
 @GameTest(template="empty",timeoutTicks=180)
 public static void inventoryBeforeNetworkAndRefund(GameTestHelper h){
  var energy=appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block();var wireless=appeng.core.definitions.AEBlocks.WIRELESS_ACCESS_POINT.block();h.setBlock(1,2,1,energy);h.setBlock(2,2,1,wireless);
  h.runAtTickTime(5,()->{var a=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));var e=(appeng.blockentity.networking.CreativeEnergyCellBlockEntity)h.getBlockEntity(new BlockPos(1,2,1));if(a.getGrid()!=e.getActionableNode().getGrid())appeng.api.networking.GridHelper.createConnection(a.getActionableNode(),e.getActionableNode());});
  h.runAtTickTime(80,()->{var ap=(appeng.blockentity.networking.WirelessAccessPointBlockEntity)h.getBlockEntity(new BlockPos(2,2,1));h.assertTrue(ap.isActive(),"Wireless anchor online");var stored=new appeng.api.stacks.KeyCounter();var key=appeng.api.stacks.AEItemKey.of(Items.STONE);stored.add(key,20);ap.getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
   @Override public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Scheduler test storage");}
   @Override public long insert(appeng.api.stacks.AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
   @Override public long extract(appeng.api.stacks.AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long got=Math.min(n,stored.get(k));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(k,got);return got;}
   @Override public void getAvailableStacks(appeng.api.stacks.KeyCounter out){out.addAll(stored);}
  }));var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.getInventory().clearContent();var tool=new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,tool);new StructureSchedulerItem.LinkHandler().link(tool,GlobalPos.of(h.getLevel().dimension(),ap.getBlockPos()));p.getInventory().add(new ItemStack(Items.STONE,3));
  try(var m=SchedulerMaterials.reserve(p,java.util.Map.of(Items.STONE,5),false)){h.assertTrue(m!=null,"Mixed reservation");h.assertTrue(stored.get(key)==18&&p.getInventory().countItem(Items.STONE)==0,"Inventory three then network two");m.placed(Items.STONE);m.placed(Items.STONE);}
  h.assertTrue(stored.get(key)==20&&p.getInventory().countItem(Items.STONE)==1,"Refund each source, consume inventory first");
  h.getLevel().removeBlock(ap.getBlockPos(),false);try(var m=SchedulerMaterials.reserve(p,java.util.Map.of(Items.STONE,1),false)){h.assertTrue(m!=null,"Offline network allows sufficient backpack");m.placed(Items.STONE);}h.assertTrue(p.getInventory().countItem(Items.STONE)==0,"Backpack used offline");h.succeed();});
 }
 @GameTest(template="empty",timeoutTicks=100)
 public static void selectionBoundsMaterialsAndBuild(GameTestHelper h){
  var entries=SchedulerCatalog.entries();h.assertTrue(entries.size()==12+LaserProcessingCenterStructure.MAX_LENGTH-LaserProcessingCenterStructure.MIN_LENGTH+1&&entries.get(18).name().equals("波函数发生中心")&&entries.stream().noneMatch(e->e.name().endsWith("核心组件")),"All structure entries including the wave center and laser lengths, no core component entries");
  for(var e:entries){var unique=new java.util.HashSet<BlockPos>();var b=e.bounds();for(var c:e.cells()){h.assertTrue(unique.add(c.pos()),"No duplicate material accounting");h.assertTrue(b.contains(c.pos().getCenter()),"Bounds contain every cell");}for(var f:Direction.values()){var points=new java.util.HashSet<BlockPos>();for(var c:e.cells())h.assertTrue(points.add(SchedulerCatalog.orient(c.pos(),f)),"Six transforms preserve cells");}}
  var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.getInventory().clearContent();
  var stack=new ItemStack(ModItem.STRUCTURE_SCHEDULER.get());player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
  SchedulerSelection.save(stack,10,Direction.DOWN);var copied=stack.copy();h.assertTrue(SchedulerSelection.entry(copied)==10&&SchedulerSelection.facing(copied)==Direction.DOWN,"Selection persists on item copy");
  player.getInventory().add(new ItemStack(Items.STONE,7));
  try(var m=SchedulerMaterials.reserve(player,java.util.Map.of(Items.STONE,5),false)){h.assertTrue(m!=null&&m.available(Items.STONE)==5,"Reserve inventory");m.placed(Items.STONE);m.placed(Items.STONE);}
  h.assertTrue(player.getInventory().countItem(Items.STONE)==5,"Unused inventory refunded, exactly two consumed");
  var origin=h.absolutePos(new BlockPos(2,4,2));player.setPos(origin.getX(),origin.getY(),origin.getZ());
  int index=-1;for(int i=0;i<entries.size();i++)if(entries.get(i).name().equals("光刻机"))index=i;
  h.assertTrue(index>=0,"Lithography exists");var entry=entries.get(index);
  player.getInventory().clearContent();player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
  var counts=new java.util.HashMap<net.minecraft.world.item.Item,Integer>();for(var c:entry.cells())if(!c.state().isAir())counts.merge(c.state().getBlock().asItem(),1,Integer::sum);
  for(var c:entry.cells())h.getLevel().setBlock(origin.offset(c.pos()),Blocks.AIR.defaultBlockState(),3);
  h.assertTrue(!SchedulerCatalog.build(player,index,Direction.NORTH,origin),"Missing materials reject build");
  for(var n:counts.entrySet())player.getInventory().add(new ItemStack(n.getKey(),n.getValue()));
  h.assertTrue(SchedulerCatalog.build(player,index,Direction.NORTH,origin),"Real inventory-funded full build");
  for(var c:entry.cells())h.assertTrue(h.getLevel().getBlockState(origin.offset(c.pos())).equals(c.state()),"Built full exact block state");
  for(var n:counts.keySet())h.assertTrue(player.getInventory().countItem(n)==0,"Exact material deduction");
  h.assertTrue(SchedulerCatalog.build(player,index,Direction.NORTH,origin),"Repeat is free");
  player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
  for(var f:Direction.values()){
   for(int x=-6;x<=6;x++)for(int y=-6;y<=6;y++)for(int z=-6;z<=6;z++)h.getLevel().setBlock(origin.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
   h.assertTrue(SchedulerCatalog.build(player,index,f,origin),"Creative build in all six directions");
   for(var c:entry.cells())h.assertTrue(h.getLevel().getBlockState(origin.offset(SchedulerCatalog.orient(c.pos(),f))).equals(SchedulerCatalog.orient(c.state(),f)),"Six direction exact states");
  }
  h.succeed();
 }
}




