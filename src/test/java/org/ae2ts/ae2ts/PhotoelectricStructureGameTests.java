package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class PhotoelectricStructureGameTests {
    @GameTest(template="empty",timeoutTicks=40)
    public static void fourDirectionsShellAndInterior(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(8,6,8));
        var counts=PhotoelectricStructure.materials();
        h.assertTrue(counts.get(ConstraintCubeRegistration.TIME.get())==68&&counts.get(PolishedCrystalRegistration.GLASS_BLOCK.get())==149&&counts.get(Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get())==1,"Exact approved materials");
        for(var facing:Direction.Plane.HORIZONTAL) {
            for(int x=-3;x<=3;x++)for(int y=-3;y<=3;y++)for(int d=0;d<=6;d++)level.setBlock(PhotoelectricStructure.position(origin,facing,x,y,d),Blocks.AIR.defaultBlockState(),3);
            for(var c:PhotoelectricStructure.cells())level.setBlock(c.at(origin,facing),c.block().defaultBlockState(),3);
            level.setBlock(origin,Ae2ts.PHOTOELECTRIC_IRRADIATION_CONTROLLER.get().defaultBlockState().setValue(PhotoelectricIrradiationControllerBlock.FACING,facing),3);
            h.assertTrue(PhotoelectricStructure.matches(level,origin,facing),"Shell forms facing "+facing);
            var interior=PhotoelectricStructure.position(origin,facing,0,0,3);
            level.setBlock(interior,Blocks.STONE.defaultBlockState(),3);
            h.assertTrue(!PhotoelectricStructure.matches(level,origin,facing),"Interior obstruction rejects formation");
            level.setBlock(interior,Blocks.AIR.defaultBlockState(),3);
            var corner=PhotoelectricStructure.position(origin,facing,-3,-3,0);
            level.setBlock(corner,PolishedCrystalRegistration.GLASS_BLOCK.get().defaultBlockState(),3);
            h.assertTrue(!PhotoelectricStructure.matches(level,origin,facing),"Glass cannot replace frame");
            level.setBlock(corner,ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);
            h.assertTrue(PhotoelectricStructure.matches(level,origin,facing),"Restoring frame reforms");
            for(var c:PhotoelectricStructure.cells())level.setBlock(c.at(origin,facing),Blocks.AIR.defaultBlockState(),3);
        }
        h.succeed();
    }
}
