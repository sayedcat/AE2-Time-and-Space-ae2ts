package org.ae2ts.ae2ts;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class PhotosensitiveMergeGameTests {
 @GameTest(template="empty",timeoutTicks=100)
 public static void itemCapacityContainerOutputAndModeRetention(GameTestHelper h){
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(5,20,5));
  for(var d:Direction.values())l.setBlock(p.relative(d),Blocks.AIR.defaultBlockState(),3);
  var state=Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState().setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.OUTPUT);
  l.setBlock(p,state,3);var be=(PhotosensitivePortEntity)l.getBlockEntity(p);var handler=be.handler(null);
  var rest=net.neoforged.neoforge.items.ItemHandlerHelper.insertItemStacked(handler,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,64),false);
  h.assertTrue(rest.getCount()==54&&be.stored()==10,"Total capacity exactly ten items");
  var saved=be.saveWithoutMetadata(l.registryAccess());be.loadWithComponents(saved,l.registryAccess());h.assertTrue(be.stored()==10,"Ten-item buffer survives reload");
  l.setBlock(p,state.setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.PHOTOSENSITIVE),3);
  h.assertTrue(be.stored()==10&&!handler.insertItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND),false).isEmpty(),"Mode switch retains inventory and closes input");
  l.setBlock(p,state,3);l.setBlock(p.east(),Blocks.BARREL.defaultBlockState(),3);
  h.runAfterDelay(30,()->{
   var barrel=(net.minecraft.world.level.block.entity.BarrelBlockEntity)l.getBlockEntity(p.east());
   h.assertTrue(barrel.getItem(0).getCount()>0&&barrel.getItem(0).getCount()+be.stored()==10,"Real container output preserves total");
   h.succeed();
  });
 }
 @GameTest(template="empty",timeoutTicks=60)
 public static void threeFacesPrioritySummationAndBackEmission(GameTestHelper h){
  var l=h.getLevel();var p=h.absolutePos(new BlockPos(8,25,8));
  for(int x=-6;x<=25;x++)for(int y=-6;y<=6;y++)l.setBlock(p.offset(x,y,0),Blocks.AIR.defaultBlockState(),3);
  var state=Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState().setValue(PhotosensitivePortBlock.FACING,Direction.WEST);
  l.setBlock(p,state,3);
  var front=PrismSpectrum.ray(l,p.west(3),Direction.EAST,0,16);
  var top=PrismSpectrum.ray(l,p.above(3),Direction.DOWN,0,16);
  var bottom=PrismSpectrum.ray(l,p.below(3),Direction.UP,1,16);
  var hits=new ArrayList<PrismSpectrum.Hit>();hits.addAll(front.hits());hits.addAll(top.hits());hits.addAll(bottom.hits());
  h.assertTrue(hits.size()==3,"Front/top/bottom receive independently");
  var sum=SpectrumNetwork.combine(hits);h.assertTrue(sum.color()==0&&sum.strength()==26,"Two reds sum, yellow discarded");
  h.assertTrue(sum.latticeEnergyJ().compareTo(new java.math.BigDecimal("208"))==0,"Merged red lattice energy is 208 J");
  for(int color=0;color<5;color++)h.assertTrue(PrismSpectrum.latticeEnergyJ(color,16).compareTo(java.math.BigDecimal.valueOf((8-color)*16L))==0,"Five frequency lattice energies");
  var reverse=PrismSpectrum.ray(l,p.east(3),Direction.WEST,0,16);h.assertTrue(reverse.hits().isEmpty(),"Back cannot receive");
  var out=PrismSpectrum.ray(l,p,Direction.EAST,sum.color(),sum.strength());
  h.assertTrue(out.beams().getFirst().strength()==25&&out.beams().getFirst().frequency()==800,"Back output preserves red frequency and loses one per cell");
  h.assertTrue(out.beams().getFirst().latticeEnergyJ().compareTo(new java.math.BigDecimal("200"))==0,"One-cell attenuation updates energy");
  h.assertTrue(out.beams().size()==25,"Combined strength exceeds original 16 without truncation");
  h.assertTrue(l.getBlockState(p.east(10)).isAir(),"Output does not create block light");
  l.setBlock(p.east(4),Blocks.STONE.defaultBlockState(),3);
  h.assertTrue(PrismSpectrum.ray(l,p,Direction.EAST,0,26).beams().size()==4,"Output stops at block");
  l.setBlock(p,state.setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.INPUT),3);
  h.assertTrue(PrismSpectrum.ray(l,p.west(3),Direction.EAST,0,16).hits().isEmpty(),"Only photosensitive mode merges");
  for(var facing:Direction.values()){
   var s=state.setValue(PhotosensitivePortBlock.FACING,facing);
   h.assertTrue(PrismSpectrum.accepts(s,facing),"Six-axis front receives");
   h.assertTrue(!PrismSpectrum.accepts(s,facing.getOpposite()),"Six-axis back excluded");
  }
  h.succeed();
 }
}
