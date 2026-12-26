package org.ae2ts.ae2ts;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import org.ae2ts.ae2ts.entity.MegastructureSpawnProtection;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MegastructureSpawnGameTests {
 @GameTest(template="empty",batch="eye_spawn",timeoutTicks=100) public static void eye(GameTestHelper h){run(h,true,Direction.NORTH);}
 @GameTest(template="empty",batch="hollow_spawn",timeoutTicks=100) public static void hollow(GameTestHelper h){for(var facing:Direction.Plane.HORIZONTAL)run(h,false,facing);}
 static void run(GameTestHelper h,boolean eye,Direction facing){
  var l=h.getLevel();var anchor=h.absolutePos(new BlockPos(eye?256:512,0,256));var origin=new BlockPos(anchor.getX(),100,anchor.getZ());
  for(int x=(origin.getX()-80)>>4;x<=(origin.getX()+80)>>4;x++)for(int z=(origin.getZ()-80)>>4;z<=(origin.getZ()+80)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
  BlockPos min,max,broken;
  if(eye){
   for(var c:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())l.setBlock(c.at(origin),c.state(),2);
   var be=(org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity)l.getBlockEntity(origin);org.ae2ts.ae2ts.cosmiceye.CosmicEyeInvalidation.register(be);h.assertTrue(be.formed(),"Real eye formed without power requirement");
   min=origin.offset(-31,-13,-31);max=origin.offset(31,33,31);broken=org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells().stream().filter(c->!c.core()).findFirst().orElseThrow().at(origin);
  }else{
   var plan=org.ae2ts.ae2ts.hollow.HollowBlueprint.open();
   for(int y=0;y<plan.height();y++)for(int d=plan.minDepth();d<=plan.maxDepth();d++)for(int x=-plan.radius();x<=plan.radius();x++)l.setBlock(new org.ae2ts.ae2ts.hollow.HollowStructure.Cell(x,y,d,Blocks.AIR).at(origin,facing),Blocks.AIR.defaultBlockState(),2);
   for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())l.setBlock(c.at(origin,facing),c.block().defaultBlockState(),2);
   l.setBlock(origin,org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState().setValue(org.ae2ts.ae2ts.hollow.HollowBlock.FACING,facing),2);
   var be=(org.ae2ts.ae2ts.hollow.HollowBlockEntity)l.getBlockEntity(origin);h.assertTrue(be.formed(),"Actual hollow formed "+facing);
   var a=plan.minCorner(origin,facing);var b=plan.maxCorner(origin,facing);
   min=new BlockPos(Math.min(a.getX(),b.getX()),a.getY(),Math.min(a.getZ(),b.getZ()));max=new BlockPos(Math.max(a.getX(),b.getX()),b.getY(),Math.max(a.getZ(),b.getZ()));broken=org.ae2ts.ae2ts.hollow.HollowStructure.cells().stream().filter(c->c.y()>1).findFirst().orElseThrow().at(origin,facing);
  }
  var center=new BlockPos((min.getX()+max.getX())/2,(min.getY()+max.getY())/2,(min.getZ()+max.getZ())/2);
  h.assertTrue(MegastructureSpawnProtection.blocked(l,center,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Interior protected");
  for(var side:Direction.values()){
   var edge=new BlockPos(side==Direction.WEST?min.getX():side==Direction.EAST?max.getX():center.getX(),side==Direction.DOWN?min.getY():side==Direction.UP?max.getY():center.getY(),side==Direction.NORTH?min.getZ():side==Direction.SOUTH?max.getZ():center.getZ());
   h.assertTrue(MegastructureSpawnProtection.blocked(l,edge.relative(side,10),EntityType.ZOMBIE,MobSpawnType.NATURAL),"10th block protected "+side);
   h.assertFalse(MegastructureSpawnProtection.blocked(l,edge.relative(side,11),EntityType.ZOMBIE,MobSpawnType.NATURAL),"11th block unaffected "+side);
  }
  for(var reason:new MobSpawnType[]{MobSpawnType.NATURAL,MobSpawnType.SPAWNER,MobSpawnType.PATROL,MobSpawnType.REINFORCEMENT}){
   var placement=new MobSpawnEvent.SpawnPlacementCheck(EntityType.ZOMBIE,l,reason,center,l.random,true);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(placement);h.assertFalse(placement.getPlacementCheckResult(),"Registered placement handler denies "+reason);
   var mob=EntityType.ZOMBIE.create(l);mob.setPos(center.getCenter());var position=new MobSpawnEvent.PositionCheck(mob,l,reason,null);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(position);h.assertTrue(position.getResult()==MobSpawnEvent.PositionCheck.Result.FAIL,"Registered position handler denies "+reason);
  }
  h.assertFalse(MegastructureSpawnProtection.blocked(l,center,EntityType.COW,MobSpawnType.NATURAL),"Passive animals unaffected");
  h.assertFalse(MegastructureSpawnProtection.blocked(l,center,EntityType.ZOMBIE,MobSpawnType.SPAWN_EGG),"Manual spawn eggs unaffected");
  h.assertFalse(MegastructureSpawnProtection.blocked(l,center,EntityType.ZOMBIE,MobSpawnType.COMMAND),"Commands unaffected");
  var original=l.getBlockState(broken);l.removeBlock(broken,false);
  if(eye)((org.ae2ts.ae2ts.cosmiceye.CosmicEyeBlockEntity)l.getBlockEntity(origin)).invalidate();else ((org.ae2ts.ae2ts.hollow.HollowBlockEntity)l.getBlockEntity(origin)).invalidate();
  h.assertFalse(MegastructureSpawnProtection.blocked(l,center,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Broken structure releases protection");
  l.setBlock(broken,original,2);l.removeBlock(origin,false);h.assertFalse(MegastructureSpawnProtection.blocked(l,center,EntityType.ZOMBIE,MobSpawnType.NATURAL),"Removed core releases protection");
  if(eye)for(var c:org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure.cells())l.removeBlock(c.at(origin),false);else for(var c:org.ae2ts.ae2ts.hollow.HollowStructure.cells())l.removeBlock(c.at(origin,facing),false);
  System.out.println("SPAWN PROTECTION PASSED eye="+eye+" facing="+facing);h.succeed();
 }
}
