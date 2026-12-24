package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.equipment.travel.TravelFlightMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Entity.class)
public abstract class TravelFlightCollisionMixin {
    @ModifyVariable(method="move",at=@At("HEAD"),argsOnly=true)
    private Vec3 boundedFlight(Vec3 desired){return (Object)this instanceof Player p?TravelFlightMotion.bounded(p,desired):desired;}
}
