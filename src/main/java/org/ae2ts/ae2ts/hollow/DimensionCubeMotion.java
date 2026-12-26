package org.ae2ts.ae2ts.hollow;

import java.util.Arrays;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** The 36-second open cube cycle. All matrices act about the centre of the spatial crystal. */
public final class DimensionCubeMotion {
    public static final int PERIOD_TICKS = 36 * 20;
    private static final double[] RADII = {20.5, 17.5, 14.5, 12.5, 9.5, 7.5};
    private static final double[] LIMITS = {21.25, 18.25, 15.25, 13.25, 10.25, 8.25};
    // B keeps the lift curve of the original large frame, even though its occupied span is 47.
    private static final double LIFT_RADIUS = 26.5;
    private static final double MAX_GAIN = LIFT_RADIUS * (Math.sqrt(3) - 1);
    // Keep trigonometry in double precision near the quarter turns; upload floats only once.
    private final Matrix4d body = new Matrix4d(), part = new Matrix4d();
    private final Matrix4f[] poses = new Matrix4f[1 + 6 * 6 + 2];

    public DimensionCubeMotion() {
        Arrays.setAll(poses, index -> new Matrix4f());
    }

    public Matrix4fc pose(int index) {
        return poses[index];
    }

    public void update(double seconds) {
        double t = seconds % 36.0;
        double a = Math.TAU * t / 36.0;
        double roll = a - 0.25 * Math.sin(4 * a);
        double pitch = Math.atan(Math.sin(2 * roll) / Math.sqrt(2));
        double gain = LIFT_RADIUS * (Math.cos(pitch) * (Math.abs(Math.sin(roll)) + Math.abs(Math.cos(roll)))
                + Math.abs(Math.sin(pitch)) - 1);
        double lift = 0.68 * gain + 0.75 * Math.sin(2 * a);

        // Local +x is facing.getCounterClockWise(), i.e. west when facing north. The meshes
        // are baked in Minecraft coordinates, so mirror X in both the axes and the rotations.
        body.translation(0, lift, 0)
                .rotateY(-a).rotateX(pitch).rotateZ(-roll);
        poses[0].set(body);
        double phase = 2 * a;
        double stagger = 4.5 * (1 + Math.cos(phase));
        for (int i = 0; i < RADII.length; i++) {
            double travel = 10 * t + (11 + 0.7 * i) * Math.sin(phase) + 1.7 * Math.sin(2 * phase);
            double angle = Math.toRadians(stagger * i + (i % 2 == 0 ? 1 : -1) * (i + 1) * travel);
            // A square at 45 degrees needs more room. Ease into the clearance limit without
            // scaling its thickness or pulling the opposite faces towards the centre.
            double ratio = LIMITS[i] / (RADII[i] * (Math.abs(Math.sin(angle)) + Math.abs(Math.cos(angle))));
            double blend = Math.max(0, 0.07 - Math.abs(1 - ratio));
            double scale = (Math.min(1, ratio) - blend * blend / 0.28);
            int p = 1 + i * 6;
            poses[p].set(part.set(body).rotateX(-angle).scale(1, scale, scale));
            poses[p + 1].set(part.set(body).rotateX(angle).scale(1, scale, scale));
            poses[p + 2].set(part.set(body).rotateY(angle).scale(scale, 1, scale));
            poses[p + 3].set(part.set(body).rotateY(-angle).scale(scale, 1, scale));
            poses[p + 4].set(part.set(body).rotateZ(angle).scale(scale, scale, 1));
            poses[p + 5].set(part.set(body).rotateZ(-angle).scale(scale, scale, 1));
        }
        poses[37].set(part.rotationY(-a));
        poses[38].set(part.translation(0, -3.8 * gain / MAX_GAIN, 0).rotateY(a));
    }
}
