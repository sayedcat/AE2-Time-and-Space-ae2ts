package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class LaserProcessingCenterGameTests {
    @GameTest(template="empty",timeoutTicks=60)
    public static void sixDirectionsAndExactStates(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(12,12,12));
        for(int length=3;length<=9;length++){
        var cells=LaserProcessingCenterStructure.cells(length);
        h.assertTrue(cells.size()==length*12,"Complete variable shell");
        h.assertTrue(cells.stream().filter(c->c.state().getBlock() instanceof LaserEmitterBlock).count()==length-2,"Laser count follows length");
        h.assertTrue(cells.stream().filter(c->c.state().getBlock() instanceof PhotosensitivePortBlock).count()==length,"Top ports plus two end ports");
        for(var facing:Direction.values()) {
            for(var c:cells)level.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),facing)),SchedulerCatalog.orient(c.state(),facing),3);
            h.assertTrue(LaserProcessingCenterStructure.matches(level,origin,facing),"Forms facing "+facing);
            h.assertTrue(LaserProcessingCenterStructure.length(level,origin,facing)==length,"Detect exact length");
            var emitter=cells.stream().filter(c->c.state().getBlock() instanceof LaserEmitterBlock).findFirst().orElseThrow();
            var pos=origin.offset(SchedulerCatalog.orient(emitter.pos(),facing));
            var correct=level.getBlockState(pos);
            level.setBlock(pos,correct.setValue(LaserEmitterBlock.FACING,correct.getValue(LaserEmitterBlock.FACING).getOpposite()),3);
            h.assertTrue(!LaserProcessingCenterStructure.matches(level,origin,facing),"Wrong direction rejected");
            level.setBlock(pos,correct,3);
            h.assertTrue(LaserProcessingCenterStructure.matches(level,origin,facing),"Restored state accepted");
            for(var c:cells)level.setBlock(origin.offset(SchedulerCatalog.orient(c.pos(),facing)),Blocks.AIR.defaultBlockState(),3);
        }
        }
        h.succeed();
    }
}
