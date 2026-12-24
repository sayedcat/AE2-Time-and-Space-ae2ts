package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.motherrock.*;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CrystalLightGameTests {
 static void mount(ServerLevel l,BlockPos p,boolean mirror,Direction dir){
  l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(p,(mirror?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState()
   .setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,dir),3);
 }
 static void force(ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 static void reset(ServerLevel l,BlockPos p){try{for(String n:new String[]{"last","work","stages"}){var f=LuxSeedGrowth.class.getDeclaredField(n);f.setAccessible(true);((java.util.Map<?,?>)f.get(LuxSeedGrowth.get(l))).remove(p.asLong());}}catch(Exception e){throw new RuntimeException(e);}}
 static void pulse(ServerLevel l,BlockPos lens,long time){l.getServer().getWorldData().overworldData().setGameTime(time);LensBlockEntity.tick(l,lens,l.getBlockState(lens),(LensBlockEntity)l.getBlockEntity(lens));}
 @GameTest(template="empty",batch="crystalDay",timeoutTicks=220)
 public static void actualSunlightCertusFiveSecondsAndNoOtherMother(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());
  var lens=h.absolutePos(new BlockPos(120,300,120));force(l,lens);mount(l,lens,false,Direction.SOUTH);
  var target=lens.below(3);var untouched=target.east(4);var time=target.east(6);
  l.setBlock(target,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);
  l.setBlock(untouched,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);
  l.setBlock(time,TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get().defaultBlockState(),3);reset(l,target);
  h.onEachTick(()->{if(l.getBlockEntity(lens) instanceof LensBlockEntity be)LensBlockEntity.tick(l,lens,l.getBlockState(lens),be);});
  h.runAfterDelay(90,()->h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Before 100 loaded ticks source remains Certus"));
  h.runAfterDelay(115,()->{
   var diagnostic=new CompoundTag();LuxSeedGrowth.get(l).save(diagnostic,l.registryAccess());
   h.assertTrue(l.getBlockState(target).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Actual daytime lens converts flawless Certus in five seconds: power="+LensBeam.emitted(l,lens,Direction.DOWN)+", target="+l.getBlockState(target)+", exposure="+diagnostic);
   h.assertTrue(l.getBlockState(untouched).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Ambient sunlight never converts adjacent mother");
   h.assertTrue(l.getBlockState(time).is(TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get()),"Time mother untouched");
   l.setBlock(target,TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get().defaultBlockState(),3);
  });
  h.runAfterDelay(215,()->{h.assertTrue(l.getBlockState(target).is(TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get()),"Actually irradiated time mother is not a conversion input");l.removeBlock(lens,false);h.succeed();});
 }
 @GameTest(template="empty",batch="crystalPause",timeoutTicks=80)
 public static void boundaryDedupSavePauseNightBlockAndDimensionGuard(GameTestHelper h){
  var l=h.getLevel();var lens=h.absolutePos(new BlockPos(220,300,120));force(l,lens);l.setDayTime(6000);mount(l,lens,false,Direction.SOUTH);
  var target=lens.below(3);l.setBlock(target,AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState(),3);reset(l,target);
  long start=(l.getGameTime()+4)/5*5;
  try{
   for(int i=0;i<20;i++){pulse(l,lens,start+i*5);pulse(l,lens,start+i*5);}
   h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Multiple same-tick sources cannot finish before full 100 ticks");
   var saved=new CompoundTag();LuxSeedGrowth.get(l).save(saved,l.registryAccess());
   var row=saved.getList("Seeds",10).stream().map(CompoundTag.class::cast).filter(x->x.getLong("Pos")==target.asLong()).findFirst().orElseThrow();
   h.assertTrue(row.getInt("Work")==95&&row.getInt("Stage")==1,"Exact 95 ticks persisted with stage");
   var loader=LuxSeedGrowth.class.getDeclaredMethod("load",CompoundTag.class,HolderLookup.Provider.class);loader.setAccessible(true);
   var loaded=(LuxSeedGrowth)loader.invoke(null,saved,l.registryAccess());var copy=new CompoundTag();loaded.save(copy,l.registryAccess());h.assertTrue(copy.equals(saved),"Exposure survives SavedData roundtrip");
   l.setDayTime(18000);l.updateSkyBrightness();pulse(l,lens,start+100);h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Night adds no exposure");
   l.setDayTime(6000);l.updateSkyBrightness();l.setBlock(lens.below(),Blocks.STONE.defaultBlockState(),3);pulse(l,lens,start+105);h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Intervening stone blocks endpoint");
   l.removeBlock(lens.below(),false);pulse(l,lens,start+2000);h.assertTrue(l.getBlockState(target).is(AEBlocks.FLAWLESS_BUDDING_QUARTZ.block()),"Offline gap contributes no ticks");
   pulse(l,lens,start+2005);h.assertTrue(l.getBlockState(target).is(LuxMotherRockRegistration.SPARKLING.block().get()),"One final paid exposure interval completes paused work");
   for(int i=0;i<25;i++)pulse(l,lens,start+2010+i*5);
   h.assertTrue(l.getBlockState(target).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Lux cannot become spatial outside field dimension");
  }catch(ReflectiveOperationException e){throw new RuntimeException(e);}finally{l.getServer().getWorldData().overworldData().setGameTime(start);l.removeBlock(lens,false);}
  h.succeed();
 }
 @GameTest(template="empty",batch="crystalSpatial",timeoutTicks=280)
 public static void realExcitedFieldRaisedHorizontalBeamConvertsSpatial(GameTestHelper h){
  var l=h.getLevel();var dest=l.getServer().getLevel(TimeCollapseDimension.KEY);
  var center=h.absolutePos(new BlockPos(400,240,0));force(l,center);
  var mirror=center.north(7);var source=mirror.above(2);mount(l,source,false,Direction.SOUTH);mount(l,mirror,true,Direction.SOUTH);
  l.setBlock(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);var field=(TimeCollapsePortalBlockEntity)l.getBlockEntity(center);
  var tag=field.saveWithoutMetadata(l.registryAccess());tag.putInt("FormationTicks",160);field.loadWithComponents(tag,l.registryAccess());l.setDayTime(6000);
  for(int z=-50;z<=15;z++){var p=new BlockPos(0,2,z);force(dest,p);dest.removeBlock(p,false);dest.removeBlock(p.east(),false);}
  var target=new BlockPos(0,2,4);var low=new BlockPos(0,0,4);var faded=new BlockPos(1,2,4);
  dest.setBlock(target,LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState(),3);
  dest.setBlock(low,LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState(),3);
  dest.setBlock(faded,LuxMotherRockRegistration.FADED.block().get().defaultBlockState(),3);reset(dest,target);
  h.runAfterDelay(35,()->{
   h.assertTrue(field.isExcited(),"External real daylight puts sphere in excited state first");
   var ray=CollapseLight.rays(dest).stream().filter(x->x.direction()==Direction.SOUTH).findFirst().orElseThrow();
   h.assertTrue(ray.origin().equals(new BlockPos(0,2,-50))&&ray.focus().equals(new BlockPos(0,2,0)),"Real imported horizontal light raised exactly two blocks");
   h.assertTrue(CollapseLight.at(dest,new BlockPos(0,2,2),null)>0&&CollapseLight.at(dest,new BlockPos(0,0,2),null)==0,"Light computation follows raised path only");
   h.assertTrue(dest.getBlockState(target).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Cannot complete after only 35 ticks");
  });
  h.runAfterDelay(125,()->{
   h.assertTrue(dest.getBlockState(target).is(SpatialCrystalRegistration.MOTHER_ROCK.get()),"Direct imported beam converts Lux into actual spatial mother in 100 ticks");
   h.assertTrue(dest.getBlockState(low).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Old lower beam height cannot convert");
   h.assertTrue(dest.getBlockState(faded).is(LuxMotherRockRegistration.FADED.block().get()),"Degraded Lux tier remains unchanged");
   dest.setBlock(target,LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState(),3);reset(dest,target);
   h.assertTrue(dest.setBlock(new BlockPos(0,2,-10),Blocks.STONE.defaultBlockState(),3),"Fixture places approach blocker");
  });
  h.runAfterDelay(240,()->{
   h.assertTrue(dest.getBlockState(target).is(LuxMotherRockRegistration.SPARKLING.block().get()),"Approach blocker prevents spatial conversion; blocker="+dest.getBlockState(new BlockPos(0,2,-10))+", rays="+CollapseLight.rays(dest)+", target="+dest.getBlockState(target));
   l.removeBlock(source,false);l.removeBlock(mirror,false);l.removeBlock(center,false);
   dest.removeBlock(new BlockPos(0,2,-10),false);dest.removeBlock(target,false);dest.removeBlock(low,false);dest.removeBlock(faded,false);h.succeed();
  });
 }
}
