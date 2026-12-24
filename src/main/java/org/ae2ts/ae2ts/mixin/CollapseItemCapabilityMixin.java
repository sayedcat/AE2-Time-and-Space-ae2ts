package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.*;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=ItemCapability.class,remap=false)
public abstract class CollapseItemCapabilityMixin {
 @Inject(method="getCapability",at=@At("RETURN"),cancellable=true)
 private void protect(ItemStack stack,Object context,CallbackInfoReturnable<Object> ci){
  if(ci.getReturnValue() instanceof CollapseRules.NativeItemEnergyGuard guard){guard.ae2ts$bindEnergyItem(stack);return;}
  ci.setReturnValue(CollapseRules.protect((BaseCapability<?,?>)(Object)this,ci.getReturnValue(),()->CollapseRules.itemBlocked(stack)));
 }
}
