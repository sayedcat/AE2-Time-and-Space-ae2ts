package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.compat.create.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="com.simibubi.create.content.kinetics.base.KineticBlockEntity",remap=false)
public abstract class CreateTimeCrafterSpeedMixin {
    @Inject(method="getSpeed",at=@At("HEAD"),cancellable=true)
    private void taskSpeed(CallbackInfoReturnable<Float> cir){
        if((Object)this instanceof TimeCrafterHost host&&host.ae2ts$timeCrafter().task.provider()!=null)
            cir.setReturnValue(CreateCrafterAccess.maximumSpeed());
    }
}
