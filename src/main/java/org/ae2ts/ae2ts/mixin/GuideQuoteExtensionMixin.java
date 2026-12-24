package org.ae2ts.ae2ts.mixin;

import guideme.Guide;
import guideme.GuideBuilder;
import guideme.compiler.TagCompiler;
import org.ae2ts.ae2ts.guide.GuideQuoteCompiler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets="appeng.core.AppEngClient")
public abstract class GuideQuoteExtensionMixin {
    @Redirect(method="createGuide",at=@At(value="INVOKE",target="Lguideme/GuideBuilder;build()Lguideme/Guide;"))
    private Guide ae2ts$quote(GuideBuilder builder){
        return builder.extension(TagCompiler.EXTENSION_POINT,new GuideQuoteCompiler())
                .extension(TagCompiler.EXTENSION_POINT,new org.ae2ts.ae2ts.guide.GuideHighlightCompiler())
                .extension(TagCompiler.EXTENSION_POINT,new org.ae2ts.ae2ts.guide.GuideItemCompiler())
                .extension(TagCompiler.EXTENSION_POINT,new org.ae2ts.ae2ts.guide.GuideOpticalSceneCompiler())
                .extension(guideme.compiler.tags.RecipeTypeMappingSupplier.EXTENSION_POINT,new org.ae2ts.ae2ts.guide.GuideMachineRecipes()).build();
    }
}
