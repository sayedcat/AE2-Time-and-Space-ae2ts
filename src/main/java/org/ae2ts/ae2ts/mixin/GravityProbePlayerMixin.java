package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class GravityProbePlayerMixin extends LivingEntity {
    protected GravityProbePlayerMixin(EntityType<? extends LivingEntity> type,Level level){super(type,level);}
    @Inject(method="travel",at=@At("HEAD"),cancellable=true)
    private void ae2ts$probeFlight(Vec3 input,CallbackInfo ci){
        var p=(Player)(Object)this;
        if(!GravityProbeControl.flight(p)||!p.getAbilities().flying||p.isPassenger()||!p.isControlledByLocalInstance())return;
        var motion=GravityProbeControl.flightMotion(input,p.getYRot(),jumping,p.isShiftKeyDown(),
                org.ae2ts.ae2ts.equipment.travel.TravelArmorModules.currentFlightSpeed(p)/20.0);
        motion=org.ae2ts.ae2ts.equipment.travel.TravelFlightMotion.bounded(p,motion);
        p.resetFallDistance();p.setDeltaMovement(motion);p.move(MoverType.SELF,motion);p.setDeltaMovement(Vec3.ZERO);p.resetFallDistance();ci.cancel();
    }
}
