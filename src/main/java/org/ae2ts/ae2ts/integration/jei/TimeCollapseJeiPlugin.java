package org.ae2ts.ae2ts.integration.jei;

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
import org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration;
import org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure;
import org.ae2ts.ae2ts.equipment.gravity.GravitySlingshotRegistration;

@JeiPlugin
public final class TimeCollapseJeiPlugin implements IModPlugin {
    public record StructureRecipe() {}
    public static final RecipeType<StructureRecipe> TYPE=RecipeType.create("ae2ts","time_collapse_structure",StructureRecipe.class);
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:time_collapse_structure");}
    @Override public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(LuxCrystalBlockRegistration.ITEM.toStack())));}
    @Override public void registerRecipes(IRecipeRegistration r){r.addRecipes(TYPE,List.of(new StructureRecipe()));}
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        r.addRecipeCatalyst(LuxCrystalBlockRegistration.ITEM.toStack(),TYPE);
        r.addRecipeCatalyst(new ItemStack(org.ae2ts.ae2ts.Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get()),TYPE);
        r.addRecipeCatalyst(GravitySlingshotRegistration.ITEM.toStack(),TYPE);
        r.addRecipeCatalyst(appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack(),TYPE);
    }
    private static final class Category implements IRecipeCategory<StructureRecipe> {
        private final IDrawable icon;
        Category(IDrawable icon){this.icon=icon;}
        @Override public RecipeType<StructureRecipe> getRecipeType(){return TYPE;}
        @Override public Component getTitle(){return Component.translatable("jei.ae2ts.collapse.title");}
        @Override public IDrawable getIcon(){return icon;}
        @Override public int getWidth(){return TimeCollapseStructureWidget.WIDTH;}
        @Override public int getHeight(){return TimeCollapseStructureWidget.HEIGHT;}
        @Override public void setRecipe(IRecipeLayoutBuilder b,StructureRecipe recipe,IFocusGroup focus){
            int y=42;
            for(var material:TimeCollapsePortalStructure.materials().entrySet()){
                b.addSlot(RecipeIngredientRole.INPUT,240,y).addItemStack(new ItemStack(material.getKey(),material.getValue()));y+=35;
            }
            b.addSlot(RecipeIngredientRole.CATALYST,240,125).addItemStack(GravitySlingshotRegistration.ITEM.toStack());
            b.addSlot(RecipeIngredientRole.CATALYST,240,162).addItemStack(appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack());
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b,StructureRecipe recipe,IRecipeSlotsView slots,IFocusGroup focus){
            var widget=new TimeCollapseStructureWidget();b.addWidget(widget);b.addGuiEventListener(widget);
        }
    }
}
