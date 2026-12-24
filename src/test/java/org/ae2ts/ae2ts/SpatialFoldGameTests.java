package org.ae2ts.ae2ts;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
@GameTestHolder(Ae2ts.MOD_ID) @PrefixGameTestTemplate(false)
public final class SpatialFoldGameTests {
 @GameTest(template="empty",timeoutTicks=160)
 public static void foldBoundsAndRealFormationSynchronization(GameTestHelper h){
  var points=SpatialFoldGeometry.points();double max=0;
  for(int t=0;t<=7200;t++)for(boolean inner:new boolean[]{false,true}){
   SpatialFoldGeometry.sample(t/100.0,inner,points);
   for(var p:points){h.assertTrue(Double.isFinite(p[0])&&Math.abs(p[0])<=46&&Math.abs(p[1])<=46&&Math.abs(p[2])<=33,"All projection vertices stay within actual outer-shell bounds");max=Math.max(max,Math.abs(p[0]));}
  }
  h.assertTrue(max>40,"Effect expands beyond old central 18-block limit");
  var level=h.getLevel();var origin=h.absolutePos(new BlockPos(2,80,2));
  for(int x=(origin.getX()-47)>>4;x<=(origin.getX()+47)>>4;x++)for(int z=(origin.getZ()-34)>>4;z<=(origin.getZ()+34)>>4;z++){level.setChunkForced(x,z,true);level.getChunk(x,z);}
  level.setBlock(origin,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
  for(var cell:SpatialStructure.constructionCells())level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),2);
  var port=(AccessPortBlockEntity)level.getBlockEntity(origin);
  h.runAfterDelay(30,()->{
   port.spatial().tick();h.assertTrue(port.spatial().formed()&&port.spatialVisualFormed()&&port.spatialVisualStart()>=0,"Formed real array starts effect without optional modules or power");
   var tag=port.getUpdateTag(level.registryAccess());h.assertTrue(tag.getBoolean("SpatialVisualFormed"),"Effect state included in real client update tag");
   var cell=SpatialStructure.cells().getFirst();level.setBlock(origin.offset(cell.offset()),Blocks.AIR.defaultBlockState(),3);port.spatial().tick();
   h.assertTrue(!port.spatialVisualFormed()&&port.spatialVisualStart()==-1,"Break immediately stops visual even during validation cooldown");
   level.setBlock(origin.offset(cell.offset()),cell.block().defaultBlockState(),3);
   h.runAfterDelay(25,()->{port.spatial().tick();h.assertTrue(port.spatialVisualFormed(),"Repair restarts synchronized effect");h.succeed();});
  });
 }
}
