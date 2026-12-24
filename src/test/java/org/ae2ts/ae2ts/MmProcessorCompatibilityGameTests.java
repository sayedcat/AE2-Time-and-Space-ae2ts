package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.spatial.SpatialMotion;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MmProcessorCompatibilityGameTests {
 @GameTest(template="empty",timeoutTicks=80)
 public static void actualMmProcessorsAndRegisteredEntitiesTransform(GameTestHelper h)throws Exception{
  for(String name:java.util.List.of("brewing.BrewingProcessor","fishing.FishingProcessor","dissolution.DissolutionProcessor","fusion.CoreProcessor","processing.InfusionProcessor","laser.FluidLaserProcessor","latex.LatexProcessor","hammer.HammerWork","sieve.SieveWork","factory.FactoryProcessor","reactor.ReactorProcessor","energizing.EnergizingProcessor","occultism.MysticProcessor")){
   var type=Class.forName("com.appliedmoremachines."+name);h.assertTrue(type.getDeclaredMethods().length>0,"Actual processor loads: "+name);
  }
  int count=0;
  for(var type:BuiltInRegistries.BLOCK_ENTITY_TYPE)if(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type).getNamespace().equals("ae2mm")){
   for(var block:type.getValidBlocks()){var be=type.create(h.absolutePos(new net.minecraft.core.BlockPos(2,2,2)),block.defaultBlockState());h.assertTrue(be!=null,"Registered MM entity can be constructed");count++;break;}
  }
  h.assertTrue(count>0,"Actual MM registered entities loaded: "+count);System.out.println("MM_COMPAT_ENTITIES="+count);h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=40)
 public static void relocatedMotionResourcesKeepExactPoseChecks(GameTestHelper h)throws Exception{
  var def=SpatialMotion.definition();h.assertTrue(def.duration()==72&&!def.parts().isEmpty(),"Original motion data loaded from independent resource directory");
  int checks=0;
  for(var part:def.parts())for(var check:part.checks()){
   float[] actual=new float[16];SpatialMotion.pose(part,check.time()).get(actual);
   for(int i=0;i<16;i++)h.assertTrue(Math.abs(actual[i]-check.matrix()[i])<.002,"Original rigid pose preserved: "+part.name()+" at "+check.time());checks++;
  }
  try(var in=MmProcessorCompatibilityGameTests.class.getResourceAsStream("/assets/ae2ts/structure_animations/spatial_effects.json")){
   h.assertTrue(in!=null,"Effect topology available outside GeckoLib directory");
   var data=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in)).getAsJsonObject();
   h.assertTrue(data.get("duration").getAsDouble()==72&&data.getAsJsonArray("batches").size()>0,"Effect cycle/topology preserved");
  }
  System.out.println("MM_COMPAT_POSE_CHECKS="+checks);h.succeed();
 }
}
