package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShimmeringLensGameTests {
    private static int location;
    private static BlockPos root(GameTestHelper h){h.getLevel().setDayTime(6000);return h.absolutePos(new BlockPos(2000+(location++)*256,100,2));}
    private static void mount(GameTestHelper h,BlockPos p,boolean shimmer,Direction facing){
        var axis=facing.getAxis()==Direction.Axis.X?Direction.Axis.Z:Direction.Axis.X;
        var d=Direction.get(Direction.AxisDirection.POSITIVE,axis);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)h.getLevel().setChunkForced((p.getX()>>4)+x,(p.getZ()>>4)+z,true);
        h.getLevel().setBlock(p.relative(d),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        h.getLevel().setBlock(p.relative(d.getOpposite()),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        var b=shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get();
        h.getLevel().setBlock(p,b.defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.AXIS,axis).setValue(GravitationalLensBlock.FACING,facing),3);
    }
    private static LensBlockEntity be(GameTestHelper h,BlockPos p){return (LensBlockEntity)h.getLevel().getBlockEntity(p);}
    private static void lit(GameTestHelper h,BlockPos p,int n){var s=h.getLevel().getBlockState(p);h.assertTrue(s.is(LensRegistration.LIGHT.get())&&s.getValue(GravitationalLensBlock.LIGHT)==n,"Horizontal light "+p+" expected "+n+", got "+s);}
    @GameTest(template="empty",timeoutTicks=200)
    public static void downwardTurnsHorizontalInAllFourDirections(GameTestHelper h){
        var p=root(h);int i=0;
        for(var d:Direction.Plane.HORIZONTAL){var q=p.east(i++*48);mount(h,q,false,d);mount(h,q.below(3),true,d);}
        h.runAfterDelay(76,()->h.succeedWhen(()->{
            int j=0;for(var d:Direction.Plane.HORIZONTAL){var q=p.east(j++*48);var s=q.below(3);
                h.assertTrue(be(h,q).length()==3&&be(h,q).relay(),"Gravity beam ends on tilted receiver "+d+" got brightness="+be(h,q).brightness()+" length="+be(h,q).length());
                h.assertTrue(be(h,s).brightness()==13&&be(h,s).length()==12,"Redirect retains remaining 13 for "+d);
                lit(h,s.relative(d),12);lit(h,s.relative(d,12),1);
                h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,s.relative(d,2))>=10,"Real horizontal block illumination");
                h.assertTrue(h.getLevel().getBlockState(s.below()).isAir(),"No downward beam after redirect");
                h.assertTrue(h.getLevel().getBlockState(s.relative(d,13)).isAir(),"Reflected beam ends at zero strength");
            }
        }));
    }
    @GameTest(template="empty",timeoutTicks=200)
    public static void horizontalReflectionFollowsPlaneAndAttenuates(GameTestHelper h){
        var p=root(h);mount(h,p,false,Direction.SOUTH);var a=p.below(3);mount(h,a,true,Direction.SOUTH);var b=a.south(8);mount(h,b,true,Direction.SOUTH);
        h.runAfterDelay(76,()->{
            h.assertTrue(be(h,b).brightness()==5,"Horizontal eight-block relay retains five, got "+be(h,b).brightness()+" input="+be(h,a).brightness());h.assertTrue(be(h,b).power(Direction.DOWN)==5&&be(h,b).length(Direction.DOWN)==4,"Same tilted plane reflects horizontal ray downwards");lit(h,b.below(4),1);
            h.assertTrue(h.getLevel().getBlockState(b.below(5)).isAir(),"Total route reaches zero at sixteen");
            var s=h.getLevel().getBlockState(b);h.getLevel().setBlock(b,s.setValue(GravitationalLensBlock.FACING,Direction.NORTH),3);
        });
        h.runAfterDelay(92,()->{h.assertTrue(be(h,b).power(Direction.UP)==5&&be(h,b).power(Direction.DOWN)==0,"Opposite tilted plane reflects horizontal ray upwards");lit(h,b.above(4),1);h.assertTrue(h.getLevel().getBlockState(b.below()).isAir(),"Old downward output clears after plane changes");h.assertTrue(h.getLevel().getBlockState(b.south()).isAir(),"Previous output clears");h.succeed();});
    }
    @GameTest(template="empty",timeoutTicks=220)
    public static void obstructionAndRemovalClearHorizontalLight(GameTestHelper h){
        var p=root(h);mount(h,p,false,Direction.SOUTH);var a=p.below(2);mount(h,a,true,Direction.SOUTH);var b=a.south(6);mount(h,b,true,Direction.SOUTH);
        h.runAfterDelay(76,()->{lit(h,a.south(),13);h.getLevel().setBlock(a.south(3),Blocks.STONE.defaultBlockState(),3);});
        h.runAfterDelay(92,()->{
            h.assertTrue(be(h,b).brightness()==0,"Block switches off horizontal relay");h.assertTrue(h.getLevel().getBlockState(a.south(4)).isAir(),"Light past obstruction removed");
            h.getLevel().removeBlock(a.south(3),false);
        });
        h.runAfterDelay(108,()->{lit(h,b.below(),7);h.getLevel().removeBlock(a.east(),false);});
        h.runAfterDelay(124,()->{
            h.assertTrue(!LensBeam.lens(h.getLevel().getBlockState(a))&&h.getLevel().getBlockState(a.west()).is(ShimmeringSupportRegistration.BLOCK.get()),"Partner removal clears lens and preserves other post");
            h.assertTrue(be(h,b).brightness()==0,"Removed tilted mirror cannot feed relay");h.assertTrue(h.getLevel().getBlockState(b.south()).isAir(),"No orphan horizontal lights");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=150)
    public static void exposedMirrorAndUnpoweredLoopCannotGenerateLight(GameTestHelper h){
        var p=root(h);mount(h,p,true,Direction.SOUTH);mount(h,p.south(5),true,Direction.NORTH);
        h.runAfterDelay(76,()->{
            h.assertTrue(be(h,p).brightness()==0&&be(h,p.south(5)).brightness()==0,"Sun alone and facing loop are not a source");
            var q=new BlockPos(20_000_000,100,20_000_000);h.assertTrue(LensBeam.lightAt(h.getLevel(),q)==0&&!h.getLevel().hasChunkAt(q),"Horizontal query never loads absent chunks");h.succeed();
        });
    }
    @GameTest(template="empty",batch="shimmerNight",timeoutTicks=180)
    public static void nightStopsBothDirections(GameTestHelper h){
        var p=root(h);mount(h,p,false,Direction.SOUTH);var a=p.below(2);mount(h,a,true,Direction.SOUTH);
        h.runAfterDelay(76,()->{lit(h,a.south(),13);h.getLevel().setDayTime(18000);});
        h.runAfterDelay(92,()->h.succeedWhen(()->{h.assertTrue(be(h,p).brightness()==0&&be(h,a).brightness()==0,"Night clears source and redirected beam");h.assertTrue(h.getLevel().getBlockState(a.south(2)).isAir(),"No horizontal light source remains at night");h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,a.south(2))==0,"No real horizontal night light");h.getLevel().setDayTime(6000);}));
    }
    @GameTest(template="empty")
    public static void specularLawAllFacingsAndObliqueAngles(GameTestHelper h){
        for(var facing:Direction.Plane.HORIZONTAL){
            var s=LensRegistration.SHIMMERING.get().defaultBlockState().setValue(GravitationalLensBlock.FACING,facing);
            var normal=LensBeam.normal(s);
            h.assertTrue(LensBeam.redirect(s,Direction.DOWN)==facing,"Down ray reflects to front "+facing);
            h.assertTrue(LensBeam.redirect(s,facing)==Direction.DOWN,"Same facing horizontal ray turns down "+facing);
            h.assertTrue(LensBeam.redirect(s,facing.getOpposite())==Direction.UP,"Opposite horizontal ray turns up "+facing);
            h.assertTrue(LensBeam.redirect(s,Direction.UP)==facing.getOpposite(),"Bottom incident ray reverses optical path "+facing);
            h.assertTrue(LensBeam.redirect(s,facing.getClockWise())==null,"Parallel-to-plane ray cannot energize mirror "+facing);
            for(var incident:new Vec3[]{new Vec3(0,-1,0),new Vec3(.23,-.81,.41).normalize(),new Vec3(-.48,.2,.85).normalize()}){
                var reflected=LensBeam.reflect(incident,normal);
                h.assertTrue(Math.abs(incident.length()-reflected.length())<1e-10,"Reflection preserves direction-vector magnitude");
                h.assertTrue(Math.abs(incident.dot(normal)+reflected.dot(normal))<1e-10,"Incidence and reflection have equal angle to normal");
                h.assertTrue(incident.subtract(normal.scale(incident.dot(normal))).distanceTo(reflected.subtract(normal.scale(reflected.dot(normal))))<1e-10,"Tangential component unchanged");
                h.assertTrue(LensBeam.reflect(reflected,normal).distanceTo(incident)<1e-10,"Specular path reversible");
            }
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=220)
    public static void fourFacingHorizontalReflectionsAndNbt(GameTestHelper h){
        var p=root(h);int index=0;
        for(var d:Direction.Plane.HORIZONTAL){var q=p.east(index++*48);mount(h,q,false,d);mount(h,q.below(2),true,d);mount(h,q.below(2).relative(d,4),true,d);}
        h.runAfterDelay(76,()->{
            int i=0;for(var d:Direction.Plane.HORIZONTAL){var q=p.east(i++*48).below(2).relative(d,4);var mirror=be(h,q);
                h.assertTrue(mirror.power(Direction.DOWN)==10&&mirror.length(Direction.DOWN)==9&&mirror.power(d)==0,"Second mirror reflects downwards in "+d);
                lit(h,q.below(3),7);h.assertTrue(h.getLevel().getBlockState(q.relative(d)).isAir(),"No straight-through ghost beam "+d);
                var copy=new LensBlockEntity(q,mirror.getBlockState());copy.loadWithComponents(mirror.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
                h.assertTrue(copy.power(Direction.DOWN)==10&&copy.length(Direction.DOWN)==9,"Directional optical state survives NBT");
                h.getLevel().setBlock(q,mirror.getBlockState().setValue(GravitationalLensBlock.FACING,d.getOpposite()),3);
            }
        });
        h.runAfterDelay(100,()->{
            int i=0;for(var d:Direction.Plane.HORIZONTAL){var q=p.east(i++*48).below(2).relative(d,4);
                h.assertTrue(be(h,q).power(Direction.UP)==10&&be(h,q).power(Direction.DOWN)==0,"Rotated mirror switches reflected branch "+d);lit(h,q.above(3),7);
                h.assertTrue(h.getLevel().getBlockState(q.below(3)).isAir(),"Rotated mirror cleans former downward branch "+d);
                h.getLevel().removeBlock(q,false);
            }
        });
        h.runAfterDelay(120,()->{int i=0;for(var d:Direction.Plane.HORIZONTAL){var q=p.east(i++*48).below(2).relative(d,4);h.assertTrue(h.getLevel().getBlockState(q.above(3)).isAir(),"Removed mirror cleans upward light "+d);}h.succeed();});
    }

}
