package org.ae2ts.ae2ts.mixin;

import com.google.gson.JsonElement;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.ae2ts.ae2ts.compat.TimeComponentRecipes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(RecipeManager.class)
public abstract class TimeComponentRecipesMixin {
    @ModifyVariable(method="apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at=@At("HEAD"),argsOnly=true)
    private Map<ResourceLocation,JsonElement> ae2ts$timeComponents(Map<ResourceLocation,JsonElement> recipes) {
        return TimeComponentRecipes.expand(recipes);
    }
}
