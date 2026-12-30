package org.ae2ts.ae2ts.mixin;

import com.mojang.serialization.MapCodec;
import org.ae2ts.ae2ts.integration.jei.MemoryBookmark;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="mezz.jei.gui.bookmarks.BookmarkCodec", remap=false)
public abstract class MemoryBookmarkCodecMixin {
    @Inject(method="createIngredientBookmarkCodec", at=@At("RETURN"), cancellable=true, require=0)
    private static void ae2ts$saveOrigin(CallbackInfoReturnable<MapCodec<?>> cir) {
        cir.setReturnValue(MemoryBookmark.withOrigin(cir.getReturnValue()));
    }
}
