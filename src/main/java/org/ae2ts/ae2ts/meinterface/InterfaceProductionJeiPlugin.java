package org.ae2ts.ae2ts.meinterface;

import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

@JeiPlugin
public final class InterfaceProductionJeiPlugin implements IModPlugin {
 public static final RecipeType<InterfaceProductionRecipe> TYPE=RecipeType.create("ae2ts","interface_production",InterfaceProductionRecipe.class);
 public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:interface_production");}
 static ItemStack icon(int tier,boolean part){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2ts:me_"+List.of("time","catchup","surpass").get(tier)+"_interface"+(part?"_part":""))));}
 public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper().createDrawableItemStack(icon(0,true))));}
 public void registerRecipes(IRecipeRegistration r){var l=Minecraft.getInstance().level;if(l!=null)r.addRecipes(TYPE,InterfaceProductionRecipes.all(l).stream().map(h->h.value()).filter(recipe->recipe.tier()==0).toList());}
 public void registerRecipeCatalysts(IRecipeCatalystRegistration r){for(boolean p:new boolean[]{false,true})r.addRecipeCatalyst(icon(0,p),TYPE);}
 static final class Category implements IRecipeCategory<InterfaceProductionRecipe>{
  final IDrawable icon;Category(IDrawable icon){this.icon=icon;}
  public RecipeType<InterfaceProductionRecipe> getRecipeType(){return TYPE;}
  public Component getTitle(){return Component.translatable("jei.ae2ts.interface_production");}
  public IDrawable getIcon(){return icon;}public int getWidth(){return 210;}public int getHeight(){return 140;}
  public void setRecipe(IRecipeLayoutBuilder b,InterfaceProductionRecipe r,IFocusGroup f){
   b.addSlot(RecipeIngredientRole.CATALYST,2,2).addItemStacks(r.form().equals("both")?List.of(icon(r.tier(),false),icon(r.tier(),true)):List.of(icon(r.tier(),r.form().equals("part"))));
   var targets=new ArrayList<ItemStack>();
   for(var block:BuiltInRegistries.BLOCK)if(!r.targets().isEmpty()&&r.target(block.defaultBlockState())&&block.asItem()!=Items.AIR)targets.add(new ItemStack(block));
   if(!targets.isEmpty())b.addSlot(RecipeIngredientRole.CATALYST,40,2).setStandardSlotBackground().addItemStacks(targets);
   var products=r.products(List.of());
   for(int i=0;i<products.size();i++)b.addOutputSlot(2+i%10*20,32+i/10*20).setStandardSlotBackground().addItemStack(products.get(i).toStack())
     .addTooltipCallback((v,t)->t.add(Component.translatable("jei.ae2ts.production_amount",r.amount())));
  }
  public void draw(InterfaceProductionRecipe r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){
   var font=Minecraft.getInstance().font;
   g.drawString(font,Component.translatable("jei.ae2ts.kind."+r.kind()),66,6,0x444444,false);
   g.drawString(font,Component.translatable(r.kind().equals("collapse_time")?"jei.ae2ts.production_time":r.kind().equals("ores")?"jei.ae2ts.production_fill":"jei.ae2ts.production_amount",r.amount()),2,76,0x444444,false);
   g.drawString(font,Component.translatable("jei.ae2ts.production_cost",r.timeMb(),r.interval()),2,89,0x444444,false);
   if(r.results().isEmpty()&&!r.kind().equals("collapse_time"))g.drawString(font,Component.translatable("jei.ae2ts.dynamic_products"),2,43,0x666666,false);
   if(r.markerPerItem()>0)g.drawString(font,Component.translatable("jei.ae2ts.production_marker",r.markerPerItem()*r.amount()),2,102,0x994444,false);
   if(r.kind().equals("ores")||r.kind().equals("collapse_time"))g.drawString(font,Component.translatable(r.kind().equals("ores")?"jei.ae2ts.infinity_ores":"jei.ae2ts.collapse_only"),2,119,0x666666,false);
  }
 }
}
