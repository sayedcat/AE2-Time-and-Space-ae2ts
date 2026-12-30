package org.ae2ts.ae2ts.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeManager.class)
public interface InstantRecipeManagerAccessor {
    @Accessor("byName") Map<ResourceLocation,RecipeHolder<?>> ae2ts$instantRecipes();
}
