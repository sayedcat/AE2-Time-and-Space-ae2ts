package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import org.ae2ts.ae2ts.equipment.parity.ParityWatchState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MinecraftServer.class)
public abstract class ParityWatchTimeSyncMixin {
    @WrapOperation(method="synchronizeTime",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean ae2ts$daylightPacket(GameRules rules,GameRules.Key<GameRules.BooleanValue> key,Operation<Boolean> original,ServerLevel level){
        var state=ParityWatchState.get(level);
        return key==GameRules.RULE_DAYLIGHT&&state.activated()?state.daylight():original.call(rules,key);
    }
}
