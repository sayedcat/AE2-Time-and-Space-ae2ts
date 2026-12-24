package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.injector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TimeInjectorCircuitGameTests {
    private static final BlockPos POS = new BlockPos(2, 1, 1);
    private static void work(GameTestHelper h, TimeInjectorBlockEntity machine, int ticks) {
        for (int i = 0; i < ticks; i++) TimeInjectorBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void circuitRecipeTimingBatchAndAcceleration(GameTestHelper h) {
        h.setBlock(POS, TimeInjectorRegistration.BLOCK.get());
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        h.runAtTickTime(40, () -> {
            var machine = (TimeInjectorBlockEntity) h.getBlockEntity(POS);
            var inv = machine.inventory();
            h.assertTrue(inv.insertItem(0, new ItemStack(ModItem.FIXED_TIME_CIRCUIT.get(), 256), false).isEmpty(), "Input buffer must accept fixed time circuits");
            work(h, machine, 599);
            h.assertTrue(inv.getStackInSlot(1).isEmpty() && machine.data.get(0) == 599, "Circuit reaction requires thirty seconds without upgrades");
            work(h, machine, 1);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 240 && inv.getStackInSlot(1).is(ModItem.TIME_INFUSED_CIRCUIT.get())
                    && inv.getStackInSlot(1).getCount() == 16, "One reaction transforms sixteen circuits one-to-one and retains the queue");
            for (int slot = 2; slot < 6; slot++) inv.insertItem(slot, new ItemStack(AEItems.SPEED_CARD.asItem()), false);
            work(h, machine, 37);
            h.assertTrue(inv.getStackInSlot(1).getCount() == 16 && machine.data.get(0) == 592, "Upgraded circuit reaction must not finish early");
            work(h, machine, 1);
            h.assertTrue(inv.getStackInSlot(0).getCount() == 224 && inv.getStackInSlot(1).getCount() == 32, "Four speed cards accelerate circuit processing sixteenfold");
            h.succeed();
        });
    }
}
