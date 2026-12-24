package org.ae2ts.ae2ts.engraver;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.*;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class TimeEngraverJeiPlugin implements IModPlugin {
    public static final RecipeType<TimeEngravingRecipe> TYPE=RecipeType.create("ae2ts","time_engraving",TimeEngravingRecipe.class);
    @Override public ResourceLocation getPluginUid() {return ResourceLocation.parse("ae2ts:time_engraver_plugin");}
    // All engraving recipes share BatchJeiPlugin's category, catalyst and counted transfer.
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(TimeEngraverScreen.class,
                new mezz.jei.api.gui.handlers.IGuiContainerHandler<TimeEngraverScreen>() {
                    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(TimeEngraverScreen screen) {
                        return screen.extraGuiAreas();
                    }
                });
    }
}
