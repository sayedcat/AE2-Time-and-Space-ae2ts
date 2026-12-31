package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts_molecular")
@PrefixGameTestTemplate(false)
public final class OpticalTransferGameTests {
    private static void lens(ServerLevel level, BlockPos pos, Direction out) {
        var axis = out.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        var post = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        for (int sign : new int[]{-1,1})
            level.setBlock(pos.relative(post,sign), ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(), 3);
        var state = out == Direction.DOWN ? LensRegistration.LENS.get().defaultBlockState()
                : LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.FACING,out);
        level.setBlock(pos,state.setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.AXIS,axis),3);
    }

    private static BlockPos setup(GameTestHelper h, int y) {
        var l=h.getLevel();
        l.setDayTime(6000);
        l.updateSkyBrightness();
        var prism=h.absolutePos(new BlockPos(6,y,6));
        for (int x=-8;x<=24;x+=4) l.getChunkAt(prism.east(x));
        lens(l,prism.west(3).above(3),Direction.DOWN);
        lens(l,prism.west(3),Direction.EAST);
        l.setBlock(prism,Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,Direction.EAST),3);
        SpectrumNetwork.add(l,prism);
        return prism;
    }

    private static LaserReceiverEntity laser(ServerLevel level, BlockPos p, Direction propagation) {
        level.setBlock(p,Ae2ts.LASER_EMITTER.get().defaultBlockState().setValue(LaserEmitterBlock.FACING,propagation),3);
        SpectrumNetwork.add(level,p);
        return (LaserReceiverEntity)level.getBlockEntity(p);
    }

    @GameTest(template="empty",batch="opticalLaneStart",timeoutTicks=60)
    public static void firstLaneCellReflectsEachBand(GameTestHelper h) {
        var l=h.getLevel();
        var prism=setup(h,152);
        for (int color=0;color<5;color++) {
            var lane=prism.east(2).above(2-color);
            lens(l,lane,Direction.EAST);
            var receiver=laser(l,lane.below(2),Direction.DOWN);
            SpectrumNetwork.refresh(l);
            int strength=13-(color==1||color==3?3:2)-2;
            h.assertTrue(new SpectrumNetwork.Combined(color,strength).equals(receiver.received()),
                    "Lane start should reflect band "+color+" down with strength "+strength+", got "+receiver.received());
            h.assertTrue(LensBeam.emitted(l,lane,Direction.DOWN)==0,"Frequency light must not create white power");
            l.removeBlock(lane,false);
            l.removeBlock(lane.below(2),false);
        }
        h.succeed();
    }

    @GameTest(template="empty",batch="opticalLaneReceiver",timeoutTicks=60)
    public static void receiverAtLaneAndNoZeroPowerHit(GameTestHelper h) {
        var l=h.getLevel();
        var prism=setup(h,164);
        var lane=prism.east(2).above();
        var receiver=laser(l,lane,Direction.EAST);
        SpectrumNetwork.refresh(l);
        h.assertTrue(new SpectrumNetwork.Combined(1,10).equals(receiver.received()),"Yellow reaches its first parallel cell");
        var green=prism.east(2);
        laser(l,green,Direction.EAST);
        var beams=PrismSpectrum.trace(l,prism,new PrismSpectrum.Input(Direction.EAST,2));
        h.assertTrue(PrismSpectrum.hits(l,beams).isEmpty(),"A zero-strength endpoint must never be revived as a hit");
        h.succeed();
    }

    @GameTest(template="empty",batch="opticalTransfer",timeoutTicks=80)
    public static void whiteAndFrequencyThroughMultipleLenses(GameTestHelper h) {
        var l=h.getLevel();
        var prism=setup(h,193);
        var port=prism.east(4);
        var first=port.east(2);
        var relay=first.below(2);
        var target=relay.below(2);
        var state=Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState().setValue(PhotosensitivePortBlock.FACING,Direction.WEST);
        l.setBlock(port,state,3);
        SpectrumNetwork.add(l,port);
        lens(l,first,Direction.EAST);
        lens(l,relay,Direction.DOWN);
        var receiver=laser(l,target,Direction.DOWN);
        SpectrumNetwork.refresh(l);
        h.assertTrue(new SpectrumNetwork.Combined(2,3).equals(receiver.received()),"Green via port, mirror and gravity lens");
        var turn=l.getBlockState(first);
        l.getChunkAt(first).setBlockState(first,turn.setValue(GravitationalLensBlock.FACING,Direction.WEST),false);
        SpectrumNetwork.refresh(l);
        h.assertTrue(receiver.received()==null,"Same-tick rotation cuts off the old direction");
        l.setBlock(first,turn,3);
        SpectrumNetwork.refresh(l);
        h.assertTrue(new SpectrumNetwork.Combined(2,3).equals(receiver.received()),"Restoring the mirror restores green");
        l.setDayTime(18000);
        l.updateSkyBrightness();
        SpectrumNetwork.refresh(l);
        h.assertTrue(receiver.received()==null,"Night clears a cached frequency path");
        l.setDayTime(6000);
        l.updateSkyBrightness();
        SpectrumNetwork.refresh(l);
        h.assertTrue(new SpectrumNetwork.Combined(2,3).equals(receiver.received()),"Daylight restores green");
        l.setBlock(first.below(),Blocks.GLASS.defaultBlockState(),3);
        SpectrumNetwork.refresh(l);
        h.assertTrue(receiver.received()==null,"Glass blocks before the relay");
        l.removeBlock(first.below(),false);
        l.removeBlock(prism,false);
        SpectrumNetwork.refresh(l);
        h.assertTrue(receiver.received()==null,"White expires at exactly 16 steps");
        var hitList=LensBeam.receiverWhiteHits(l,port);
        for (int i=0;i<100;i++) SpectrumNetwork.refresh(l);
        h.assertTrue(hitList.size()==1 && hitList.getFirst().strength()==6 && hitList==LensBeam.receiverWhiteHits(l,port),
                "Stable frame reuses the white input after removing the prism");
        l.setBlock(port,state.setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.OUTPUT),3);
        SpectrumNetwork.refresh(l);
        h.assertTrue(((PhotosensitivePortEntity)l.getBlockEntity(port)).received()==null,"Item mode loses optical input");
        l.removeBlock(port,false);
        h.assertTrue(LensBeam.emitted(l,relay,Direction.DOWN)==2,"White passes through the same two lenses at real distance");
        h.assertTrue(LensBeam.receiverStrength(l,target)==0,"Zero white strength never reaches the receiver");
        h.succeed();
    }

    @GameTest(template="empty",batch="opticalCrossing",timeoutTicks=100)
    public static void crossingWhiteBeamsPreserveWeakerPath(GameTestHelper h) {
        var l=h.getLevel();
        l.setDayTime(6000);
        l.updateSkyBrightness();
        var point=h.absolutePos(new BlockPos(8,126,8));
        var upper=point.above(5);
        var mirror=point.west(2);
        var source=mirror.above(2);
        lens(l,upper,Direction.DOWN);
        lens(l,source,Direction.DOWN);
        lens(l,mirror,Direction.EAST);
        h.runAfterDelay(12,()->{
            h.assertTrue(LensBeam.lightAt(l,point)==12,"Stronger horizontal light wins at crossing");
            l.setBlock(source.above(),Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(LensBeam.lightAt(l,point)==11,"Unrelated beam survives loss of stronger source");
        });
        h.runAfterDelay(23,()->{
            var state=l.getBlockState(point);
            h.assertTrue(state.is(LensRegistration.LIGHT.get()) && state.getValue(GravitationalLensBlock.LIGHT)==11,
                    "Real light matches weaker beam after cleanup");
            l.removeBlock(upper,false);
            h.assertTrue(LensBeam.lightAt(l,point)==0,"No source left");
        });
        h.runAfterDelay(34,()->{
            h.assertTrue(l.getBlockState(point).isAir(),"No residual marker at crossing");
            h.succeed();
        });
    }

    @GameTest(template="empty",batch="opticalLegacy",timeoutTicks=80)
    public static void legacySecondColumnPrismAndObstruction(GameTestHelper h) {
        var l=h.getLevel();
        l.setDayTime(6000);
        l.updateSkyBrightness();
        var mirror=h.absolutePos(new BlockPos(6,206,6));
        var prism=mirror.east(3).south();
        for (var p:new BlockPos[]{mirror,mirror.above(3)}) {
            l.setBlock(p.south(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
            var block=p.equals(mirror) ? LensRegistration.SHIMMERING.get() : LensRegistration.LENS.get();
            l.setBlock(p,block.defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,true)
                    .setValue(GravitationalLensBlock.AXIS,Direction.Axis.Z).setValue(GravitationalLensBlock.FACING,Direction.EAST),3);
        }
        l.setBlock(prism,Ae2ts.TRIANGULAR_PRISM.get().defaultBlockState().setValue(TriangularPrismBlock.FACING,Direction.EAST),3);
        var expected=new PrismSpectrum.Input(Direction.EAST,13);
        h.assertTrue(expected.equals(PrismSpectrum.input(l,prism)),"Prism accepts the second half of a legacy beam");
        for (var obstacle:new BlockPos[]{mirror.east(),mirror.east().south()}) {
            l.setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(PrismSpectrum.input(l,prism)==null,"Either column can obstruct the beam");
            l.removeBlock(obstacle,false);
            h.assertTrue(expected.equals(PrismSpectrum.input(l,prism)),"Both columns clear again");
        }
        var far=new BlockPos(20_000_000,120,20_000_000);
        h.assertTrue(!l.hasChunkAt(far) && PrismSpectrum.input(l,far)==null
                && PrismSpectrum.ray(l,far,Direction.NORTH,1,30).beams().isEmpty()
                && !l.hasChunkAt(far),"Prisms and frequency rays do not load chunks");
        h.succeed();
    }
}
