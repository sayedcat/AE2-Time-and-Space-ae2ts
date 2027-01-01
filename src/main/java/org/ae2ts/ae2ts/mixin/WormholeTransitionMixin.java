package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import org.ae2ts.ae2ts.wormhole.client.WormholeClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class WormholeTransitionMixin {
    // Vanilla otherwise clears the camera and forces an extra loading frame mid-respawn.
    @Inject(method="updateScreenAndTick",at=@At("HEAD"),cancellable=true)
    private void ae2ts$skipWormholeLoadingFrame(Screen screen, CallbackInfo ci) {
        if (screen instanceof ReceivingLevelScreen && WormholeClient.changingDimension()) ci.cancel();
    }
}
