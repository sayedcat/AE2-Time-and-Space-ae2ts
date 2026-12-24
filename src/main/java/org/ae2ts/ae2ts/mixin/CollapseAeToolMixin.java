package org.ae2ts.ae2ts.mixin;
import appeng.items.tools.powered.powersink.AEBasePoweredItem;
import appeng.api.config.Actionable;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AEBasePoweredItem.class)
public abstract class CollapseAeToolMixin {
 @Inject(method="extractAEPower",at=@At("HEAD"),cancellable=true)
 private void extract(ItemStack stack,double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(CollapseRules.itemBlocked(stack))ci.setReturnValue(0.0);}
 @Inject(method="injectAEPower",at=@At("HEAD"),cancellable=true)
 private void inject(ItemStack stack,double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(CollapseRules.itemBlocked(stack))ci.setReturnValue(amount);}
}
