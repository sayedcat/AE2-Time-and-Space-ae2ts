package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.ae2ts.ae2ts.vector.VectorAirBridge;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="me.desht.pneumaticcraft.common.block.entity.AbstractAirHandlingBlockEntity",remap=false)
public abstract class PneumaticVectorConnectionMixin {
    @Inject(method="hasNoConnectedAirHandlers",at=@At("RETURN"),cancellable=true)
    private void connected(CallbackInfoReturnable<Boolean> cir){
        if(cir.getReturnValue() && VectorAirBridge.connected((BlockEntity)(Object)this))cir.setReturnValue(false);
    }
}
