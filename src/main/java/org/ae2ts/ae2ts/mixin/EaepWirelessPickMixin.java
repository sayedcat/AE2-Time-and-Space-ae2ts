package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.Minecraft;
import org.ae2ts.ae2ts.client.EaepWirelessPick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=Minecraft.class, priority=900)
public abstract class EaepWirelessPickMixin {
    @Inject(method="pickBlock",at=@At("HEAD"),cancellable=true)
    private void ae2ts$wirelessPick(CallbackInfo ci) {
        if (EaepWirelessPick.pick((Minecraft)(Object)this)) ci.cancel();
    }
}
