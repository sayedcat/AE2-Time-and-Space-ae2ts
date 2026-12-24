package org.ae2ts.ae2ts.mixin;

import de.ellpeck.naturesaura.recipes.AltarRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.*;

@Pseudo @Mixin(targets="de.ellpeck.naturesaura.blocks.tiles.BlockEntityNatureAltar",remap=false)
public interface NatureTimeAltarMixinAccess {
    @Accessor("catalysts") ItemStack[] ae2ts$catalysts();
    @Accessor("currentRecipe") RecipeHolder<AltarRecipe> ae2ts$currentRecipe();
    @Accessor("currentRecipe") void ae2ts$currentRecipe(RecipeHolder<AltarRecipe> recipe);
    @Accessor("timer") void ae2ts$timer(int timer);
    @Accessor("timer") int ae2ts$timer();
    @Invoker("getRecipeForInput") RecipeHolder<AltarRecipe> ae2ts$recipeForInput(ItemStack input);
}
