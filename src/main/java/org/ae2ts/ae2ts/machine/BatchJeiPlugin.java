package org.ae2ts.ae2ts.machine;

import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class BatchJeiPlugin implements IModPlugin {
    private static final Map<String,RecipeType<BatchRecipe>> TYPES=Map.of(
            "injector",RecipeType.create("ae2ts","batch_injector",BatchRecipe.class),
            "engraver",RecipeType.create("ae2ts","batch_engraver",BatchRecipe.class),
            "assembly",RecipeType.create("ae2ts","batch_assembly",BatchRecipe.class));
    public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:batch_recipes");}
    private static ItemStack icon(String key){return switch(key){
        case "injector"->new ItemStack(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.get());
        case "engraver"->new ItemStack(org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.ITEM.get());
        default->new ItemStack(org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.ITEM.get());};}
    public void registerCategories(IRecipeCategoryRegistration r){for(var key:List.of("injector","engraver","assembly"))r.addRecipeCategories(new Category(key,r.getJeiHelpers().getGuiHelper(),r.getJeiHelpers().getIngredientManager().getIngredientRenderer(mezz.jei.api.constants.VanillaTypes.ITEM_STACK)));}
    public void registerRecipes(IRecipeRegistration r){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        for(var e:TYPES.entrySet()){
            r.addRecipes(e.getValue(),TierRecipeCatalog.localViews(level,e.getKey(),true));
        }
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){TYPES.forEach((key,type)->{for(int tier=MachineTier.level(key);tier<=5;tier++)r.addRecipeCatalyst(MachineJeiPresentation.icon(tier),type);});}
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration r){
        for(var type:TYPES.values())r.addRecipeTransferHandler(new CountedPatternTransfer<>(type,recipe->{
            var inputs=new ArrayList<List<appeng.api.stacks.GenericStack>>();
            for(var in:recipe.inputs())inputs.add(Arrays.stream(in.ingredient().getItems()).map(s->new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(s),in.count())).toList());
            return inputs;
        },recipe->List.of(new appeng.api.stacks.GenericStack(appeng.api.stacks.AEItemKey.of(recipe.result()),recipe.result().getCount()))),type);
    }
    private static final class Category implements IRecipeCategory<BatchRecipe>{
        final String key;final IDrawable icon,arrow;
        final mezz.jei.api.ingredients.IIngredientRenderer<ItemStack> countedRenderer;
        Category(String key,IGuiHelper h,mezz.jei.api.ingredients.IIngredientRenderer<ItemStack> renderer){this.key=key;icon=h.createDrawableItemStack(BatchJeiPlugin.icon(key));arrow=key.equals("engraver")?new org.ae2ts.ae2ts.client.RecipeWorkIndicator(h):h.createAnimatedRecipeArrow(80);
            countedRenderer=new mezz.jei.api.ingredients.IIngredientRenderer<>(){
                public void render(GuiGraphics graphics,ItemStack stack){renderer.render(graphics,stack.copyWithCount(1));}
                public List<Component> getTooltip(ItemStack stack,net.minecraft.world.item.TooltipFlag flag){return renderer.getTooltip(stack,flag);}
            };
        }
        public RecipeType<BatchRecipe> getRecipeType(){return TYPES.get(key);}
        public Component getTitle(){return BatchJeiPlugin.icon(key).getHoverName();}
        public IDrawable getIcon(){return icon;}
        public int getWidth(){return 190;}public int getHeight(){return 102;}
        public void setRecipe(IRecipeLayoutBuilder b,BatchRecipe r,IFocusGroup f){
            for(int i=0;i<r.inputs().size();i++){
                var in=r.inputs().get(i);var items=Arrays.stream(in.ingredient().getItems()).map(s->s.copyWithCount(in.count())).toList();
                b.addInputSlot(3+i%3*18,CompactRecipeLayout.top(r.inputs().size(),3)+i/3*18).setStandardSlotBackground().addItemStacks(items)
                        .setCustomRenderer(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,countedRenderer)
                        .setOverlay(CompactRecipeLayout.count(in.count()),0,0)
                        .addTooltipCallback((view,tooltip)->tooltip.add(Component.literal(Integer.toString(in.count()))));
            }
            b.addOutputSlot(132,35).setStandardSlotBackground().addItemStack(r.result());
        }
        public void draw(BatchRecipe r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
            if(key.equals("engraver"))arrow.draw(g,80,27);
            else arrow.draw(g,88,35);
            MachineJeiPresentation.draw(g,MachineTier.level(key),r.ticks(),r.energy(),r.time(),getWidth());
        }
    }
}
