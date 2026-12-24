package org.ae2ts.ae2ts.equipment.travel;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.equipment.gravity.GravityProbeControl;

/** Bound vanilla's swept collision volume; never synchronously generate chunks for a flight step. */
public final class TravelFlightMotion {
    public static final double MAX_STEP=16;
    public static Vec3 bounded(Player p,Vec3 desired){
        if(!p.getAbilities().flying||p.isPassenger()||!GravityProbeControl.flight(p))return desired;
        double largest=Math.max(Math.abs(desired.x),Math.max(Math.abs(desired.y),Math.abs(desired.z)));
        if(!Double.isFinite(largest))return Vec3.ZERO;
        if(largest==0)return desired;
        // Normalize by the largest component first, so Double.MAX_VALUE cannot overflow lengthSqr.
        var unit=desired.scale(1/largest);double length=unit.length();
        var limited=largest>MAX_STEP/length?unit.scale(MAX_STEP/length):desired;
        var box=p.getBoundingBox().expandTowards(limited).inflate(1.0e-5);
        int minX=net.minecraft.util.Mth.floor(box.minX)>>4,maxX=net.minecraft.util.Mth.floor(box.maxX)>>4;
        int minZ=net.minecraft.util.Mth.floor(box.minZ)>>4,maxZ=net.minecraft.util.Mth.floor(box.maxZ)>>4;
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
            if(p.level().getChunkSource().getChunkNow(x,z)==null)return Vec3.ZERO;
        }
        return limited;
    }
    private TravelFlightMotion(){}
}
