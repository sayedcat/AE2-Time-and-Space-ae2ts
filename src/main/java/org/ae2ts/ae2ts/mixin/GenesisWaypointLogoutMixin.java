package org.ae2ts.ae2ts.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.ae2ts.ae2ts.genesis.GenesisClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(Minecraft.class)
public abstract class GenesisWaypointLogoutMixin {
    @Inject(method="disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V",at=@At("HEAD"))
    private void capture(Screen screen,boolean transferring,CallbackInfo ci){GenesisClient.beforeDisconnect();}
}
