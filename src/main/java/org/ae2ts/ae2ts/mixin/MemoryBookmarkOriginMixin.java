package org.ae2ts.ae2ts.mixin;

import mezz.jei.api.ingredients.ITypedIngredient;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.integration.jei.MemoryBookmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="mezz.jei.gui.bookmarks.IngredientBookmark", remap=false)
public abstract class MemoryBookmarkOriginMixin implements MemoryBookmark {
    @Unique private ResourceLocation ae2ts$memoryRecipe;
    @Shadow public abstract ITypedIngredient<?> getIngredient();

    @Inject(method="<init>", at=@At("RETURN"), require=0)
    private void ae2ts$origin(CallbackInfo ci) {
        ae2ts$memoryRecipe = MemoryBookmark.creating(getIngredient());
    }

    public ResourceLocation ae2ts$recipe() { return ae2ts$memoryRecipe; }
    public void ae2ts$recipe(ResourceLocation id) { ae2ts$memoryRecipe = id; }
}
