package org.ae2ts.ae2ts.integration.jei;

import java.util.Set;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.crafting.MachineReflection;

/** Hides the time card's workstation recipes without changing the server recipe catalog. */
@JeiPlugin
public final class TimeWorkstationJeiPlugin implements IModPlugin {
    private static final ResourceLocation WORKSTATION =
            ResourceLocation.parse("neoecoae:large_integrated_working_station");
    private static final Set<ResourceLocation> TIME_RECIPES = Set.of(
            ResourceLocation.parse("ae2ts:batch"),
            ResourceLocation.parse("ae2ts:time_injection"),
            ResourceLocation.parse("ae2ts:time_engraving"));

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.parse("ae2ts:time_workstation_visibility");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        var manager = runtime.getRecipeManager();
        // A missing ECO installation has no workstation category and needs no special handling.
        manager.getRecipeType(WORKSTATION).ifPresent(type -> hideTimeRecipes(manager, type));
    }

    private static <T> void hideTimeRecipes(IRecipeManager manager, RecipeType<T> type) {
        var recipes = manager.createRecipeLookup(type).get()
                .filter(TimeWorkstationJeiPlugin::isTimeRecipe).toList();
        if (!recipes.isEmpty()) {
            manager.hideRecipes(type, recipes);
        }
    }

    private static boolean isTimeRecipe(Object recipe) {
        // Keep ECO optional and leave every other workstation source and native AE2TS category intact.
        return recipe.getClass().getName().equals("cn.dancingsnow.neoecoae.recipe.LargeWorkstationRecipe")
                && TIME_RECIPES.contains(MachineReflection.call(recipe, "sourceType"));
    }
}
