package org.ae2ts.ae2ts.mixin;

import appeng.me.InWorldGridNode;
import appeng.api.networking.IGridNode;
import org.ae2ts.ae2ts.fiber.OpticalLightNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InWorldGridNode.class)
public abstract class CollapseOpticalConnectionMixin {
    @Inject(method="hasCompatibleColor",at=@At("RETURN"),cancellable=true)
    private void optical(IGridNode other,CallbackInfoReturnable<Boolean> cir){
        if(cir.getReturnValue()&&!OpticalLightNetwork.worldConnectionAllowed((IGridNode)(Object)this,other))cir.setReturnValue(false);
    }
}
