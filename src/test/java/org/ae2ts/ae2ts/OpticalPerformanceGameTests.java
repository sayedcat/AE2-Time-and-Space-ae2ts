package org.ae2ts.ae2ts;

import java.util.List;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.fiber.*;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class OpticalPerformanceGameTests {
 @GameTest(template="empty",batch="opticalManyLenses",timeoutTicks=100)
 public static void sixtyFourRealReflectedPathsTickAndClean(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);l.updateSkyBrightness();
  var base=h.absolutePos(new BlockPos(1100,260,0));var lenses=new java.util.ArrayList<BlockPos>();
  var support=org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState();
  for(int x=0;x<8;x++)for(int z=0;z<8;z++){
   var mirror=base.offset(x*16,0,z*16);var source=mirror.above(3);CrystalLightGameTests.force(l,source);
   for(var p:new BlockPos[]{source,mirror}){l.setBlock(p.east(),support,3);l.setBlock(p.west(),support,3);lenses.add(p);}
   l.setBlock(source,LensRegistration.LENS.get().defaultBlockState(),3);
   l.setBlock(mirror,LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);
  }
  long now=l.getGameTime();long[] times=new long[7];
  try{
   for(int pass=0;pass<times.length;pass++){
    l.getServer().getWorldData().overworldData().setGameTime((now/5+1+pass)*5);
    long start=System.nanoTime();
    for(var p:lenses)LensBlockEntity.tick(l,p,l.getBlockState(p),(LensBlockEntity)l.getBlockEntity(p));
    times[pass]=System.nanoTime()-start;
   }
   for(int i=1;i<lenses.size();i+=2){var mirror=lenses.get(i);h.assertTrue(LensBeam.emitted(l,mirror,Direction.SOUTH)==13&&LensBeam.lightAt(l,mirror.south(10))==3,"Every real reflected path preserves ten-cell range and attenuation: source="+LensBeam.emitted(l,mirror.above(3),Direction.DOWN)+", mirror="+LensBeam.emitted(l,mirror,Direction.SOUTH)+", endpoint="+LensBeam.lightAt(l,mirror.south(10))+", state="+l.getBlockState(mirror));}
   java.util.Arrays.sort(times);System.out.println("OPTICAL_LENS_BENCH paths=64 entities=128 median_ms="+times[3]/1e6+" max_ms="+times[6]/1e6);
   l.setDayTime(18000);l.updateSkyBrightness();
   for(var p:lenses)h.assertTrue(LensBeam.incoming(l,p)==0,"All paths lose real sunlight at night");
  }finally{
   l.getServer().getWorldData().overworldData().setGameTime(now);l.setDayTime(6000);l.updateSkyBrightness();
   for(var p:lenses){l.removeBlock(p,false);l.removeBlock(p.east(),false);l.removeBlock(p.west(),false);}
  }
  h.succeed();
 }
 @GameTest(template="empty",batch="opticalPerformance",timeoutTicks=180)
 public static void manyFibersRepeatedQueriesAndImmediateObstruction(GameTestHelper h){
  var l=OpticalLightGameTests.realm(h);CrystalLightGameTests.force(l,BlockPos.ZERO);
  OpticalLightGameTests.clean(l);
  var first=OpticalLightGameTests.fiber(l,new BlockPos(0,2,4),true);
  appeng.parts.networking.CablePart last=first;
  for(int x=1;x<=80;x++){
   CrystalLightGameTests.force(l,new BlockPos(x,2,4));
   last=OpticalLightGameTests.fiber(l,new BlockPos(x,2,4),true);
  }
  var endpoint=last;
  h.runAfterDelay(50,()->{
   OpticalLightGameTests.ray(l);var node=first.getGridNode();var grid=node.getGrid();
   int nodes=0;for(var ignored:grid.getNodes())nodes++;
   h.assertTrue(nodes>=81,"Actual connected 81-fiber network");
   for(int i=0;i<30;i++)node.getMaxChannels();
   long start=System.nanoTime();
   for(int i=0;i<1000;i++)h.assertTrue(node.getMaxChannels()==8,"Repeated real channel lookup remains illuminated");
   long channels=System.nanoTime()-start;start=System.nanoTime();
   for(int i=0;i<1000;i++)h.assertTrue(OpticalLightNetwork.illumination(node)==11,"Repeated receiver lookup preserves intensity");
   System.out.println("OPTICAL_BENCH nodes="+nodes+" channel1000_ms="+channels/1e6+" receiver1000_ms="+(System.nanoTime()-start)/1e6);
   var blocker=new BlockPos(0,2,-10);l.setBlock(blocker,Blocks.STONE.defaultBlockState(),3);
   h.assertTrue(node.getMaxChannels()==0&&OpticalLightNetwork.illumination(node)==0,"Same-tick blocker invalidates lit results");
   l.removeBlock(blocker,false);
   h.assertTrue(node.getMaxChannels()==8&&OpticalLightNetwork.illumination(node)==11,"Same-tick removal restores receiver and channels");
   var remote=appeng.api.networking.GridHelper.createConnection(node,endpoint.getGridNode());
   h.assertTrue(node.getGrid()==endpoint.getGridNode().getGrid()&&node.getMaxChannels()==0,"Same-grid remote edge immediately invalidates safety");
   remote.destroy();
   h.assertTrue(node.getMaxChannels()==8,"Removing remote edge restores unchanged physical grid in same tick");
   CollapseLight.clientRays(l,List.of());
   h.assertTrue(node.getMaxChannels()==0,"Same-tick source removal invalidates cached network");
   for(int x=0;x<=80;x++)l.removeBlock(new BlockPos(x,2,4),false);
   OpticalLightGameTests.clean(l);h.succeed();
  });
 }
 @GameTest(template="empty",batch="opticalCacheGeometry",timeoutTicks=80)
 public static void sameTickMirrorRoofDirectChunkWriteAndSourceRemoval(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);l.updateSkyBrightness();
  var source=h.absolutePos(new BlockPos(900,250,0));CrystalLightGameTests.force(l,source);
  var mirror=source.below(3);
  for(var p:new BlockPos[]{source,mirror}){
   l.setBlock(p.east(),org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
   l.setBlock(p.west(),org.ae2ts.ae2ts.block.ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  }
  l.setBlock(source,LensRegistration.LENS.get().defaultBlockState(),3);
  l.setBlock(mirror,LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.FACING,Direction.SOUTH),3);
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.SOUTH)==13,"Initial physical mirror receives thirteen: root="+LensBeam.emitted(l,source,Direction.DOWN)+", mirror="+LensBeam.emitted(l,mirror,Direction.SOUTH)+", sourceState="+l.getBlockState(source)+", mirrorState="+l.getBlockState(mirror)+", day="+l.isDay());
  l.setBlock(source.above(),LensRegistration.LIGHT.get().defaultBlockState().setValue(GravitationalLensBlock.LIGHT,8),3);
  l.setBlock(source.east(3),Blocks.STONE.defaultBlockState(),3); // Force a fresh optical epoch with the marker still present.
  h.assertTrue(LensBeam.emitted(l,source,Direction.DOWN)==16,"Private transparent light marker cannot become a sunlight roof");
  l.removeBlock(source.above(),false);l.removeBlock(source.east(3),false);
  l.getChunkAt(source).setBlockState(source.above(),Blocks.STONE.defaultBlockState(),false);
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.SOUTH)==0,"Direct chunk roof write invalidates source and recursive relay");
  l.removeBlock(source.above(),false);
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.SOUTH)==13,"Same-tick roof removal restores relay");
  l.setBlock(mirror,l.getBlockState(mirror).setValue(GravitationalLensBlock.FACING,Direction.NORTH),3);
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.SOUTH)==0&&LensBeam.emitted(l,mirror,Direction.NORTH)==13,"Mirror rotation invalidates cached direction");
  l.setDayTime(18000);l.updateSkyBrightness();
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.NORTH)==0,"Same-tick night invalidates sunlight");
  l.setDayTime(6000);l.updateSkyBrightness();
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.NORTH)==13,"Day restores sunlight");
  LensBlockEntity.tick(l,source,l.getBlockState(source),(LensBlockEntity)l.getBlockEntity(source));
  l.removeBlock(source,false);
  h.assertTrue(LensBeam.emitted(l,mirror,Direction.NORTH)==0,"Removing real source immediately removes cached reflected power");
  var unloaded=new BlockPos(20000000,100,20000000);
  h.assertTrue(!l.hasChunkAt(unloaded)&&LensBeam.receiverLightAt(l,unloaded)==0&&LensBeam.lightAt(l,unloaded)==0&&!l.hasChunkAt(unloaded),"Cached receiver queries never force unloaded chunks");
  for(var p:new BlockPos[]{mirror,mirror.east(),mirror.west(),source.east(),source.west()})l.removeBlock(p,false);
  h.succeed();
 }
 @GameTest(template="empty",batch="opticalEntryIntercept",timeoutTicks=110)
 public static void interveningMirrorMustInterceptExternalEntry(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);l.updateSkyBrightness();
  var center=h.absolutePos(new BlockPos(700,240,0));CrystalLightGameTests.force(l,center);
  var mirror=center.north(7);var source=mirror.above(2);var intercept=mirror.south(2);
  CrystalLightGameTests.mount(l,source,false,Direction.SOUTH);
  CrystalLightGameTests.mount(l,mirror,true,Direction.SOUTH);
  l.setBlock(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);
  var field=(TimeCollapsePortalBlockEntity)l.getBlockEntity(center);
  var tag=field.saveWithoutMetadata(l.registryAccess());tag.putInt("FormationTicks",160);field.loadWithComponents(tag,l.registryAccess());
  h.runAfterDelay(35,()->{
   h.assertTrue(field.isExcited(),"Unobstructed external beam excites field");
   CrystalLightGameTests.mount(l,intercept,true,Direction.SOUTH);
  });
  h.runAfterDelay(60,()->{
   h.assertTrue(LensBeam.emitted(l,intercept,Direction.DOWN)>0,"Intermediate mirror reflects arriving beam downward");
   h.assertTrue(!field.isExcited(),"Original beam cannot pass through intervening reflecting lens to sphere");
   l.removeBlock(intercept,false);l.removeBlock(intercept.east(),false);
  });
  h.runAfterDelay(85,()->{
   h.assertTrue(field.isExcited(),"Removing intermediate mirror restores field");
   for(var p:new BlockPos[]{source,source.east(),mirror,mirror.east(),center})l.removeBlock(p,false);
   h.succeed();
  });
 }
}
