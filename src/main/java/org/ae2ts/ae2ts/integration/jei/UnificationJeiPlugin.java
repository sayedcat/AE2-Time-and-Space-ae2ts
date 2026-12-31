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
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.UnificationStructure;

@JeiPlugin
public final class UnificationJeiPlugin implements IModPlugin {
    public record StructureRecipe(){}
    public static final RecipeType<StructureRecipe> TYPE=RecipeType.create("ae2ts","unification_structure",StructureRecipe.class);
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:unification");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.toStack())));}
    @Override public void registerRecipes(IRecipeRegistration r){
        r.addRecipes(TYPE,List.of(new StructureRecipe()));
        r.addIngredientInfo(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.toStack(),mezz.jei.api.constants.VanillaTypes.ITEM_STACK,Component.translatable("jei.ae2ts.bond_breaker.info"));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.toStack(),TYPE);r.addRecipeCatalyst(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()),TYPE);}
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){MultiblockPatternTransfer.register(r,TYPE,()->UnificationStructure.materials(),()->org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.toStack());}
    private static final class Category implements IRecipeCategory<StructureRecipe>{
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        @Override public RecipeType<StructureRecipe> getRecipeType(){return TYPE;}
        @Override public Component getTitle(){return Component.translatable("block.ae2ts.unification_square_controller");}
        @Override public IDrawable getIcon(){return icon;}
        @Override public int getWidth(){return UnificationStructureWidget.WIDTH;}
        @Override public int getHeight(){return UnificationStructureWidget.HEIGHT;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,StructureRecipe recipe,IFocusGroup focus){
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.ITEM.toStack());
            var inputs=b.addInvisibleIngredients(RecipeIngredientRole.INPUT);UnificationStructure.materials().keySet().forEach(block->inputs.addItemStack(new ItemStack(block)));
            UnificationStructure.socketOptions().forEach(block -> inputs.addItemStack(new ItemStack(block)));
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b,StructureRecipe recipe,IRecipeSlotsView slots,IFocusGroup focus){var widget=new UnificationStructureWidget();b.addWidget(widget);b.addGuiEventListener(widget);}
    }
}

