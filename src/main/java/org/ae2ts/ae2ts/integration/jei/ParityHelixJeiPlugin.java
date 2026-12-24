package org.ae2ts.ae2ts.integration.jei;

import Item.ModItem;
import java.util.List;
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
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.SpatialStructure;

@JeiPlugin
public final class ParityHelixJeiPlugin implements IModPlugin {
    public record StructureRecipe(){}
    public static final RecipeType<StructureRecipe> TYPE=RecipeType.create("ae2ts","parity_left_helix",StructureRecipe.class);
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:parity_left_helix");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(new ItemStack(ParityLeftHelixHubRegistration.ITEM.get()))));}
    @Override public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(new StructureRecipe()));}
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(new ItemStack(ParityLeftHelixHubRegistration.ITEM.get()),TYPE);
        r.addRecipeCatalyst(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()),TYPE);
    }
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){MultiblockPatternTransfer.register(r,TYPE,()->spatialMaterials(),()->new ItemStack(ParityLeftHelixHubRegistration.ITEM.get()));}
    private static java.util.Map<net.minecraft.world.level.block.Block,Integer> spatialMaterials(){var counts=new java.util.LinkedHashMap<>(org.ae2ts.ae2ts.parity.ParityHelixStructure.materials());counts.merge(ParityLeftHelixHubRegistration.BLOCK.get(),1,Integer::sum);return counts;}
    public static final class Category implements IRecipeCategory<StructureRecipe>{
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        @Override public RecipeType<StructureRecipe> getRecipeType(){return TYPE;}
        @Override public Component getTitle(){return Component.translatable("gui.ae2ts.parity_helix.title");}
        @Override public IDrawable getIcon(){return icon;}
        @Override public int getWidth(){return ParityHelixWidget.WIDTH;}
        @Override public int getHeight(){return ParityHelixWidget.HEIGHT;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,StructureRecipe recipe,IFocusGroup focus){
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(ParityLeftHelixHubRegistration.ITEM.get()));
            var inputs=b.addInvisibleIngredients(RecipeIngredientRole.INPUT);
            inputs.addItemStack(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()));
            org.ae2ts.ae2ts.parity.ParityHelixStructure.materials().keySet().forEach(block->inputs.addItemStack(new ItemStack(block)));
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b,StructureRecipe r,IRecipeSlotsView slots,IFocusGroup focus){var widget=new ParityHelixWidget();b.addWidget(widget);b.addGuiEventListener(widget);}
        @Override public ResourceLocation getRegistryName(StructureRecipe r){return getPluginId();}
        private ResourceLocation getPluginId(){return ResourceLocation.parse("ae2ts:parity_left_helix");}
    }
}

