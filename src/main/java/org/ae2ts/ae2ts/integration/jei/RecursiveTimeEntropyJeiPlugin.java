package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;

@JeiPlugin
public final class RecursiveTimeEntropyJeiPlugin implements IModPlugin {
    public record ArrayRecipe() {}
    public static final ArrayRecipe RECIPE = new ArrayRecipe();
    public static final RecipeType<ArrayRecipe> TYPE = RecipeType.create("ae2ts", "multiblock", ArrayRecipe.class);
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:recursive_time_entropy_array"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()
                .createDrawableItemStack(new ItemStack(AccessPortRegistration.TIME_CUBE.item().get()))));
    }
    @Override public void registerRecipes(IRecipeRegistration registration) { registration.addRecipes(TYPE, List.of(RECIPE)); }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()), TYPE);
        registration.addRecipeCatalyst(new ItemStack(AccessPortRegistration.TIME_CUBE.item().get()), TYPE);
    }
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){MultiblockPatternTransfer.register(r,TYPE,()->timeMaterials(),()->new ItemStack(AccessPortRegistration.TIME_CUBE.item().get()));}
    private static java.util.Map<net.minecraft.world.level.block.Block,Integer> timeMaterials(){var counts=new java.util.LinkedHashMap<>(RecursiveTimeEntropyBlueprint.materials());counts.merge(AccessPortRegistration.TIME_CUBE.block().get(),1,Integer::sum);return counts;}
    public static final class Category implements IRecipeCategory<ArrayRecipe> {
        private final IDrawable icon;
        public Category(IDrawable icon) { this.icon = icon; }
        @Override public RecipeType<ArrayRecipe> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("jei.ae2ts.multiblock"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return RecursiveTimeEntropyWidget.WIDTH; }
        @Override public int getHeight() { return RecursiveTimeEntropyWidget.HEIGHT; }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, ArrayRecipe recipe, IFocusGroup focus) {
            // Link R/U on the port and scheduler and U on every building material to this page.
            builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                    .addItemStack(new ItemStack(AccessPortRegistration.TIME_CUBE.item().get()));
            var inputs = builder.addInvisibleIngredients(RecipeIngredientRole.INPUT);
            inputs.addItemStack(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()));

            org.ae2ts.ae2ts.block.TimeCoreAssembly.CORES.stream().filter(e->e!=org.ae2ts.ae2ts.block.TimeCoreRegistration.STABILITY).forEach(e->inputs.addItemStack(new ItemStack(e.item().get())));
            org.ae2ts.ae2ts.block.TimeUnitRegistration.ALL.forEach(e->inputs.addItemStack(new ItemStack(e.item().get())));
            inputs.addItemStack(new ItemStack(org.ae2ts.ae2ts.block.AeUnitRegistration.INSTANT_EXECUTION.item().get()));
            RecursiveTimeEntropyBlueprint.materials().forEach((block,count) -> inputs.addItemStack(new ItemStack(block)));
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder builder, ArrayRecipe recipe,
                IRecipeSlotsView slots, IFocusGroup focus) {
            var widget = new RecursiveTimeEntropyWidget();
            builder.addWidget(widget);
            builder.addGuiEventListener(widget);
        }
        @Override public ResourceLocation getRegistryName(ArrayRecipe recipe) {
            return ResourceLocation.parse("ae2ts:recursive_time_entropy_array");
        }
    }
}
