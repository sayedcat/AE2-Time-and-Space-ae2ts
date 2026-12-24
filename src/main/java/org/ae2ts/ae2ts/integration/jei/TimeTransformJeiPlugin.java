package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.transform.TimeTransformRecipe;
import org.ae2ts.ae2ts.transform.TimeTransformRegistration;

/** Loaded by JEI only when JEI is present; dedicated servers never reference this class. */
@JeiPlugin
public final class TimeTransformJeiPlugin implements IModPlugin {
    public static final RecipeType<TimeTransformRecipe> TYPE = RecipeType.create(Ae2ts.MOD_ID, "transform", TimeTransformRecipe.class);
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "time_transform_plugin"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(TimeTransformRegistration.TYPE.get())
                .stream().map(net.minecraft.world.item.crafting.RecipeHolder::value).toList());
    }
    private static final class Category implements IRecipeCategory<TimeTransformRecipe> {
        private final IDrawable icon;
        private final IDrawable arrow;
        Category(IGuiHelper helper) { icon = helper.createDrawableItemStack(new ItemStack(ModItem.Time_Crystal.get())); arrow = helper.createAnimatedRecipeArrow(80); }
        @Override public RecipeType<TimeTransformRecipe> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("recipe.ae2ts.transform"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 160; }
        @Override public int getHeight() { return 44; }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, TimeTransformRecipe recipe, IFocusGroup focus) {
            builder.addInputSlot(22, 14).setStandardSlotBackground().addIngredients(recipe.ingredient());
            builder.addOutputSlot(120, 14).setStandardSlotBackground().addItemStack(recipe.result());
        }
        @Override public void draw(TimeTransformRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mx, double my) {
            arrow.draw(graphics, 70, 14);
        }
    }
}
