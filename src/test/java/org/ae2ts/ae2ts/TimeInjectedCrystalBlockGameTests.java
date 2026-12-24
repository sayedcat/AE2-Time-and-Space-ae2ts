package org.ae2ts.ae2ts;

import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.injector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInjectedCrystalBlockGameTests {
    private static final BlockPos POS = new BlockPos(2,1,1);
    private static void work(GameTestHelper h, TimeInjectorBlockEntity machine, int ticks) {
        for (int i=0;i<ticks;i++) TimeInjectorBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void blockInjectionTimingBatchAndAcceleration(GameTestHelper h) {
        h.setBlock(POS,TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(40,()->{
            var machine=(TimeInjectorBlockEntity)h.getBlockEntity(POS);var inv=machine.inventory();
            h.assertTrue(inv.insertItem(0,new ItemStack(Ae2ts.TIME_CRYSTAL_BLOCK_ITEM.get(),256),false).isEmpty(),"Time crystal blocks must be accepted as input");
            work(h,machine,1199);
            h.assertTrue(inv.getStackInSlot(1).isEmpty() && machine.data.get(0)==1199,"Base reaction must require sixty powered seconds");
            work(h,machine,1);
            h.assertTrue(inv.getStackInSlot(0).getCount()==240 && inv.getStackInSlot(1).is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get())
                    && inv.getStackInSlot(1).getCount()==16,"Sixteen blocks transform one-to-one while preserving the queued inputs");
            for(int slot=2;slot<6;slot++) inv.insertItem(slot,new ItemStack(AEItems.SPEED_CARD.asItem()),false);
            work(h,machine,74);
            h.assertTrue(inv.getStackInSlot(1).getCount()==16 && machine.data.get(0)==1184,"Accelerated processing must not finish early");
            work(h,machine,1);
            h.assertTrue(inv.getStackInSlot(0).getCount()==224 && inv.getStackInSlot(1).getCount()==32,"Four cards process the next block batch in seventy-five ticks");
            var output=inv.extractItem(1,64,false);
            h.assertTrue(!inv.isItemValid(0,output),"Finished blocks must not recursively transform");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=40)
    public static void placedBlockToolsAndLoot(GameTestHelper h) {
        var block=Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get();h.setBlock(POS,block);
        var state=h.getBlockState(POS);
        h.assertTrue(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get().getBlock()==block,"Registered item must place the new block");
        h.assertTrue(!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(state),"Stone tools must not harvest the block");
        h.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(state),"Iron tools must harvest the block");
        var drops=Block.getDrops(state,h.getLevel(),h.absolutePos(POS),null,null,new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size()==1 && drops.getFirst().is(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK_ITEM.get()) && drops.getFirst().getCount()==1,
                "Harvested block must drop exactly one matching item");
        h.succeed();
    }
}
