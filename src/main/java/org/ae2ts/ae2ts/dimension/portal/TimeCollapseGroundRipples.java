package org.ae2ts.ae2ts.dimension.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TimeCollapseGroundRipples {
    public static final int HALF_WIDTH = 3;
    public static final double SURFACE_REACH = 4;
    public static final double SPEED = .6;
    public static final double PERIOD_SECONDS = 6;

    public static boolean eligible(BlockPos origin, BlockPos block, double radius) {
        return Math.abs((long)block.getX()-origin.getX())<=HALF_WIDTH
                && Math.abs((long)block.getZ()-origin.getZ())<=HALF_WIDTH
                && block.getY()<origin.getY()
                && new AABB(block).distanceToSqr(Vec3.atCenterOf(origin))<=Math.pow(radius+SURFACE_REACH,2);
    }

    public static double strength(double x, double y, double z, double radius, double seconds) {
        if (Math.abs(x)>3.5 || Math.abs(z)>3.5 || radius<.1) return 0;
        double surface=Math.sqrt(x*x+y*y+z*z)-radius;
        if(surface<0 || surface>SURFACE_REACH) return 0;
        double radial=Math.hypot(x,z), angle=Math.atan2(z,x), core=0, wake=0;
        seconds=((seconds%PERIOD_SECONDS)+PERIOD_SECONDS)%PERIOD_SECONDS;
        for(int i=0;i<3;i++) {
            double age=(seconds-i*2+PERIOD_SECONDS)%PERIOD_SECONDS;
            double wave=.1+SPEED*age;
            double delta=radial+.10*Math.sin(angle*8-wave*.25)+.045*Math.sin(angle*17)-wave;
            double fade=Math.pow(Math.sin(Math.PI*age/PERIOD_SECONDS),.45)*(1-.35*age/PERIOD_SECONDS);
            double arc=.87+.13*Math.sin(angle*5+seconds*Math.PI/1.5+wave);
            core+=Math.exp(-Math.pow(delta/.065,2))*fade*arc;
            wake+=Math.exp(-Math.pow(delta/.19,2))*fade*arc;
        }
        core+=Math.exp(-Math.pow((radial-.55)/.10,2))*.18;
        double border=Math.clamp((3.5-Math.max(Math.abs(x),Math.abs(z)))/.16,0,1);
        return Math.clamp((core*.85+wake*.15)*border,0,1);
    }
    private TimeCollapseGroundRipples() {}
}
