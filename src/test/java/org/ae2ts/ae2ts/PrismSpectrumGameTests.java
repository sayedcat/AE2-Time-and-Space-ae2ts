package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class PrismSpectrumGameTests {
 @GameTest(template="empty",timeoutTicks=20)
 public static void enlargedPrismMatchesAllFourOrientations(GameTestHelper h){
  var center=new net.minecraft.world.phys.Vec3(.5,0,.5);
  for(var dir:Direction.Plane.HORIZONTAL){
   var state=Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,dir);
   var shape=state.getShape(h.getLevel(),BlockPos.ZERO);
   var box=new net.minecraft.world.phys.AABB(1/16d,0,1/16d,15/16d,15/16d,15/16d);
   h.assertTrue(shape.bounds().equals(box)&&state.getCollisionShape(h.getLevel(),BlockPos.ZERO).bounds().equals(box),
       "Selection and collision match the enlarged prism for "+dir);
   var axis=net.minecraft.world.phys.Vec3.atLowerCornerOf(dir.getNormal());
   var across=net.minecraft.world.phys.Vec3.atLowerCornerOf(dir.getClockWise().getNormal());
   var low=center.add(across.scale(.39)).add(0,.04,0);
   var high=center.add(across.scale(.39)).add(0,.8,0);
   var tip=center.add(0,.91,0);
   h.assertTrue(shape.clip(low.subtract(axis),low.add(axis),BlockPos.ZERO)!=null
       &&shape.clip(tip.subtract(axis),tip.add(axis),BlockPos.ZERO)!=null,"Wider foot and higher tip can be selected for "+dir);
   h.assertTrue(shape.clip(high.subtract(axis),high.add(axis),BlockPos.ZERO)==null,"Empty space beside the ridge is clear for "+dir);
  }
  h.succeed();
 }
 @GameTest(template="empty",timeoutTicks=50)
 public static void fiveRowsInheritedPowerObstaclesAndReflection(GameTestHelper h){
  var l=h.getLevel();l.setDayTime(6000);var p=h.absolutePos(new BlockPos(7,35,7));
  for(int x=-4;x<=20;x++)for(int y=-4;y<=8;y++)l.setBlock(p.offset(x,y,0),Blocks.AIR.defaultBlockState(),3);
  l.setBlock(p,Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,Direction.EAST),3);
  var mirror=p.west(3);var source=mirror.above(3);
  for(var at:new BlockPos[]{mirror,source}){
   l.setBlock(at.north(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
   l.setBlock(at.south(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  }
  l.setBlock(source,LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,Direction.Axis.Z),3);
  l.setBlock(mirror,LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.FACING,Direction.EAST).setValue(GravitationalLensBlock.AXIS,Direction.Axis.Z),3);
  var input=PrismSpectrum.input(l,p);h.assertTrue(input!=null&&input.strength()==13,"Inherits previous lens block strength, input="+input+", source="+LensBeam.emitted(l,source,Direction.DOWN)+", mirror="+LensBeam.emitted(l,mirror,Direction.EAST)+", survives="+l.getBlockState(source).canSurvive(l,source));
  var paths=PrismSpectrum.trace(l,p);h.assertTrue(paths.stream().map(PrismSpectrum.Segment::color).distinct().count()==5,"Five colors");
  for(int c=0;c<5;c++){
   final int color=c;var lane=p.east(2).above(2-c);
   h.assertTrue(paths.stream().anyMatch(s->s.color()==color&&s.to().equals(net.minecraft.world.phys.Vec3.atCenterOf(lane))),"Separate color row");
   h.assertTrue(l.getBlockState(lane).isAir(),"Spectrum does not place illumination markers");
  }
  var hit=p.east(5).above(2);l.setBlock(hit,Blocks.STONE.defaultBlockState(),3);
  var blocked=PrismSpectrum.trace(l,p);h.assertTrue(blocked.stream().noneMatch(s->s.color()==0&&s.to().x>hit.getX()+.5),"Obstacle stops red only");
  h.assertTrue(blocked.stream().anyMatch(s->s.color()==2&&s.to().x>hit.getX()+1),"Other row continues");
  var turn=p.east(5);l.setBlock(turn.north(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);l.setBlock(turn.south(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
  l.setBlock(turn,LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.FACING,Direction.EAST).setValue(GravitationalLensBlock.AXIS,Direction.Axis.Z),3);
  var reflected=PrismSpectrum.trace(l,p);h.assertTrue(reflected.stream().anyMatch(s->s.color()==2&&s.to().y<turn.getY()),"Mirror reflects green downward");
  h.assertTrue(LensBeam.emitted(l,turn,Direction.DOWN)==0,"Colored light cannot generate white light");
  l.setBlock(turn,Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState().setValue(PhotosensitivePortBlock.FACING,Direction.WEST),3);
  SpectrumNetwork.add(l,p);SpectrumNetwork.add(l,turn);
  SpectrumNetwork.recalculate(l);
  h.assertTrue(l.getBlockEntity(turn) instanceof PhotosensitivePortEntity port&&!port.beams().isEmpty()&&port.beams().getFirst().color()==2,"Real prism reaches port and emits from back");
  var laserPos=turn.east();l.setBlock(laserPos,Ae2ts.LASER_EMITTER.get().defaultBlockState().setValue(LaserEmitterBlock.FACING,Direction.EAST),3);
  SpectrumNetwork.add(l,laserPos);SpectrumNetwork.recalculate(l);
  var laser=(LaserReceiverEntity)l.getBlockEntity(laserPos);
  h.assertTrue(laser.received()!=null&&laser.received().color()==2,"Adjacent back port supplies green to laser base");
  var portPower=PrismSpectrum.hits(l,PrismSpectrum.trace(l,p)).stream().filter(receivedHit->receivedHit.port().equals(turn)).findFirst().orElseThrow().strength();
  h.assertTrue(laser.received().strength()==portPower-1,"Receiver stores strength at laser cell");
  h.assertTrue(laser.beams().isEmpty(),"Laser terminates incoming beam");
  for(var d:Direction.values()){
   var s=Ae2ts.LASER_EMITTER.get().defaultBlockState().setValue(LaserEmitterBlock.FACING,d);
   h.assertTrue(PrismSpectrum.accepts(s,d.getOpposite())&&!PrismSpectrum.accepts(s,d),"Only base face receives for "+d);
  }
  l.setBlock(mirror,Blocks.STONE.defaultBlockState(),3);h.assertTrue(PrismSpectrum.trace(l,p).isEmpty(),"Source removal stops all five");
  SpectrumNetwork.recalculate(l);
  h.assertTrue(((PhotosensitivePortEntity)l.getBlockEntity(turn)).beams().isEmpty(),"No stored output after source removal");
  h.assertTrue(laser.received()==null,"Source removal clears received laser data");
  h.succeed();
 }
}



