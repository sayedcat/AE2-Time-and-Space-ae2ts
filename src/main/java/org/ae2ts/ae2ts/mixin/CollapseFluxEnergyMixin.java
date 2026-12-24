package org.ae2ts.ae2ts.mixin;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Pseudo @Mixin(targets="sonar.fluxnetworks.common.device.TileFluxDevice",remap=false)
public abstract class CollapseFluxEnergyMixin {
 @Inject(method="connect",at=@At("HEAD"),cancellable=true)
 private void stop(CallbackInfoReturnable<Boolean> ci){if(CollapseRules.inside(((BlockEntity)(Object)this).getLevel()))ci.setReturnValue(false);}
}
