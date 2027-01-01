package org.ae2ts.ae2ts.hollow;

import java.util.Comparator;
import java.util.List;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.*;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;
import org.ae2ts.ae2ts.port.PortChemicals;

import static org.ae2ts.ae2ts.hollow.MolecularResources.*;

/** Only loaded with Mekanism. Resolve a full batch using the recipe's actual output method. */
final class MekMolecularRecipes {
    static AEKey key(ResourceLocation name) {
        return MekanismAPI.CHEMICAL_REGISTRY.getHolder(name)
                .filter(c -> c != MekanismAPI.EMPTY_CHEMICAL_HOLDER)
                .map(c -> chemical(new ChemicalStack(c, 1)).what()).orElse(null);
    }

    private static GenericStack chemical(ChemicalStack stack) {
        return PortChemicals.generic(stack);
    }

    private static ItemStack pick(ItemStackIngredient ingredient) {
        return ingredient.getRepresentations().stream().filter(ingredient::test)
                .filter(s -> !MolecularRecipe.placeholder(s))
                .min(Comparator.comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem())))
                .map(ingredient::getMatchingInstance).orElseThrow();
    }

    private static ChemicalStack pick(ChemicalStackIngredient ingredient) {
        return ingredient.getRepresentations().stream().filter(ingredient::test)
                .min(Comparator.comparing(s -> MekanismAPI.CHEMICAL_REGISTRY.getKey(s.getChemical())))
                .map(ingredient::getMatchingInstance).orElseThrow();
    }

    private static FluidStack pick(FluidStackIngredient ingredient) {
        return ingredient.getRepresentations().stream().filter(ingredient::test)
                .filter(s -> s.getFluid().isSource(s.getFluid().defaultFluidState()))
                .min(Comparator.comparing(s -> BuiltInRegistries.FLUID.getKey(s.getFluid())))
                .map(ingredient::getMatchingInstance).orElseThrow();
    }

    static boolean index(Index index, RecipeHolder<?> holder) {
        var id = holder.id();
        var recipe = holder.value();
        if (recipe instanceof RotaryRecipe r) {
            if (r.hasChemicalToFluid()) {
                var gas = pick(r.getChemicalInput());
                if (r.test(gas)) index.add(id, fluid(r.getFluidOutput(gas)), List.of(chemical(gas)));
            }
            if (r.hasFluidToChemical()) {
                var liquid = pick(r.getFluidInput());
                if (r.test(liquid)) index.add(id, chemical(r.getChemicalOutput(liquid)), List.of(fluid(liquid)));
            }
        } else if (recipe instanceof ElectrolysisRecipe r) {
            // Electrolysis is itself a split. Accept each distinct usable input of a fluid tag.
            var seen = new java.util.HashSet<AEKey>();
            for (var sample : r.getInput().getRepresentations()) {
                var batch = r.getInput().getMatchingInstance(sample);
                if (batch.isEmpty() || !r.test(batch) || !seen.add(fluid(batch).what())) continue;
                var out = r.getOutput(batch);
                index.add(id, fluid(batch), List.of(chemical(out.left()), chemical(out.right())));
            }
        } else if (recipe instanceof ItemStackToItemStackRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, item(r.getOutput(a)), List.of(item(a)));
        } else if (recipe instanceof CombinerRecipe r) {
            var a = pick(r.getMainInput());
            var b = pick(r.getExtraInput());
            if (r.test(a,b)) index.add(id, item(r.getOutput(a,b)), List.of(item(a), item(b)));
        } else if (recipe instanceof SawmillRecipe r) {
            if (r.getSecondaryChance() != 0 || r.getMainOutputDefinition().size() != 1) return true;
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, item(r.getOutput(a).getMainOutput()), List.of(item(a)));
        } else if (recipe instanceof ItemStackToChemicalRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, chemical(r.getOutput(a)), List.of(item(a)));
        } else if (recipe instanceof ItemStackChemicalToObjectRecipe<?> r) {
            // Gas usage per tick depends on upgrades and sometimes randomness. Never refund a guessed total.
            if (r.perTickUsage()) return true;
            var a = pick(r.getItemInput());
            var b = pick(r.getChemicalInput());
            if (!r.test(a,b)) return true;
            var out = r.getOutput(a,b);
            if (out instanceof ItemStack stack) index.add(id, item(stack), List.of(item(a), chemical(b)));
            if (out instanceof ChemicalStack gas) index.add(id, chemical(gas), List.of(item(a), chemical(b)));
        } else if (recipe instanceof ChemicalCrystallizerRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, item(r.getOutput(a)), List.of(chemical(a)));
        } else if (recipe instanceof ChemicalChemicalToChemicalRecipe r) {
            var a = pick(r.getLeftInput());
            var b = pick(r.getRightInput());
            if (r.test(a,b)) index.add(id, chemical(r.getOutput(a,b)), List.of(chemical(a), chemical(b)));
        } else if (recipe instanceof ChemicalToChemicalRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, chemical(r.getOutput(a)), List.of(chemical(a)));
        } else if (recipe instanceof FluidToFluidRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, fluid(r.getOutput(a)), List.of(fluid(a)));
        } else if (recipe instanceof FluidChemicalToChemicalRecipe r) {
            var a = pick(r.getFluidInput());
            var b = pick(r.getChemicalInput());
            if (r.test(a,b)) index.add(id, chemical(r.getOutput(a,b)), List.of(fluid(a), chemical(b)));
        } else if (recipe instanceof PressurizedReactionRecipe r) {
            var a = pick(r.getInputSolid());
            var b = pick(r.getInputFluid());
            var c = pick(r.getInputChemical());
            if (!r.test(a,b,c)) return true;
            var out = r.getOutput(a,b,c);
            if (out.item().isEmpty() == out.chemical().isEmpty()) return true;
            index.add(id, out.item().isEmpty() ? chemical(out.chemical()) : item(out.item()),
                    List.of(item(a), fluid(b), chemical(c)));
        } else if (recipe instanceof ItemStackToFluidRecipe r) {
            var a = pick(r.getInput());
            if (r.test(a)) index.add(id, fluid(r.getOutput(a)), List.of(item(a)));
        } else if (recipe instanceof ItemStackToFluidOptionalItemRecipe r) {
            var a = pick(r.getInput());
            if (!r.test(a)) return true;
            var out = r.getOutput(a);
            if (out.optionalItem().isEmpty()) index.add(id, fluid(out.fluid()), List.of(item(a)));
        } else return false;
        return true;
    }

    private MekMolecularRecipes() {}
}
