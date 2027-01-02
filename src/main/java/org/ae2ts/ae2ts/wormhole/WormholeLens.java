package org.ae2ts.ae2ts.wormhole;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.ae2ts.ae2ts.wormhole.WormholeNetwork.Opening;

/** Optical mapping shared by both sides of picking. Keep project() in sync with wormhole.fsh. */
public final class WormholeLens {
    private static final double R = WormholeData.RADIUS;
    public record Ray(Opening opening, double entry, Vec3 origin, Vec3 direction, double remaining) {
        public BlockHitResult pick(BlockGetter world, Player player) {
            if (remaining <= 0) return null;
            var hit = world.clip(new ClipContext(origin, origin.add(direction.scale(remaining)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            return hit.getType() == HitResult.Type.BLOCK ? hit : null;
        }
    }

    public static double reach(Player player) {
        return Math.min(12,player.blockInteractionRange());
    }

    public static double entry(Vec3 eye, Vec3 look, GlobalPos mouth) {
        var delta = mouth.pos().getCenter().subtract(eye);
        double d = delta.dot(look), h = R*R - delta.lengthSqr() + d*d;
        if (d <= 0 || h <= 0 || delta.lengthSqr() <= R*R) return Double.POSITIVE_INFINITY;
        return d - Math.sqrt(h);
    }

    public static boolean unobstructed(Player p, Vec3 eye, Vec3 dir, double t) {
        var end = eye.add(dir.scale(t));
        if (p.level().clip(new ClipContext(eye,end,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,p))
                .getType() != HitResult.Type.MISS) return false;
        return ProjectileUtil.getEntityHitResult(p,eye,end,p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                e -> !e.isSpectator() && e.isPickable(), t*t)==null;
    }

    private static double smooth(double a, double b, double x) {
        double t=Math.clamp((x-a)/(b-a),0,1);
        return t*t*(3-2*t);
    }

    /** The entire aperture shares one camera. Close to the surface, trace the same
     * horizontal chord that a player walking forward will follow, including strafe
     * offset and eye height. Do not turn camera yaw into a rotation of the world. */
    public static Vec3 camera(Vec3 offset,Vec3 look) {
        double distance=offset.length();
        double advance=R/(1+.65*Math.max(0,distance-R));
        var far=offset.normalize().scale(advance);
        double ground=1-smooth(.55,1.30,Math.abs(offset.y));
        var radial=new Vec3(offset.x,0,offset.z).normalize();
        // Keep a walking camera level. Looking down a vertical or sloped
        // approach must preserve the transverse offset at the far surface.
        double slope=smooth(.36,.88,Math.abs(look.y))*(1-ground);
        var approach=new Vec3(look.x,look.y*slope,look.z).normalize();
        var level=radial.scale(Math.sqrt(Math.max(0,advance*advance-offset.y*offset.y)))
                .add(0,-offset.y,0);
        var origin=far.lerp(level,ground);
        double along=offset.dot(approach);
        double h2=R*R-distance*distance+along*along;
        if (h2>0 && along>0) {
            double half=Math.sqrt(h2);
            // The server can transfer a walker one interpolation tick before the
            // rendered camera reaches the surface. Ease that last part of the
            // approach toward the exit, never beyond the far end of the chord.
            double gap=Math.max(0,along-half);
            double lead=.8*gap*(1-smooth(0,.82,gap));
            var chord=approach.scale(2*half+lead).subtract(offset);
            double blend=(ground+slope)*(1-smooth(R,2.65,distance))*smooth(0,.24,h2);
            origin=origin.lerp(chord,blend);
        }
        return origin;
    }

    public static Ray project(Opening opening, Vec3 eye, Vec3 look, double reach) {
        double t=entry(eye,look,opening.at());
        if (!Double.isFinite(t) || opening.to()==null) return null;
        var offset=opening.at().pos().getCenter().subtract(eye);
        double distance=offset.length();
        var axis=offset.scale(1/distance);
        double r2=offset.cross(look).lengthSqr()/(R*R);
        double bend=smooth(1.80,2.82,distance)*(.58-.50*r2);
        Vec3 dir=look.add(look.subtract(axis).scale(bend)).normalize();
        Vec3 origin=opening.to().pos().getCenter().add(camera(offset,look));
        return new Ray(opening,t,origin,dir,reach-t);
    }
    private WormholeLens() {}
}
