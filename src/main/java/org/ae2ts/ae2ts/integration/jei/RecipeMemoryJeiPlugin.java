package org.ae2ts.ae2ts.integration.jei;

import java.util.List;
import mezz.jei.api.*;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.buttons.*;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.ae2ts.ae2ts.crafting.memory.MemoryClient;
import org.ae2ts.ae2ts.crafting.memory.MemoryNetwork;

@JeiPlugin
public final class RecipeMemoryJeiPlugin implements IModPlugin {
 private static IJeiRuntime runtime;
 public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:recipe_memory");}
 public static boolean remembered(ResourceLocation recipe,ItemStack stack){
  return MemoryClient.remembered(recipe,stack);
 }

 private static ItemStack displayed(IRecipeLayoutDrawable<?> layout) {
  var slots=layout.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.OUTPUT);
  return slots.size()==1 ? slots.getFirst().getDisplayedItemStack().orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
 }

 private static List<ItemStack> inputs(IRecipeLayoutDrawable<?> layout, CraftingRecipe recipe) {
  var slots=layout.getRecipeSlotsView().getSlotViews(RecipeIngredientRole.INPUT);
  var shown=slots.stream().map(s->s.getDisplayedItemStack().map(i->i.copyWithCount(1)).orElse(ItemStack.EMPTY)).toList();
  if(shown.size()==9)return shown;
  // Some crafting extensions only expose nonempty slots, in recipe order.
  var choices=shown.stream().filter(s->!s.isEmpty()).iterator();
  var grid=appeng.util.CraftingRecipeUtil.ensure3by3CraftingMatrix(recipe);
  return grid.stream().map(i->i.isEmpty()||!choices.hasNext()?ItemStack.EMPTY:choices.next()).toList();
 }

 public void onRuntimeAvailable(IJeiRuntime value){runtime=value;}
 public void registerAdvanced(IAdvancedRegistration registration){registration.addRecipeButtonFactory(new IRecipeButtonControllerFactory(){
  public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> layout){
   if(!(layout.getRecipe() instanceof RecipeHolder<?> holder)||!(holder.value() instanceof CraftingRecipe crafting)||!crafting.canCraftInDimensions(3,3))return null;
   return new IIconButtonController(){
    public void initState(IButtonState state){state.setIcon(EYE);}
    public void updateState(IButtonState state){
     var output=displayed(layout);
     state.setForcePressed(remembered(holder.id(),output));
     state.setActive(Minecraft.getInstance().player!=null&&!output.isEmpty());
    }
    public void getTooltips(mezz.jei.api.gui.builder.ITooltipBuilder tooltip){tooltip.add(Component.literal("记忆配方：在合成终端中按记忆路径链式手动合成"));}
    public boolean onPress(mezz.jei.api.gui.inputs.IJeiUserInput input){
     if(!input.getKey().equals(com.mojang.blaze3d.platform.InputConstants.Type.MOUSE.getOrCreate(0)))return false;
     if(input.isSimulate())return true;
     var level=Minecraft.getInstance().level;
     var output=displayed(layout).copy();
     if(level==null||output.isEmpty())return false;
     var actual=level.getRecipeManager().byKey(holder.id()).orElse(null);
     if(actual==null||!(actual.value() instanceof CraftingRecipe recipe))return false;
     List<ItemStack> samples=List.of();
     if(!ItemStack.matches(output,recipe.getResultItem(level.registryAccess()))){
      samples=inputs(layout,recipe);
      var grid=CraftingInput.of(3,3,samples);
      if(!recipe.matches(grid,level)||!ItemStack.matches(output,recipe.assemble(grid,level.registryAccess())))return false;
     }
     boolean remove=remembered(holder.id(),output);
     net.neoforged.neoforge.network.PacketDistributor.sendToServer(new MemoryNetwork.Toggle(holder.id(),output,samples));
     if(!remove&&runtime!=null){
      runtime.getIngredientManager().createTypedIngredient(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,output)
        .ifPresent(i->MemoryBookmark.add(runtime.getBookmarkManager(),i,holder.id()));
     }
     return true;
    }
   };
  }
 });}
 public static final IDrawable BORDER=new IDrawable(){public int getWidth(){return 16;}public int getHeight(){return 16;}public void draw(GuiGraphics g,int x,int y){g.fill(x-1,y-1,x+17,y+1,0xffd9c783);g.fill(x-1,y+15,x+17,y+17,0xff8b7aa6);g.fill(x-1,y,x+1,y+16,0xffd9c783);g.fill(x+15,y,x+17,y+16,0xff8b7aa6);g.fill(x+11,y+11,x+16,y+16,0xffece2b4);}};
 private static final IDrawable EYE=new IDrawable(){public int getWidth(){return 12;}public int getHeight(){return 12;}public void draw(GuiGraphics g,int x,int y){g.fill(x+1,y+4,x+11,y+8,0xffd9dde9);g.fill(x+3,y+2,x+9,y+10,0xffd9dde9);g.fill(x+4,y+3,x+8,y+9,0xff696080);g.fill(x+5,y+4,x+7,y+8,0xff212638);g.fill(x+5,y+4,x+6,y+5,0xffb9f3ff);}};
}
