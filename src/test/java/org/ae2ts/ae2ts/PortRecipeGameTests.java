package org.ae2ts.ae2ts;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity;
import org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration;
import org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity;
import org.ae2ts.ae2ts.engraver.TimeEngraverRegistration;
import org.ae2ts.ae2ts.machine.BatchRecipe;
import org.ae2ts.ae2ts.machine.MachineEnergyBuffer;
import org.ae2ts.ae2ts.machine.TierRecipeCatalog;
import org.ae2ts.ae2ts.port.TimePortEntity;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class PortRecipeGameTests {
    private static ItemStack stack(String id, int count) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow(), count);
    }

    private static void charge(MachineEnergyBuffer energy, int cost) {
        var tag = new CompoundTag();
        tag.putDouble("StoredEnergyFE", cost);
        energy.load(tag);
    }

    private static void checkRecipe(GameTestHelper h, String id, String machine, int ticks, int cost) {
        var key = ResourceLocation.parse("ae2ts:progression/" + id);
        var recipe = (BatchRecipe) h.getLevel().getRecipeManager().byKey(key).orElseThrow().value();
        var output = stack("ae2ts:" + id, 1);
        h.assertTrue(recipe.machine().equals(machine) && ItemStack.matches(recipe.result(), output)
                && recipe.ticks() == ticks && recipe.energy() == cost && recipe.time() == 0, "Recipe data " + id);
        h.assertTrue(TierRecipeCatalog.localViews(h.getLevel(), machine, true).stream()
                .filter(r -> ItemStack.matches(r.result(), output)).count() == 1, "Unique JEI recipe " + id);
        h.assertTrue(TierRecipeCatalog.forTier(h.getLevel(), 5).stream().anyMatch(e -> e.id().equals(key)),
                "Higher machines inherit " + id);
    }

    @GameTest(template="empty")
    public static void engraveBothPortDirections(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, TimeEngraverRegistration.BLOCK.get());
        var machine = (TimeEngraverBlockEntity) h.getBlockEntity(pos);
        var inv = machine.inventory();
        for (boolean input : List.of(true, false)) {
            String id = input ? "time_input_port" : "time_output_port";
            checkRecipe(h, id, "engraver", 160, 163840);
            var ingredients = List.of(stack("ae2ts:time_constraint_cube", 1),
                    stack(input ? "ae2:import_bus" : "ae2:export_bus", 1),
                    stack("ae2:capacity_card", 2), stack("ae2ts:time_processor", 4), stack("ae2ts:time_ingot", 4));
            // The tier catalog scales batch energy ending in zero by 1/160.
            charge(machine.energyBuffer(), 1024);
            for (int i = 0; i < ingredients.size(); i++)
                inv.setStackInSlot(TimeEngraverBlockEntity.inputSlot(i), ingredients.get(i));
            for (int i = 0; i < 159; i++)
                TimeEngraverBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
            h.assertTrue(inv.getStackInSlot(1).isEmpty(), "No early port output");
            TimeEngraverBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
            h.assertTrue(ItemStack.matches(inv.getStackInSlot(1), stack("ae2ts:" + id, 1)), "Correct bus direction");
            for (int i = 0; i < ingredients.size(); i++)
                h.assertTrue(inv.getStackInSlot(TimeEngraverBlockEntity.inputSlot(i)).isEmpty(), "Exact material charge");
            h.assertTrue(machine.energyBuffer().storedFE() < 0.000001, "Engraving costs 1024 FE");
            inv.setStackInSlot(1, ItemStack.EMPTY);
        }
        h.succeed();
    }

    @GameTest(template="empty")
    public static void assembleFromEmptyInputOnly(GameTestHelper h) {
        checkRecipe(h, "me_interface_assembly", "assembly", 320, 2621440);
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, SpacetimeAssemblyRegistration.BLOCK.get());
        var machine = (SpacetimeAssemblyBlockEntity) h.getBlockEntity(pos);
        var inv = machine.inventory();
        var portPos = new BlockPos(3, 1, 1);
        h.setBlock(portPos, Ae2ts.TIME_INPUT_PORT.get());
        var port = (TimePortEntity) h.getBlockEntity(portPos);
        h.assertTrue(port.fluids(Direction.NORTH).fill(new FluidStack(Fluids.WATER, 1000),
                IFluidHandler.FluidAction.EXECUTE) == 1000, "Filled port fixture");
        var filled = stack("ae2ts:time_input_port", 1);
        port.preserveFluids(List.of(filled));
        for (String variant : List.of("me_time_interface", "me_time_interface_part")) {
            charge(machine.energyBuffer(), 16384);
            inv.setStackInSlot(1, stack("ae2ts:" + variant, 1));
            inv.setStackInSlot(2, stack("ae2:fluix_smart_dense_cable", 2));
            inv.setStackInSlot(3, stack("ae2ts:topological_processor", 4));
            for (var invalid : List.of(filled, stack("ae2ts:time_output_port", 1))) {
                inv.setStackInSlot(0, invalid.copy());
                SpacetimeAssemblyBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
                h.assertTrue(machine.energyBuffer().storedFE() == 16384 && ItemStack.matches(inv.getStackInSlot(0), invalid),
                        "Neither a filled port nor an output port can start assembly");
            }
            inv.setStackInSlot(0, stack("ae2ts:time_input_port", 1));
            for (int i = 0; i < 319; i++)
                SpacetimeAssemblyBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
            h.assertTrue(inv.getStackInSlot(9).isEmpty(), "No early assembly output");
            SpacetimeAssemblyBlockEntity.tick(h.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
            h.assertTrue(ItemStack.matches(inv.getStackInSlot(9), stack("ae2ts:me_interface_assembly", 1)), variant);
            for (int i = 0; i < 4; i++) h.assertTrue(inv.getStackInSlot(i).isEmpty(), "Exact assembly materials");
            h.assertTrue(machine.energyBuffer().storedFE() < 0.000001, "Assembly costs 16384 FE");
            inv.setStackInSlot(9, ItemStack.EMPTY);
        }
        h.succeed();
    }
}
