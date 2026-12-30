package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.lithography.LithographyInputEntity;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SiliconSmeltingGameTests {
    @GameTest(template = "empty")
    public static void smeltSiliconTwiceForLithography(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.FURNACE);
        var furnace = (FurnaceBlockEntity) helper.getBlockEntity(pos);
        furnace.setItem(1, new ItemStack(Items.COAL));
        furnace.setItem(0, new ItemStack(AEItems.SILICON.asItem()));
        var half = smelt(helper, furnace, 200);
        helper.assertTrue(half.is(ModItem.HALF_DOPED_MONOCRYSTALLINE_SILICON.get())
                && !LithographyInputEntity.accepts(half), "First smelt produces only the intermediate");
        furnace.setItem(0, half);
        var wafer = smelt(helper, furnace, 400);
        helper.assertTrue(wafer.is(ModItem.ULTRAPURE_MONOCRYSTALLINE_SILICON.get())
                && LithographyInputEntity.accepts(wafer), "Second smelt produces a lithography wafer");
        helper.succeed();
    }

    private static ItemStack smelt(GameTestHelper helper, FurnaceBlockEntity furnace, int ticks) {
        for (int elapsed = 1; elapsed <= ticks; elapsed++) {
            AbstractFurnaceBlockEntity.serverTick(helper.getLevel(), furnace.getBlockPos(), furnace.getBlockState(), furnace);
            if (elapsed < ticks) helper.assertTrue(furnace.getItem(2).isEmpty(), "Furnace finished too soon");
        }
        helper.assertTrue(furnace.getItem(0).isEmpty() && furnace.getItem(2).getCount() == 1,
                "One input must yield exactly one output after " + ticks + " ticks");
        return furnace.removeItem(2, 1);
    }
}
