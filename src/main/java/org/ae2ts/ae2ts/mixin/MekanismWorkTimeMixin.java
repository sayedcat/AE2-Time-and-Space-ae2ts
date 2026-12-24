package org.ae2ts.ae2ts.mixin;

import java.util.function.IntSupplier;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="mekanism.api.recipes.cache.CachedRecipe",remap=false)
public abstract class MekanismWorkTimeMixin {
    @Shadow private int operatingTicks;
    @Shadow private IntSupplier requiredTicks;
    @WrapOperation(method="process",at=@At(value="INVOKE",target="Lmekanism/api/recipes/cache/CachedRecipe;useEnergy(I)V"),require=0)
    private void work(@Coerce Object recipe,int operations,Operation<Void> original) {
        original.call(recipe,operations);
        OptionalWorkAdapters.mekanism(recipe,operations,operatingTicks,requiredTicks.getAsInt());
    }
}
