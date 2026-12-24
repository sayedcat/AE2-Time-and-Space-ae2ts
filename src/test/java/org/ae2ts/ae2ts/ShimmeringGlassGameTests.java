package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShimmeringGlassGameTests {
    @GameTest(template="empty",timeoutTicks=30)
    public static void sixFacesPlanesCornersStepsAndInternalCulling(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(5,5,5));var glass=PolishedCrystalRegistration.GLASS_BLOCK.get().defaultBlockState();
        for(var face:Direction.values()){
            for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)for(int z=-2;z<=2;z++)level.setBlock(p.offset(x,y,z),Blocks.AIR.defaultBlockState(),2);
            var right=ConstraintCubeConnections.right(face);var down=ConstraintCubeConnections.down(face);
            level.setBlock(p,glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==0,"Isolated glass retains all borders");
            level.setBlock(p.relative(right),glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==2,"Coplanar neighbor removes matching UV edge on "+face);
            h.assertTrue(glass.skipRendering(glass,right),"Transparent glass already suppresses touching internal faces");
            level.setBlock(p.relative(down),glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==10,"L shape retains its concave corner");
            level.setBlock(p.relative(right).relative(down),glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==138,"Complete2x2 removes inner corner pixels");
            level.setBlock(p.relative(right).relative(face),glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==8,"Raised step retains exposed rim");
            level.setBlock(p.relative(right),Blocks.GLASS.defaultBlockState(),2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==8,"Different glass never joins");
            level.setBlock(p.relative(right).relative(face),Blocks.AIR.defaultBlockState(),2);
            for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)level.setBlock(p.relative(right,x).relative(down,y),glass,2);
            h.assertTrue(ConstraintCubeConnections.mask(level,p,glass,face)==255,"Full3x3 clears every interior rim and corner on "+face);
        }
        h.succeed();
    }
}
