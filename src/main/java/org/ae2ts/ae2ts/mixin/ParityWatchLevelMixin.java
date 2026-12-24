package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.ae2ts.ae2ts.equipment.parity.ParityWatchState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ParityWatchLevelMixin {
    @Shadow private void tickPassenger(Entity vehicle,Entity passenger){throw new AssertionError();}
    @Unique private void ae2ts$tickPlayerPassengers(Entity vehicle){
        for(var passenger:vehicle.getPassengers()){
            if(passenger instanceof Player)tickPassenger(vehicle,passenger);
            else ae2ts$tickPlayerPassengers(passenger);
        }
    }
    @WrapOperation(method={"tick","tickTime","advanceWeatherCycle"},at=@At(value="INVOKE",target="Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean ae2ts$watchRule(net.minecraft.world.level.GameRules rules,net.minecraft.world.level.GameRules.Key<net.minecraft.world.level.GameRules.BooleanValue> key,Operation<Boolean> original){
        var state=ParityWatchState.get((ServerLevel)(Object)this);
        if(state.activated()){
            if(key==net.minecraft.world.level.GameRules.RULE_DAYLIGHT)return state.daylight();
            if(key==net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE)return state.weather();
        }
        return original.call(rules,key);
    }
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private void ae2ts$sleepDay(ServerLevel level,long time,Operation<Void> original){if(ParityWatchState.get(level).daylight())original.call(level,time);}
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;resetWeatherCycle()V"))
    private void ae2ts$sleepWeather(ServerLevel level,Operation<Void> original){if(ParityWatchState.get(level).weather())original.call(level);}
    @Inject(method="advanceWeatherCycle",at=@At("HEAD"),cancellable=true)
    private void ae2ts$weather(CallbackInfo ci){if(!ParityWatchState.get((ServerLevel)(Object)this).weather())ci.cancel();}
    @Inject(method="tickNonPassenger",at=@At("HEAD"),cancellable=true)
    private void ae2ts$entity(Entity entity,CallbackInfo ci){
        if(!(entity instanceof Player)&&!ParityWatchState.get((ServerLevel)(Object)this).entities()){
            // A player riding a frozen vehicle must still receive normal player ticks.
            ae2ts$tickPlayerPassengers(entity);
            ci.cancel();
        }
    }
    @Inject(method="tickPassenger",at=@At("HEAD"),cancellable=true)
    private void ae2ts$passenger(Entity vehicle,Entity passenger,CallbackInfo ci){
        if(!(passenger instanceof Player)&&!ParityWatchState.get((ServerLevel)(Object)this).entities()){
            ae2ts$tickPlayerPassengers(passenger);
            ci.cancel();
        }
    }
}
