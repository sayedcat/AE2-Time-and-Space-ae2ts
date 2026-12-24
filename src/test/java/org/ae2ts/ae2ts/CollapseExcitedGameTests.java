package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.energy.*;
import appeng.api.config.*;
import appeng.core.definitions.*;
import appeng.blockentity.powersink.AEBasePoweredBlockEntity;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class CollapseExcitedGameTests {
 private static ServerLevel realm(GameTestHelper h){return h.getLevel().getServer().getLevel(TimeCollapseDimension.KEY);}
 private static void force(ServerLevel l,BlockPos p){var c=new ChunkPos(p);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)l.setChunkForced(c.x+x,c.z+z,true);}
 private static void lens(ServerLevel l,BlockPos p,boolean shimmer,Direction dir){l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(p,(shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true).setValue(GravitationalLensBlock.FACING,dir),3);}
 private static TimeCollapsePortalBlockEntity field(ServerLevel l,BlockPos p){l.setBlock(p,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);var be=(TimeCollapsePortalBlockEntity)l.getBlockEntity(p);var tag=be.saveWithoutMetadata(l.registryAccess());tag.putInt("FormationTicks",160);be.loadWithComponents(tag,l.registryAccess());return be;}
 @GameTest(template="empty",timeoutTicks=240,batch="collapse")
 public static void realSphereHitImportsAtFiftyRelaysAndCleansOnLoss(GameTestHelper h){
  var l=h.getLevel();var dest=realm(h);var center=h.absolutePos(new BlockPos(0,200,0));force(l,center);
  var origin=new BlockPos(0,50,0);force(dest,origin);force(dest,BlockPos.ZERO);for(var cell:BlockPos.betweenClosed(new BlockPos(-1,-4,-1),new BlockPos(1,1,1)))dest.removeBlock(cell,false);lens(dest,BlockPos.ZERO.below(3),true,Direction.SOUTH);
  var source=center.above(7);lens(l,source,false,Direction.SOUTH);var f=field(l,center);
  l.setDayTime(6000);l.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,l.getServer());
  h.runAfterDelay(85,()->{
   h.assertTrue(f.isExcited(),"Lens hits sphere surface, seven cells from marker");
   h.assertTrue(CollapseLight.rays(dest).stream().anyMatch(r->r.direction()==Direction.DOWN&&r.origin().equals(origin)&&r.brightness()==11),"Emerges on same side at +50; four blocks to sphere consume four levels");
   h.assertTrue(dest.getBlockState(origin).isAir(),"Approach at fifty remains non-emitting air");
   h.assertTrue(LensBeam.incoming(dest,BlockPos.ZERO.below(3))==12,"Internal tilted lens receives twelve after origin");
   h.assertTrue(dest.getBlockState(BlockPos.ZERO.below(3).south(2)).getValue(GravitationalLensBlock.LIGHT)==10,"Internal horizontal relay continues attenuation");
   h.assertTrue(dest.getBrightness(LightLayer.BLOCK,BlockPos.ZERO.below(3).south(2))>=10,"Actual light engine lights post-origin segment");
   l.setBlock(source.above(),Blocks.STONE.defaultBlockState(),3);
  });
  h.runAfterDelay(130,()->{
   h.assertTrue(!f.isExcited()&&CollapseLight.rays(dest).isEmpty(),"Roof immediately removes continuous excitation");
   h.assertTrue(LensBeam.incoming(dest,BlockPos.ZERO.below(3))==0,"Internal relay cannot self-sustain");
   h.assertTrue(dest.getBrightness(LightLayer.BLOCK,BlockPos.ZERO.below(3).south(2))==0,"Imported real light cleaned");
   l.removeBlock(source.above(),false);
  });
  h.runAfterDelay(165,()->{h.assertTrue(f.isExcited(),"Removing roof restores excitation");l.removeBlock(center,false);});
  h.runAfterDelay(200,()->{h.assertTrue(CollapseLight.rays(dest).isEmpty(),"Removing field clears imported light");l.removeBlock(source,false);l.removeBlock(source.east(),false);dest.removeBlock(BlockPos.ZERO.below(3),false);dest.removeBlock(BlockPos.ZERO.below(3).east(),false);h.succeed();});
 }
 @GameTest(template="empty",timeoutTicks=250,batch="collapseHorizontal")
 public static void horizontalEntryMultipleFieldsAndNightRemainIndependent(GameTestHelper h){
  var l=h.getLevel();var dest=realm(h);var center=h.absolutePos(new BlockPos(64,200,0));force(l,center);
  var mirror=center.north(7);var root=mirror.above(2);lens(l,root,false,Direction.SOUTH);lens(l,mirror,true,Direction.SOUTH);var field=field(l,center);
  var origin=new BlockPos(0,2,-50);force(dest,origin);l.setDayTime(6000);
  h.runAfterDelay(80,()->{
   h.assertTrue(field.isExcited(),"Horizontal ray reaches sphere surface without hitting centre marker");
   var ray=CollapseLight.rays(dest).stream().filter(r->r.direction()==Direction.SOUTH).findFirst().orElseThrow();
   h.assertTrue(ray.origin().equals(origin)&&ray.brightness()==9,"Southward incoming ray emerges north at -50 and retains nine");
   h.assertTrue(CollapseLight.at(dest,origin.south(2),null)==0,"Horizontal approach remains dark before origin");
   l.setBlock(mirror.south(2),Blocks.STONE.defaultBlockState(),3);
  });
  h.runAfterDelay(110,()->{
   h.assertTrue(!field.isExcited()&&CollapseLight.rays(dest).stream().noneMatch(r->r.direction()==Direction.SOUTH),"Obstruction before shell blocks horizontal excitation without affecting other directions");
   l.removeBlock(mirror.south(2),false);
  });
  h.runAfterDelay(145,()->{h.assertTrue(field.isExcited(),"Horizontal light restored after obstruction removed");l.setDayTime(18000);});
  h.runAfterDelay(175,()->{h.assertTrue(!field.isExcited()&&CollapseLight.rays(dest).isEmpty(),"Night clears all external daylight supplies");l.setDayTime(6000);});
  h.runAfterDelay(215,()->{h.assertTrue(field.isExcited(),"Day resumes continuous illumination");for(var p:new BlockPos[]{center,mirror,mirror.east(),root,root.east()})l.removeBlock(p,false);h.succeed();});
 }
 @GameTest(template="empty",timeoutTicks=110,batch="collapse")
 public static void ordinaryLightsAreDarkAndOverworldUnchanged(GameTestHelper h){
  var l=realm(h);var p=new BlockPos(30,30,30);force(l,p);
  l.setBlock(p,Blocks.GLOWSTONE.defaultBlockState(),3);l.setBlock(p.east(4),Blocks.SEA_LANTERN.defaultBlockState(),3);l.setBlock(p.west(4),Blocks.LAVA.defaultBlockState(),3);
  h.setBlock(2,2,2,Blocks.GLOWSTONE);
  h.runAfterDelay(80,()->{
   for(var q:new BlockPos[]{p,p.east(),p.east(4),p.west(4)})h.assertTrue(l.getBrightness(LightLayer.BLOCK,q)==0&&l.getBrightness(LightLayer.SKY,q)==0,"Ordinary light stays zero "+q);
   h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,h.absolutePos(new BlockPos(2,2,2)))==15,"Other dimension glowstone unchanged");
   l.removeBlock(p,false);l.removeBlock(p.east(4),false);l.removeBlock(p.west(4),false);h.succeed();
  });
 }
 @GameTest(template="empty",batch="collapse")
 public static void cubeAllowsCornersAndRejectsAllAxesIncludingDirectChunkWrites(GameTestHelper h){
  var l=realm(h);for(int x:new int[]{-100,100})for(int y:new int[]{-100,100})for(int z:new int[]{-100,100}){
   var p=new BlockPos(x,y,z);h.assertTrue(l.setBlock(p,Blocks.STONE.defaultBlockState(),3),"Inclusive cube corner allowed "+p);l.removeBlock(p,false);
  }
  for(var d:Direction.values()){
   var p=BlockPos.ZERO.relative(d,101);h.assertTrue(!l.setBlock(p,Blocks.STONE.defaultBlockState(),3)&&l.isEmptyBlock(p),"Normal placement outside rejected "+d);
   h.assertTrue(l.getChunkAt(p).setBlockState(p,Blocks.STONE.defaultBlockState(),false)==null&&l.isEmptyBlock(p),"Direct chunk mutation outside rejected");
  }
  h.setBlock(1,1,1,Blocks.STONE);h.assertTrue(h.getBlockState(new BlockPos(1,1,1)).is(Blocks.STONE),"Other worlds build normally");h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=110,batch="collapse")
 public static void actualAeBatteryFeCapabilityAndGridCannotTransfer(GameTestHelper h){
  var l=realm(h);var p=new BlockPos(-30,20,-30);force(l,p);l.setBlock(p,AEBlocks.ENERGY_CELL.block().defaultBlockState(),3);
  var battery=(appeng.blockentity.networking.EnergyCellBlockEntity)l.getBlockEntity(p);
  h.assertTrue(battery.extractAEPower(10,Actionable.MODULATE,PowerMultiplier.ONE)==0,"Local AE battery extraction blocked");
  h.assertTrue(battery.injectAEPower(10,Actionable.MODULATE)==10&&battery.getAECurrentPower()==0,"AE injection returns full remainder, stored data preserved");
  var acceptor=p.north();l.setBlock(acceptor,AEBlocks.ENERGY_ACCEPTOR.block().defaultBlockState(),3);
  var fe=l.getCapability(Capabilities.EnergyStorage.BLOCK,acceptor,Direction.UP);
  h.assertTrue(fe!=null&&fe.receiveEnergy(100,false)==0&&fe.extractEnergy(100,false)==0,"Actual FE capability cannot transfer");
  l.setBlock(p.east(),AEBlocks.DRIVE.block().defaultBlockState(),3);
  var drive=(appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(p.east());
  h.runAfterDelay(70,()->{
   var grid=drive.getMainNode().getGrid();h.assertTrue(grid!=null,"AE nodes and network still exist");
   h.assertTrue(grid.getEnergyService().extractAEPower(10,Actionable.SIMULATE,PowerMultiplier.ONE)==0&&grid.getEnergyService().injectPower(10,Actionable.MODULATE)==10,"Grid simulation and execution refuse power");
   h.assertTrue(!drive.getMainNode().getNode().meetsChannelRequirements(),"Field has no channels without a lit optical fiber network");
   l.removeBlock(p.east(),false);l.removeBlock(acceptor,false);l.removeBlock(p,false);h.succeed();
  });
 }
 @GameTest(template="empty",batch="collapse")
 public static void energyDecoratorsDoNotTouchInventoryAndKeepExactLongAmounts(GameTestHelper h){
  var cap=BlockCapability.createVoid(net.minecraft.resources.ResourceLocation.parse("ae2ts:test_energy"),LongEnergy.class);
  LongEnergy raw=(slot,amount)->0;var wrapped=(LongEnergy)CollapseRules.protect(cap,raw,()->true);
  h.assertTrue(wrapped.insertEnergy(2,Long.MAX_VALUE)==Long.MAX_VALUE,"Long insert returns full unaccepted amount, never slot index or double rounded amount");
  var item=new ItemStack(Items.STICK);var owner=GameTestPlayers.create(h);CollapseRules.owner(item,owner);
  h.assertTrue(!CollapseRules.itemBlocked(item),"Outside item owner unblocked");
  owner.teleportTo(realm(h),0,20,20,0,0);h.assertTrue(CollapseRules.itemBlocked(item),"Cached tool owner follows dimension");
  owner.teleportTo(h.getLevel(),0,200,0,0,0);h.assertTrue(!CollapseRules.itemBlocked(item),"Tool transfer restored after leaving");h.getLevel().getServer().getPlayerList().remove(owner);h.succeed();
 }
 public interface LongEnergy {long insertEnergy(int slot,long amount);}
 @GameTest(template="empty",batch="collapse")
 public static void allDirectionsMapToSameSideWithoutChangingVector(GameTestHelper h){
  for(var d:Direction.values()){
   var ray=new CollapseLight.Ray(d,8,-1);h.assertTrue(ray.origin().equals((d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d.getOpposite(),50)),"Incoming side coordinate "+d);
   h.assertTrue(CollapseLight.intersection(Vec3.atLowerCornerOf(d.getOpposite().getNormal()).scale(8),d,Vec3.ZERO,3.5)==4.5,"Real ray sphere intersection "+d);
  }
  h.assertTrue(CollapseLight.intersection(new Vec3(8,8,8),Direction.DOWN,Vec3.ZERO,3.5)<0,"Off-axis miss does not excite");h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=150,batch="originLight")
 public static void sixDirectionsApproachDarkOriginFifteenAndBlocked(GameTestHelper h){
  var l=realm(h);force(l,BlockPos.ZERO);
  for(var d:Direction.values())for(int i=-50;i<=16;i++)l.removeBlock((d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,i),false);
  for(var d:Direction.values()){
   for(int i=-50;i<=16;i++)l.removeBlock((d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,i),false);
   var ray=new CollapseLight.Ray(d,3,-1);CollapseLight.clientRays(l,java.util.List.of(ray));
   for(int i=1;i<=50;i++)h.assertTrue(CollapseLight.at(l,(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d.getOpposite(),i),null)==0,"Approach never emits light "+d+" at "+i);
   h.assertTrue(CollapseLight.at(l,ray.focus(),null)==15,"Origin starts at fifteen regardless of external attenuation "+d);
   h.assertTrue(CollapseLight.at(l,(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,14),null)==1&&CollapseLight.at(l,(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,15),null)==0,"Fifteen-cell illumination boundary "+d);
   var obstacle=(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d.getOpposite(),20);l.setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
   h.assertTrue(CollapseLight.at(l,ray.focus(),null)==0,"Approach obstruction stops origin illumination "+d);l.removeBlock(obstacle,false);
   var after=(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,4);l.setBlock(after,Blocks.STONE.defaultBlockState(),3);
   h.assertTrue(CollapseLight.at(l,(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,3),null)==12&&CollapseLight.at(l,(d.getAxis().isHorizontal()?BlockPos.ZERO.above(2):BlockPos.ZERO).relative(d,5),null)==0,"Post-origin obstacle preserves nearer light only "+d);l.removeBlock(after,false);
  }
  CollapseLight.clientRays(l,java.util.List.of());h.assertTrue(CollapseLight.at(l,BlockPos.ZERO,null)==0,"Source loss leaves no origin light");h.succeed();
 }

}
