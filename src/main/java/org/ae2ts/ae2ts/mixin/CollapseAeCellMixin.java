package org.ae2ts.ae2ts.mixin;
import appeng.blockentity.networking.EnergyCellBlockEntity;
import appeng.api.config.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin({EnergyCellBlockEntity.class,appeng.blockentity.networking.CreativeEnergyCellBlockEntity.class})
public abstract class CollapseAeCellMixin {
 @Inject(method="extractAEPower",at=@At("HEAD"),cancellable=true)
 private void extract(CallbackInfoReturnable<Double> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(0.0);}
 @Inject(method="injectAEPower",at=@At("HEAD"),cancellable=true)
 private void inject(double amount,Actionable mode,CallbackInfoReturnable<Double> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(amount);}
}
