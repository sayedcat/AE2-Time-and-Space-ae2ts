package org.ae2ts.ae2ts.integration.jei;

import java.util.List;
import Item.ModItem;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration;
import org.ae2ts.ae2ts.hollow.HollowStructure;

@JeiPlugin
public final class HollowJeiPlugin implements IModPlugin {
    public record StructureRecipe(){}
    public static final RecipeType<StructureRecipe> TYPE=RecipeType.create("ae2ts","hollow_dimension_structure",StructureRecipe.class);
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:hollow_dimension");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(GeometricDeconstructionCubeRegistration.ITEM.toStack())));}
    @Override public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(new StructureRecipe()));}
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(GeometricDeconstructionCubeRegistration.ITEM.toStack(),TYPE);r.addRecipeCatalyst(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()),TYPE);}
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){MultiblockPatternTransfer.register(r,TYPE,()->HollowStructure.materials(),()->GeometricDeconstructionCubeRegistration.ITEM.toStack());}
    private static final class Category implements IRecipeCategory<StructureRecipe>{
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        @Override public RecipeType<StructureRecipe> getRecipeType(){return TYPE;}
        @Override public Component getTitle(){return Component.translatable("jei.ae2ts.hollow.title");}
        @Override public IDrawable getIcon(){return icon;}
        @Override public int getWidth(){return (int)Math.ceil(HollowStructureWidget.WIDTH*HollowStructureWidget.fitScale());}
        @Override public int getHeight(){return (int)Math.ceil(HollowStructureWidget.HEIGHT*HollowStructureWidget.fitScale());}
        @Override public void setRecipe(IRecipeLayoutBuilder b,StructureRecipe recipe,IFocusGroup focus){
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(GeometricDeconstructionCubeRegistration.ITEM.toStack());
            var inputs=b.addInvisibleIngredients(RecipeIngredientRole.INPUT);HollowStructure.materials().keySet().forEach(block->inputs.addItemStack(new ItemStack(block)));
            inputs.addItemStack(org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration.EXTENDED_ITEM.toStack());
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b,StructureRecipe recipe,IRecipeSlotsView slots,IFocusGroup focus){var widget=HollowStructureWidget.forJei();b.addWidget(widget);b.addGuiEventListener(widget);}
    }
}
