package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.util.AEColor;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;

/** Real complete structure, actual AE cable/drive and native minute scans. */
@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class YggdrasilWiringGameTests {
 private static void boundary(GameTestHelper h,int version,boolean growing,boolean solid){
  var level=h.getLevel();int y=version==26?96:33;
  var origin=h.absolutePos(new BlockPos((version==26?1800:1400)+(growing?1200:solid?600:0),0,1400));origin=new BlockPos(origin.getX(),80,origin.getZ());
  var row=YggdrasilBlueprint.layer(y,version);BlockPos target=null;
  for(int i=0;i<row.size();i++){
   var p=origin.offset(row.x()[i],y,row.z()[i]);level.getChunkAt(p);level.setBlock(p,YggdrasilBlueprint.state(row.kind()[i]),2);
   if(target==null&&(solid?row.kind()[i]==1:row.kind()[i]==0))target=p;
  }
  h.assertTrue(target!=null,"Has selected blueprint material");
  var expected=level.getBlockState(target);
  level.setBlock(target,AEBlocks.DRIVE.block().defaultBlockState(),2);var host=level.getBlockEntity(target);
  h.assertTrue(level.getCapability(appeng.api.AECapabilities.IN_WORLD_GRID_NODE_HOST,target)!=null,"Actual isolated unpowered AE host capability");
  var saved=new net.minecraft.nbt.CompoundTag();var rows=new net.minecraft.nbt.ListTag();var tree=new net.minecraft.nbt.CompoundTag();
  tree.putLong("Origin",origin.asLong());tree.putInt("Blueprint",version);tree.putInt("Stage",growing?YggdrasilGrowth.GROW:YggdrasilGrowth.REPAIR);
  tree.putInt("ScanY",y);tree.putInt("Radius",y);tree.putBoolean("Busy",growing);rows.add(tree);saved.put("Trees",rows);
  var data=YggdrasilGrowth.FACTORY.deserializer().apply(saved,level.registryAccess());
  if(growing){level.getChunkAt(origin);level.setBlock(origin.below(),Blocks.DIRT.defaultBlockState(),2);level.setBlock(origin,YggdrasilRegistration.SAPLING.get().defaultBlockState(),2);}
  data.advance(level);if(data.at(origin).index>0)data.advance(level);
  if(!growing&&!solid)h.assertTrue(level.getBlockEntity(target)==host,"Maintenance preserves unpowered cavity host for blueprint "+version);
  else h.assertTrue(level.getBlockState(target)==expected&&level.getBlockEntity(target)!=host,"Initial growth or solid structure still replaces AE host for blueprint "+version);
 }
 @GameTest(template="empty",timeoutTicks=200) public static void maintenancePreservesUnpoweredCavityHostsBothVersions(GameTestHelper h){for(int v:new int[]{32,26})boundary(h,v,false,false);h.succeed();}
 @GameTest(template="empty",timeoutTicks=200) public static void maintenanceReplacesHostsInSolidStructureBothVersions(GameTestHelper h){for(int v:new int[]{32,26})boundary(h,v,false,true);h.succeed();}
 @GameTest(template="empty",timeoutTicks=200) public static void initialGrowthStillClearsCavityHostsBothVersions(GameTestHelper h){for(int v:new int[]{32,26})boundary(h,v,true,false);h.succeed();}
 @GameTest(template="empty",timeoutTicks=7000) public static void fullTreeCableSurvivesMinuteScansAndPassesSevenG(GameTestHelper h){
  var level=h.getLevel();var origin=new BlockPos(h.absolutePos(new BlockPos(0,0,0)).getX()+800,80,h.absolutePos(new BlockPos(0,0,0)).getZ()+800);
  // Build the actual approved blueprint once. Growth itself is covered by the separate full-tree regression.
  for(int y=YggdrasilBlueprint.MIN_Y;y<=YggdrasilBlueprint.MAX_Y;y++){
   var layer=YggdrasilBlueprint.layer(y);
   for(int i=0;i<layer.size();i++){
    var p=origin.offset(layer.x()[i],y,layer.z()[i]);
    level.getChunkAt(p);level.setBlock(p,YggdrasilBlueprint.state(layer.kind()[i]),2);
   }
  }
  var data=YggdrasilGrowth.get(level);data.plant(level,origin);var tree=data.at(origin);
  tree.stage=YggdrasilGrowth.FORMED;tree.next=Long.MAX_VALUE;
  var heart=(YggdrasilHeartcoreBlockEntity)level.getBlockEntity(tree.heart());heart.refreshStatus(tree);
  var cable=tree.heart().above();var power=cable.above();var drivePos=power.above();
  PartHelper.setPart(level,cable,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  level.setBlock(power,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
  level.setBlock(drivePos,AEBlocks.DRIVE.block().defaultBlockState(),3);
  var drive=(appeng.blockentity.storage.DriveBlockEntity)level.getBlockEntity(drivePos);
  var disc=org.ae2ts.ae2ts.storage.cosmic.CosmicCellRegistration.ITEM.toStack();drive.getInternalInventory().setItemDirect(0,disc);
  // A few fixed, locally loaded test chunks replace player proximity only in this independent fixture.
  var held=new java.util.HashSet<net.minecraft.world.level.ChunkPos>();
  for(var pos:java.util.List.of(origin,tree.heart(),drivePos)){
   var chunk=new net.minecraft.world.level.ChunkPos(pos);held.add(chunk);level.setChunkForced(chunk.x,chunk.z,true);
  }
  final int[] phase={0};final long[] start={0},resume={0},prior={0};final boolean[] sawRepair={false};
  final BlockPos[] damaged=new BlockPos[3];
  h.onEachTick(()->{
   if(phase[0]==0&&h.getTick()>=100){
   h.assertTrue(heart.networkConnected()&&heart.getMainNode().isActive(),"Actual native cable connects heart to drive");
   tree.next=level.getGameTime()+1200; // Let the native one-minute check happen, not a simulated manual scan.
   start[0]=level.getGameTime();phase[0]=1;
   }else if(phase[0]==1&&level.getGameTime()-start[0]>=2601){
    h.assertTrue(level.getBlockEntity(cable) instanceof appeng.blockentity.networking.CableBusBlockEntity,"Minute scan must preserve AE cable in cavity air");
    h.assertTrue(level.getBlockEntity(power)!=null&&level.getBlockEntity(drivePos)==drive,"Minute scan must preserve the other cavity AE nodes");
    h.assertTrue(tree.stage!=YggdrasilGrowth.REPAIR,"AE cavity wiring is not structural damage");
    h.assertTrue(heart.networkConnected()&&heart.getMainNode().isActive(),"Heart stays rooted and active after minute scan");
    var inventory=heart.getMainNode().getGrid().getStorageService().getInventory();
    long count=inventory.extract(AEItemKey.of(Items.IRON_INGOT),Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.ofMachine(heart));
    h.assertTrue(count>=120_000_000_000L,"Keeps adding past 7G through two minute scans, native scheduler and real cosmic disc: "+count);
    System.out.println("YGG_WIRING_CONTINUOUS ticks="+(level.getGameTime()-start[0])+" iron="+count);
    // Damage true structural material and a non-network occupant of explicit air.
    var row=YggdrasilBlueprint.layer(34);BlockPos stone=null;
    for(int i=0;i<row.size();i++)if(row.kind()[i]==0&&row.x()[i]!=-2){stone=origin.offset(row.x()[i],34,row.z()[i]);break;}
    h.assertTrue(stone!=null,"Fixture has cavity air");var foreign=stone;
    level.setBlock(foreign,Blocks.STONE.defaultBlockState(),2);
    var wood=tree.heart().east();level.setBlock(wood,Blocks.AIR.defaultBlockState(),2);
    var leafRow=YggdrasilBlueprint.layer(50);BlockPos leaf=null;net.minecraft.world.level.block.state.BlockState leafState=null;
    for(int i=0;i<leafRow.size();i++)if(leafRow.kind()[i]==2){leaf=origin.offset(leafRow.x()[i],50,leafRow.z()[i]);leafState=YggdrasilBlueprint.state(leafRow.kind()[i]);break;}
    h.assertTrue(leaf!=null,"Fixture has real leaves");var wetLeaf=leaf;var expectedLeaf=leafState;
    level.setBlock(wetLeaf,expectedLeaf.setValue(net.minecraft.world.level.block.LeavesBlock.WATERLOGGED,true),2);
    damaged[0]=wood;damaged[1]=foreign;damaged[2]=wetLeaf;
    tree.next=level.getGameTime();phase[0]=2;
   }else if(phase[0]==2){
     if(tree.stage==YggdrasilGrowth.REPAIR){sawRepair[0]=true;if(tree.index==0)tree.next=level.getGameTime();}
     if(sawRepair[0]&&tree.stage==YggdrasilGrowth.FORMED){
      h.assertTrue(level.getBlockState(damaged[0]).is(YggdrasilRegistration.ROOT.get()),"Root structural block repaired normally");
      h.assertTrue(level.getBlockState(damaged[1]).isAir(),"Non-AE cavity obstruction still cleared");
      h.assertTrue(level.getBlockState(damaged[2]).is(YggdrasilRegistration.LEAVES.get())&&!level.getBlockState(damaged[2]).getValue(net.minecraft.world.level.block.LeavesBlock.WATERLOGGED),"Waterlogged leaf still repaired despite distance tolerance");
      h.assertTrue(level.getBlockEntity(cable)!=null&&heart.networkConnected(),"Repair also preserves actual cable");
      prior[0]=heart.getMainNode().getGrid().getStorageService().getInventory().extract(AEItemKey.of(Items.IRON_INGOT),Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.ofMachine(heart));
      tree.next=Long.MAX_VALUE; // Finish one observation then stop this callback.
      sawRepair[0]=false;
      resume[0]=level.getGameTime()+25;phase[0]=3;
     }
   }else if(phase[0]==3&&level.getGameTime()>=resume[0]){
       long after=heart.getMainNode().getGrid().getStorageService().getInventory().extract(AEItemKey.of(Items.IRON_INGOT),Long.MAX_VALUE,Actionable.SIMULATE,IActionSource.ofMachine(heart));
       h.assertTrue(after>prior[0],"Production automatically resumes after real repair");
       for(var c:held)level.setChunkForced(c.x,c.z,false);h.succeed();
       phase[0]=4;
   }
  });
 }
}
