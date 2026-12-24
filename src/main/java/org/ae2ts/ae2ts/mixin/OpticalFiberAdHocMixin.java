package org.ae2ts.ae2ts.mixin;

import appeng.me.Grid;
import appeng.api.networking.pathing.ChannelMode;
import appeng.me.service.PathingService;
import appeng.me.service.AdHocNetworkError;
import org.ae2ts.ae2ts.fiber.OpticalFiberPart;
import org.ae2ts.ae2ts.fiber.OpticalLightNetwork;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PathingService.class)
public abstract class OpticalFiberAdHocMixin {
    @Shadow @Final private Grid grid;
    @Shadow private AdHocNetworkError adHocNetworkError;
    @Inject(method="calculateAdHocChannels",at=@At("RETURN"),cancellable=true)
    private void limit(CallbackInfoReturnable<Integer> cir) {
        if(OpticalLightNetwork.restricted(grid)&&!OpticalLightNetwork.of(grid).illuminated(grid)){
            cir.setReturnValue(0);return;
        }
        if(grid.getPathingService().getChannelMode()==ChannelMode.INFINITE)return;
        int used=cir.getReturnValue();
        for(var node:grid.getNodes())if(node.getOwner() instanceof OpticalFiberPart fiber && used>fiber.channelCapacity()) {
            adHocNetworkError=AdHocNetworkError.TOO_MANY_CHANNELS;
            cir.setReturnValue(0);return;
        }
    }
}
