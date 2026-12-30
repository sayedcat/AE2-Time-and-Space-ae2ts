package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class ShimmeringStrengthGameTests {
    @GameTest(template="empty",timeoutTicks=80)
    public static void sourceSixteenDistanceRelayAndRemoval(GameTestHelper h){
        var l=h.getLevel();l.setDayTime(6000);
        var p=h.absolutePos(new BlockPos(4,40,4));
        for(int d=-5;d<=18;d++)l.setBlock(p.below(d),Blocks.AIR.defaultBlockState(),3);
        mount(h,p);mount(h,p.below(7));
        h.assertTrue(LensBeam.emitted(l,p,Direction.DOWN)==16,"First lens strength is 16");
        h.assertTrue(LensBeam.emitted(l,p.below(7),Direction.DOWN)==9,"Relay preserves seven-cell loss");
        for(int d=1;d<=16;d++)if(d!=7)
            h.assertTrue(LensBeam.lightAt(l,p.below(d))==Math.max(0,16-d),"Natural attenuation at "+d);
        h.runAfterDelay(10,()->{
            var be=(LensBlockEntity)l.getBlockEntity(p);
            h.assertTrue(be.power(Direction.DOWN)==16&&be.brightness()==15,"Strength separate from vanilla brightness");
            var data=be.saveWithoutMetadata(l.registryAccess());be.loadWithComponents(data,l.registryAccess());
            h.assertTrue(be.power(Direction.DOWN)==16,"Saved strength retains 16");
            l.setBlock(p.below(11),Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(LensBeam.lightAt(l,p.below(12))==0,"Obstacle blocks propagation");
            l.removeBlock(p.below(11),false);l.setBlock(p,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(LensBeam.emitted(l,p.below(7),Direction.DOWN)==0,"Relay cannot self-power");
            h.succeed();
        });
    }
    private static void mount(GameTestHelper h,BlockPos p){
        var l=h.getLevel();
        l.setBlock(p.east(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p.west(),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p,LensRegistration.LENS.get().defaultBlockState(),3);
    }
}
