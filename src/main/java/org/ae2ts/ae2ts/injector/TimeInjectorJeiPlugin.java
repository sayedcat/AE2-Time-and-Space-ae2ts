package org.ae2ts.ae2ts.injector;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class TimeInjectorJeiPlugin implements IModPlugin {
    public static final RecipeType<TimeInjectionRecipe> TYPE = RecipeType.create("ae2ts", "time_injection", TimeInjectionRecipe.class);
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath("ae2ts", "time_injector_plugin"); }
    // All injection recipes, including inherited views, use the shared machine category.
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(TimeInjectorScreen.class,
                new mezz.jei.api.gui.handlers.IGuiContainerHandler<TimeInjectorScreen>() {
                    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(TimeInjectorScreen screen) {
                        return screen.extraGuiAreas();
                    }
                });
    }
    private static final class Category implements IRecipeCategory<TimeInjectionRecipe> {
        private final IDrawable icon,arrow;
        Category(IGuiHelper helper) { icon = helper.createDrawableItemStack(new ItemStack(TimeInjectorRegistration.ITEM.get()));arrow=helper.createAnimatedRecipeArrow(80); }
        @Override public RecipeType<TimeInjectionRecipe> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("block.ae2ts.time_injector"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 160; }
        @Override public int getHeight() { return 44; }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, TimeInjectionRecipe recipe, IFocusGroup focus) {
            builder.addInputSlot(22, 14).setStandardSlotBackground().addIngredients(recipe.ingredient());
            builder.addOutputSlot(120, 14).setStandardSlotBackground().addItemStack(recipe.result());
        }
        @Override public void draw(TimeInjectionRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mx, double my) {
            arrow.draw(graphics,70,14);
        }
    }
}
