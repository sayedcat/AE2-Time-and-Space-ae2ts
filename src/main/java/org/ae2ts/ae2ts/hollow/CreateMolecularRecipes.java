package org.ae2ts.ae2ts.hollow;

import java.util.ArrayList;
import appeng.api.stacks.GenericStack;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import static org.ae2ts.ae2ts.hollow.MolecularResources.*;

/** Deterministic Create operations only. Never roll a chance output to decide a refund. */
final class CreateMolecularRecipes {
    static boolean index(Index index, RecipeHolder<?> holder, Level level) {
        if (holder.value() instanceof MechanicalCraftingRecipe craft) {
            var inputs = new ArrayList<GenericStack>();
            for (var ingredient : craft.getIngredients()) {
                if (!ingredient.isEmpty()) inputs.add(consumed(ingredient));
            }
            index.add(holder.id(), item(craft.getResultItem(level.registryAccess())), inputs);
            return true;
        }
        if (!(holder.value() instanceof ProcessingRecipe<?,?> recipe)) return false;
        var items = recipe.getRollableResults();
        var fluids = recipe.getFluidResults();
        if (items.size() + fluids.size() != 1 || !items.isEmpty() && items.getFirst().getChance() != 1) return true;
        var inputs = new ArrayList<GenericStack>();
        if (recipe instanceof ItemApplicationRecipe application) {
            inputs.add(consumed(application.getProcessedItem()));
            if (!application.shouldKeepHeldItem()) inputs.add(consumed(application.getRequiredHeldItem()));
        } else {
            for (var ingredient : recipe.getIngredients()) inputs.add(consumed(ingredient));
        }
        for (var ingredient : recipe.getFluidIngredients()) inputs.add(fluid(ingredient));
        var output = items.isEmpty() ? fluid(fluids.getFirst()) : item(items.getFirst().getStack());
        index.add(holder.id(), output, inputs);
        return true;
    }

    private static GenericStack consumed(Ingredient ingredient) {
        var input = MolecularRecipe.representative(ingredient);
        if (input.hasCraftingRemainingItem()) throw new IllegalArgumentException("Container remainder");
        return item(input);
    }

    private CreateMolecularRecipes() {}
}
