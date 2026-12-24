package org.ae2ts.ae2ts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShimmeringSupportGameTests {
    @GameTest(template="empty",timeoutTicks=30)
    public static void neighboursNeverExpandTheShaft(GameTestHelper h) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(2,2,2));
        var block=ShimmeringSupportRegistration.BLOCK.get();var state=block.defaultBlockState();
        var reference=Blocks.IRON_BARS.defaultBlockState().getCollisionShape(level,pos);
        for(int mask=0;mask<64;mask++) {
            for(var dir:Direction.values()) level.setBlock(pos.relative(dir),
                    (mask&(1<<dir.ordinal()))!=0?state:Blocks.AIR.defaultBlockState(),3);
            level.setBlock(pos,state,3);
            var actual=level.getBlockState(pos);
            h.assertTrue(actual.equals(state),"No direction states or horizontal connections: "+mask);
            h.assertTrue(!Shapes.joinIsNotEmpty(actual.getCollisionShape(level,pos),reference,BooleanOp.NOT_SAME),
                    "Collision equals isolated vanilla iron bars for all six neighbour combinations: "+mask);
            h.assertTrue(!Shapes.joinIsNotEmpty(actual.getShape(level,pos),reference,BooleanOp.NOT_SAME),
                    "Selection and visible shaft share the narrow collision shape");
            h.assertTrue(level.getBlockEntity(pos)==null,"Static support needs no block entity");
        }
        h.runAfterDelay(3,()->{
            h.assertTrue(level.getBlockState(pos).equals(state),"Neighbour updates retain a vertical shaft");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=30)
    public static void miningReturnsOneSupport(GameTestHelper h) {
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(2,2,2));
        var block=ShimmeringSupportRegistration.BLOCK.get();level.setBlock(pos,block.defaultBlockState(),3);
        var wooden=new ItemStack(Items.WOODEN_PICKAXE);
        h.assertTrue(wooden.isCorrectToolForDrops(block.defaultBlockState()),"Same ordinary pickaxe harvest tier as iron bars");
        var drops=Block.getDrops(block.defaultBlockState(),level,pos,null,null,wooden);
        h.assertTrue(drops.size()==1&&drops.getFirst().is(ShimmeringSupportRegistration.ITEM.get())
                &&drops.getFirst().getCount()==1,"Drops exactly one matching item");
        h.assertTrue(block.asItem().getDefaultInstance().getMaxStackSize()==64,"Normal 64 item stacks");h.succeed();
    }
}
