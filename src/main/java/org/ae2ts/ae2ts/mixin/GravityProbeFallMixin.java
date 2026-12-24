package org.ae2ts.ae2ts.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Entity.class)
public abstract class GravityProbeFallMixin {
    @ModifyVariable(method="move",at=@At("HEAD"),argsOnly=true)
    private Vec3 ae2ts$probeFall(Vec3 motion,MoverType type){
        if((Object)this instanceof Player p&&type==MoverType.SELF&&motion.y<0&&!p.getAbilities().flying
                &&!p.isSpectator()&&!p.isPassenger()&&!p.isFallFlying()&&!p.isInWater()&&!p.isInLava()&&!p.onClimbable()){
            return new Vec3(motion.x,motion.y*GravityProbeControl.fallMultiplier(p),motion.z);
        }
        return motion;
    }
}
