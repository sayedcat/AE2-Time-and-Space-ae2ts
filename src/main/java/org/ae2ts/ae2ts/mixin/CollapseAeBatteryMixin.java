package org.ae2ts.ae2ts.mixin;
import appeng.blockentity.powersink.AEBasePoweredBlockEntity;
import appeng.api.config.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(AEBasePoweredBlockEntity.class)
public abstract class CollapseAeBatteryMixin {
 @Inject(method="extractAEPower",at=@At("HEAD"),cancellable=true)
 private void extract(CallbackInfoReturnable<Double> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(0.0);}
 @Inject(method="injectAEPower",at=@At("HEAD"),cancellable=true)
 private void inject(double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(amount);}
 @Inject(method="injectExternalPower",at=@At("HEAD"),cancellable=true)
 private void external(PowerUnit unit,double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(amount);}
}
