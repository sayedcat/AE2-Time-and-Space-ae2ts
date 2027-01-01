package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration;
import org.ae2ts.ae2ts.machine.TierRecipeCatalog;
import org.ae2ts.ae2ts.material.QuantumIngotRegistration;
import org.ae2ts.ae2ts.storage.TimeStorageCellInventory;
import org.ae2ts.ae2ts.substance.TimeKey;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class SpatialDistorterRecipeGameTests {
    private static void advance(SpacetimeAssemblyBlockEntity machine, int ticks) {
        for (int i = 0; i < ticks; i++)
            SpacetimeAssemblyBlockEntity.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    @GameTest(template = "empty", timeoutTicks = 120)
    public static void assembleOneDistorterWithExactTime(GameTestHelper h) {
        var level = h.getLevel();
        var id = ResourceLocation.parse("ae2ts:progression/spatial_distorter");
        var tool = ModItem.SPATIAL_DISTORTER.toStack();
        var views = TierRecipeCatalog.localViews(level, "assembly", true).stream()
                .filter(r -> ItemStack.matches(r.result(), tool)).toList();
        h.assertTrue(views.size() == 1, "Only one native assembly view for the tool");
        var recipe = views.getFirst();
        h.assertTrue(recipe.ticks() == 1280 && recipe.energy() == 65536 && recipe.time() == 128000,
                "Base duration, effective FE and time cost");
        for (int tier : List.of(4, 5))
            h.assertTrue(TierRecipeCatalog.forTier(level, tier).stream().anyMatch(r -> r.id().equals(id)),
                    "Recipe inherited at tier " + tier);

        var pos = new BlockPos(2, 1, 1);
        h.setBlock(pos, SpacetimeAssemblyRegistration.BLOCK.get());
        h.setBlock(1, 1, 1, AEBlocks.CREATIVE_ENERGY_CELL.block());
        var machine = (SpacetimeAssemblyBlockEntity) h.getBlockEntity(pos);
        h.runAtTickTime(60, () -> {
            var cell = new TimeStorageCellInventory(ModItem.TIME_STORAGE_CELL_1K.toStack(), null);
            cell.insert(TimeKey.INSTANCE, 127999, Actionable.MODULATE, IActionSource.empty());
            machine.mainNode().getGrid().getStorageService().addGlobalStorageProvider(mounts -> mounts.mount(cell));
            var inv = machine.inventory();
            var parts = List.of(new ItemStack(ModItem.GRAVITATIONAL_LENS.get(), 2),
                    new ItemStack(AEItems.SPATIAL_128_CELL_COMPONENT.asItem(), 2),
                    new ItemStack(QuantumIngotRegistration.SPATIAL_INGOT.get(), 4),
                    new ItemStack(ModItem.TOPOLOGICAL_PROCESSOR.get(), 8),
                    new ItemStack(ModItem.ENTROPY.get(), 16), AEItems.SINGULARITY.stack());
            for (int i = 0; i < parts.size() - 1; i++) inv.setStackInSlot(i, parts.get(i).copy());
            advance(machine, 1);
            h.assertTrue(machine.data.get(7) == 0, "Missing singularity prevents starting");
            inv.setStackInSlot(5, parts.getLast().copy());
            advance(machine, 1279);
            h.assertTrue(machine.data.get(7) == 1279 && inv.getStackInSlot(9).isEmpty(), "No early output");
            advance(machine, 1);
            h.assertTrue(inv.getStackInSlot(9).isEmpty() && cell.amountMilliBuckets().longValueExact() == 127999,
                    "One mB short prevents completion without a partial time payment");
            for (int i = 0; i < parts.size(); i++)
                h.assertTrue(ItemStack.matches(inv.getStackInSlot(i), parts.get(i)), "Retain input " + i);
            cell.insert(TimeKey.INSTANCE, 1, Actionable.MODULATE, IActionSource.empty());
            advance(machine, 1);
            h.assertTrue(ItemStack.matches(inv.getStackInSlot(9), tool) && cell.amountMilliBuckets().signum() == 0,
                    "One new tool for exactly 128 buckets of time");
            for (int i = 0; i < 9; i++) h.assertTrue(inv.getStackInSlot(i).isEmpty(), "Exact input cost " + i);
            h.succeed();
        });
    }
}
