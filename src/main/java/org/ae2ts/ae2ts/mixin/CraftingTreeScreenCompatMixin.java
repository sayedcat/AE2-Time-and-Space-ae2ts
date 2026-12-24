package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import org.ae2ts.ae2ts.crafting.amount.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** AE2CT's recursive long-only renderer cannot represent cyclic or symbolic orders. */
@Mixin(value=AEBaseScreen.class,remap=false)
public abstract class CraftingTreeScreenCompatMixin {
 @Inject(method="switchToScreen",at=@At("HEAD"),cancellable=true)
 private void safeTree(AEBaseScreen<?> destination,CallbackInfo ci){
  if(!destination.getClass().getName().equals("com.neuvillette.ae2ct.gui.CraftingTreeScreen"))return;
  if((Object)this instanceof CraftConfirmScreen parent&&parent.getMenu().getPlan() instanceof ExactPlanSummary exact
    &&!CraftingTreeCompat.nativeTreeSafe(exact)){
   ci.cancel();parent.switchToScreen(new CycleGraphScreen(parent,exact.cycles()));
  }
 }
}
