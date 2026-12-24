package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
import org.ae2ts.ae2ts.entity.MegastructureSpawnProtection;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class ArraySpawnGameTests {
 @GameTest(template="empty",batch="time_spawn",timeoutTicks=100) public static void time(GameTestHelper h){run(h,true);}
 @GameTest(template="empty",batch="space_spawn",timeoutTicks=100) public static void space(GameTestHelper h){run(h,false);}
 static void run(GameTestHelper h,boolean time){
  var l=h.getLevel();var at=h.absolutePos(new BlockPos(256,0,256));var origin=new BlockPos(at.getX(),120,at.getZ());
  for(int x=(origin.getX()-50)>>4;x<=(origin.getX()+50)>>4;x++)for(int z=(origin.getZ()-50)>>4;z<=(origin.getZ()+50)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
  l.setBlock(origin,(time?AccessPortRegistration.TIME_CUBE:AccessPortRegistration.SPATIAL_GEOMETRY).block().get().defaultBlockState(),2);
  var port=(AccessPortBlockEntity)l.getBlockEntity(origin);BlockPos min,max,broken;
  if(time){
   for(var c:RecursiveTimeEntropyBlueprint.cells())l.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
   var center=TimeCoreAssembly.center(origin);for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int z=-3;z<=3;z++)l.setBlock(center.offset(x,y,z),TimeCubeAssembly.referenceBlock(x,y,z).defaultBlockState(),2);
   h.assertTrue(port.refreshCubeAnimation(),"Real complete time array");
   var points=new java.util.ArrayList<BlockPos>();for(var c:RecursiveTimeEntropyBlueprint.cells())points.add(origin.offset(c.offset()));points.add(center.offset(-3,-3,-3));points.add(center.offset(3,3,3));points.add(origin);
   min=new BlockPos(points.stream().mapToInt(BlockPos::getX).min().orElseThrow(),points.stream().mapToInt(BlockPos::getY).min().orElseThrow(),points.stream().mapToInt(BlockPos::getZ).min().orElseThrow());max=new BlockPos(points.stream().mapToInt(BlockPos::getX).max().orElseThrow(),points.stream().mapToInt(BlockPos::getY).max().orElseThrow(),points.stream().mapToInt(BlockPos::getZ).max().orElseThrow());broken=center;
  }else{
   for(var c:SpatialStructure.cells())l.setBlock(origin.offset(c.offset()),c.block().defaultBlockState(),2);
   for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0)l.setBlock(origin.offset(x,y,z),(SpatialCapacity.face(x,y,z)?ProgressiveSpatialCoreRegistration.BLOCK.get():AeUnitRegistration.SPACETIME_PATTERN.block().get()).defaultBlockState(),2);
   port.spatial().refresh();SpatialInvalidation.register(port.spatial());h.assertTrue(port.spatial().formed(),"Real complete spatial array");min=origin.offset(SpatialStructure.MIN_OFFSET,SpatialStructure.MIN_OFFSET,SpatialStructure.MIN_OFFSET);max=origin.offset(SpatialStructure.MAX_OFFSET,SpatialStructure.MAX_OFFSET,SpatialStructure.MAX_OFFSET);broken=origin.above();
  }
  var middle=new BlockPos((min.getX()+max.getX())/2,(min.getY()+max.getY())/2,(min.getZ()+max.getZ())/2);
  h.assertTrue(MegastructureSpawnProtection.blocked(l,middle,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Array interior protected");
  for(var d:Direction.values()){
   var edge=new BlockPos(d==Direction.WEST?min.getX():d==Direction.EAST?max.getX():middle.getX(),d==Direction.DOWN?min.getY():d==Direction.UP?max.getY():middle.getY(),d==Direction.NORTH?min.getZ():d==Direction.SOUTH?max.getZ():middle.getZ());
   h.assertTrue(MegastructureSpawnProtection.blocked(l,edge.relative(d,10),EntityType.ZOMBIE,MobSpawnType.SPAWNER),"10th block protected "+d);
   h.assertFalse(MegastructureSpawnProtection.blocked(l,edge.relative(d,11),EntityType.ZOMBIE,MobSpawnType.NATURAL),"11th block unaffected "+d);
  }
  l.removeBlock(broken,false);if(time)port.refreshCubeAnimation();else port.spatial().invalidate();
  h.assertFalse(MegastructureSpawnProtection.blocked(l,middle,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Incomplete modules release protection");
  l.removeBlock(origin,false);h.assertFalse(MegastructureSpawnProtection.blocked(l,middle,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Removed controller releases protection");h.succeed();
 }
}
