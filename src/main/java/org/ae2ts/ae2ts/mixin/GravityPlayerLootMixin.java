package org.ae2ts.ae2ts.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.ae2ts.ae2ts.equipment.gravity.GravityConsumption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class GravityPlayerLootMixin {
    @Inject(method="dropAllDeathLoot",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noSwallowedLoot(ServerLevel level,DamageSource source,CallbackInfo ci) {
        if(GravityConsumption.suppressPlayerLoot((LivingEntity)(Object)this))ci.cancel();
    }
}
