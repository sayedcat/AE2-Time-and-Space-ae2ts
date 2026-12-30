package org.ae2ts.ae2ts.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="mezz.jei.gui.overlay.elements.IngredientBookmarkElement",remap=false)
public abstract class MemoryBookmarkOverlayMixin {
 @Shadow public abstract mezz.jei.api.ingredients.ITypedIngredient<?> getTypedIngredient();
 @Shadow public abstract java.util.Optional<?> getBookmark();
 @Inject(method="createRenderOverlay",at=@At("RETURN"),cancellable=true,require=0)
 private void memoryBorder(CallbackInfoReturnable<mezz.jei.api.gui.drawable.IDrawable> cir){
  if(!(getBookmark().orElse(null) instanceof org.ae2ts.ae2ts.integration.jei.MemoryBookmark memory))return;
  var id=memory.ae2ts$recipe();
  if(id==null)return;
  var stack=getTypedIngredient().getItemStack().orElse(null);
  if(stack==null)return;
  var original=cir.getReturnValue();
  cir.setReturnValue(new mezz.jei.api.gui.drawable.IDrawable(){
   public int getWidth(){return 16;}
   public int getHeight(){return 16;}
   public void draw(net.minecraft.client.gui.GuiGraphics g,int x,int y){
    if(original!=null)original.draw(g,x,y);
    if(org.ae2ts.ae2ts.integration.jei.RecipeMemoryJeiPlugin.remembered(id,stack))
     org.ae2ts.ae2ts.integration.jei.RecipeMemoryJeiPlugin.BORDER.draw(g,x,y);
   }
  });
 }
}
