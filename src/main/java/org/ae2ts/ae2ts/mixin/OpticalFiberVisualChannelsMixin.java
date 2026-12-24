package org.ae2ts.ae2ts.mixin;

import appeng.parts.networking.CablePart;
import appeng.api.networking.pathing.ChannelMode;
import org.ae2ts.ae2ts.fiber.OpticalFiberPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CablePart.class)
public abstract class OpticalFiberVisualChannelsMixin {
    @Inject(method="getVisualChannels",at=@At("RETURN"),cancellable=true)
    private void display(int channels,CallbackInfoReturnable<Byte> cir) {
        if((Object)this instanceof OpticalFiberPart fiber) {
            var part=(CablePart)(Object)this;var node=part.getGridNode();
            if(node==null)return;
            int used=node.getGrid().getPathingService().getChannelMode()==ChannelMode.INFINITE
                    ? (channels>0?fiber.channelCapacity():0) : Math.min(channels,fiber.channelCapacity());
            // Native dense rendering divides by four before drawing one indicator per channel.
            cir.setReturnValue((byte)(used*(fiber.channelCapacity()==8?4:1)));
        }
    }
}
