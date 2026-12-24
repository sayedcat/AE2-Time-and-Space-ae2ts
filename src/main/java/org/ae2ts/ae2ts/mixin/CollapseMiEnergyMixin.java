package org.ae2ts.ae2ts.mixin;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.dimension.CollapseRules;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(targets="aztech.modern_industrialization.pipes.electricity.ElectricityNetwork",remap=false)
public abstract class CollapseMiEnergyMixin {
 @Inject(method="tick",at=@At("HEAD"),cancellable=true)
 private void stop(ServerLevel level,CallbackInfo ci){if(CollapseRules.inside(level))ci.cancel();}
}
