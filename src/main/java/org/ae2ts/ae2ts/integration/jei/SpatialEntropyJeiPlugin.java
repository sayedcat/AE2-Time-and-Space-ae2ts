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
public final class SpatialEntropyJeiPlugin implements IModPlugin {
    public record StructureRecipe(){}
    public static final RecipeType<StructureRecipe> TYPE=RecipeType.create("ae2ts","progressive_spatial_entropy",StructureRecipe.class);
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:progressive_spatial_entropy");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(new ItemStack(AccessPortRegistration.SPATIAL_GEOMETRY.item().get()))));}
    @Override public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(new StructureRecipe()));}
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(new ItemStack(AccessPortRegistration.SPATIAL_GEOMETRY.item().get()),TYPE);
        r.addRecipeCatalyst(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()),TYPE);
    }
    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){MultiblockPatternTransfer.register(r,TYPE,()->spatialMaterials(),()->new ItemStack(AccessPortRegistration.SPATIAL_GEOMETRY.item().get()));}
    private static java.util.Map<net.minecraft.world.level.block.Block,Integer> spatialMaterials(){var counts=new java.util.LinkedHashMap<>(SpatialStructure.materials());counts.merge(AccessPortRegistration.SPATIAL_GEOMETRY.block().get(),1,Integer::sum);counts.merge(AeUnitRegistration.SPACETIME_PATTERN.block().get(),68,Integer::sum);return counts;}
    public static final class Category implements IRecipeCategory<StructureRecipe>{
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        @Override public RecipeType<StructureRecipe> getRecipeType(){return TYPE;}
        @Override public Component getTitle(){return Component.translatable("gui.ae2ts.spatial.title");}
        @Override public IDrawable getIcon(){return icon;}
        @Override public int getWidth(){return SpatialEntropyWidget.WIDTH;}
        @Override public int getHeight(){return SpatialEntropyWidget.HEIGHT;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,StructureRecipe recipe,IFocusGroup focus){
            b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(AccessPortRegistration.SPATIAL_GEOMETRY.item().get()));
            var inputs=b.addInvisibleIngredients(RecipeIngredientRole.INPUT);
            inputs.addItemStack(new ItemStack(ModItem.STRUCTURE_SCHEDULER.get()));
            SpatialStructure.materials().keySet().forEach(block->inputs.addItemStack(new ItemStack(block)));
            AeUnitRegistration.ALL.stream().filter(entry->entry!=AeUnitRegistration.INSTANT_EXECUTION)
                    .forEach(entry->inputs.addItemStack(new ItemStack(entry.block().get())));
            
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b,StructureRecipe r,IRecipeSlotsView slots,IFocusGroup focus){var widget=new SpatialEntropyWidget();b.addWidget(widget);b.addGuiEventListener(widget);}
        @Override public ResourceLocation getRegistryName(StructureRecipe r){return getPluginId();}
        private ResourceLocation getPluginId(){return ResourceLocation.parse("ae2ts:progressive_spatial_entropy");}
    }
}

