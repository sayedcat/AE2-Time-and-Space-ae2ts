package org.ae2ts.ae2ts.mixin;

import appeng.me.GridNode;
import appeng.api.networking.IGridNode;
import appeng.api.networking.pathing.ChannelMode;
import org.ae2ts.ae2ts.fiber.OpticalFiberPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GridNode.class)
public abstract class OpticalFiberChannelsMixin {
    @Inject(method="getMaxChannels", at=@At("RETURN"), cancellable=true)
    private void limit(CallbackInfoReturnable<Integer> cir) {
        var node=(IGridNode)(Object)this;
        if(node.getOwner() instanceof OpticalFiberPart fiber
                && node.getGrid().getPathingService().getChannelMode()!=ChannelMode.INFINITE)
            cir.setReturnValue(Math.min(cir.getReturnValue(), fiber.channelCapacity()));
    }
}
