package org.ae2ts.ae2ts.mixin;

import org.ae2ts.ae2ts.upgrade.HyperspacetimeCard;
import org.ae2ts.ae2ts.crafting.MachineReflection;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo @Mixin(targets="com.lumina.ae2_gvt.blockentities.GravityFactoryBlockEntity$Buffer",remap=false)
public abstract class HyperGravityBufferMixin {
    @Shadow private long stored;
    @Inject(method="capacity",at=@At("RETURN"),cancellable=true,require=1)
    private void ae2ts$capacity(CallbackInfoReturnable<Long> ci){
        var host=MachineReflection.get(this,"this$0");
        long capacity=ci.getReturnValue();
        if(HyperspacetimeCard.installed(host))capacity=Math.max(capacity,(long)Integer.MAX_VALUE*((Number)MachineReflection.call(host,"parallel")).longValue());
        ci.setReturnValue(Math.max(stored,capacity));
    }
}
