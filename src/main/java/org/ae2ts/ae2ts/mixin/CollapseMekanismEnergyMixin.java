package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.level.Level;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="mekanism.common.content.network.EnergyNetwork",remap=false)
public abstract class CollapseMekanismEnergyMixin {
 @Inject(method="tickEmit",at=@At("HEAD"),cancellable=true)
 private void stop(long amount,CallbackInfoReturnable<Long> ci){try{
  var level=(Level)this.getClass().getMethod("getWorld").invoke(this);if(CollapseRules.inside(level))ci.setReturnValue(0L);
 }catch(ReflectiveOperationException ex){throw new IllegalStateException("Cannot locate Mekanism energy network world",ex);}}
}
