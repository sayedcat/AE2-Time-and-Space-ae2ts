package org.ae2ts.ae2ts.mixin;
import appeng.menu.me.common.MEStorageMenu;
import appeng.api.stacks.AEKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=MEStorageMenu.class,remap=false)
public abstract class MemoryTerminalCraftablesMixin {
 @Inject(method="getCraftablesFromGrid",at=@At("RETURN"),cancellable=true)
 private void memories(CallbackInfoReturnable<java.util.Set<AEKey>> cir){
  var menu=(MEStorageMenu)(Object)this;
  if(org.ae2ts.ae2ts.crafting.memory.MemoryCrafting.supported(menu)&&menu.getGridNode()!=null&&menu.getGridNode().isActive()&&menu.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player){
   org.ae2ts.ae2ts.crafting.memory.RecipeMemory.prune(player,menu.getGridNode().getGrid().getCraftingService());
   var craftables=new java.util.HashSet<>(cir.getReturnValue());
   craftables.addAll(org.ae2ts.ae2ts.crafting.memory.RecipeMemory.recipes(player).keySet());
   cir.setReturnValue(craftables);
  }
 }
}
