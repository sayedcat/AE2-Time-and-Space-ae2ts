package org.ae2ts.ae2ts.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.ae2ts.ae2ts.equipment.parity.ParityWatchClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ParityWatchClientLevelMixin {
    @Shadow private void tickPassenger(Entity vehicle,Entity passenger){throw new AssertionError();}
    @Unique private void ae2ts$tickPlayers(Entity entity){
        for(var passenger:entity.getPassengers()){
            if(passenger instanceof net.minecraft.world.entity.player.Player)tickPassenger(entity,passenger);
            else ae2ts$tickPlayers(passenger);
        }
    }
    @Inject(method="tickNonPassenger",at=@At("HEAD"),cancellable=true)
    private void ae2ts$entity(Entity entity,CallbackInfo ci){if(ParityWatchClient.frozen((ClientLevel)(Object)this,entity)){ae2ts$tickPlayers(entity);ci.cancel();}}
    @Inject(method="tickPassenger",at=@At("HEAD"),cancellable=true)
    private void ae2ts$passenger(Entity vehicle,Entity passenger,CallbackInfo ci){if(ParityWatchClient.frozen((ClientLevel)(Object)this,passenger)){ae2ts$tickPlayers(passenger);ci.cancel();}}
}
