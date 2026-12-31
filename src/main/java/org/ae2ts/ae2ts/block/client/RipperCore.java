package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.keyframe.AnimationPoint;
import software.bernie.geckolib.cache.GeckoLibCache;

import static java.lang.Math.*;

/** V7. All radii are in world blocks, relative to the physical black hole nucleon. */
final class RipperCore {
    private static final ResourceLocation RIG = ResourceLocation.parse("ae2ts:animations/bond_ripper.animation.json");
    private static final int SEGMENTS = 256;
    private static final float[] COS = new float[SEGMENTS + 1], SIN = new float[SEGMENTS + 1];
    // UV2 selects the shader operation and carries the loop phase, avoiding shared mutable uniforms.
    private static final int SPHERE = 0, CORONA = 1, TRAIL = 2, SPARK = 3;
    static {
        for (int i = 0; i <= SEGMENTS; i++) {
            COS[i] = (float) cos(TAU * i / SEGMENTS);
            SIN[i] = (float) sin(TAU * i / SEGMENTS);
        }
    }

    private record Orbit(String bone, float radius, double offset, double plane, double tilt,
                         double wobble, double precession, double phase, int turns, int rgb) {}

    private static final Orbit[] ORBITS = {
            new Orbit("blue",   18.75f, -.632,  .232,  1.087, .074, .220, 1.02,  1, 0x29b3ff),
            new Orbit("gold",   15.55f,  .931, -.878, -1.015, .076, .252, 3.21, -1, 0xff9f43),
            new Orbit("violet", 12.99f, 1.885, 1.241,   .924, .066, .222, 3.55,  2, 0xa875ff),
            new Orbit("mint",    8.93f,  .241, -.342,  -.540, .105, .510, 1.78, -3, 0x2febd0)
    };

    // Sample GeckoLib's baked Z tracks at the same sub-tick time in the world and in JEI.
    // Fetch the clip from the current resource generation so a reload never retains old keys.
    private static double rotation(Animation clip, Orbit orbit, double phase) {
        if (clip != null) {
            for (var bone : clip.boneAnimations()) {
                if (!bone.boneName().equals(orbit.bone)) continue;
                double tick = phase * clip.length();
                for (var frame : bone.rotationKeyFrames().zKeyframes()) {
                    if (frame.length() > 0 && tick <= frame.length()) {
                        return frame.easingType().apply(new AnimationPoint(frame, tick, frame.length(),
                                frame.startValue().get(), frame.endValue().get()));
                    }
                    tick -= frame.length();
                }
            }
        }
        return orbit.turns * phase * TAU;
    }

    static void draw(Matrix4f model, MultiBufferSource buffers, double seconds, Vector3f eye, boolean gui) {
        double phase = seconds / 12 - floor(seconds / 12);
        double spin = TAU * phase;
        int clock = (int) round(spin * 4096);
        float scale = model.getScale(new Vector3f()).x;
        float radius = (float) ((1.83 + .032 * cos(3 * spin)) * 3.45);
        var center = new Vector3f();
        // Keep the camera usable when flying inside the sphere.
        boolean outside = gui || eye.length() > radius + .05f;
        if (outside) {
            sprite(buffers.getBuffer(RipperCoreMaterial.SPHERE), model, center, radius * scale, -1, SPHERE, clock);
        }
        var light = buffers.getBuffer(RipperCoreMaterial.LIGHT);
        if (outside) sprite(light, model, center, radius * scale, -1, CORONA, clock);

        var animations = GeckoLibCache.getBakedAnimations().get(RIG);
        var clip = animations == null ? null : animations.getAnimation("animation.bond_ripper.orbit");
        var view = new Vector3f(eye);
        if (view.lengthSquared() > 1e-6f) view.normalize();
        double roll = .35 * sin(spin - .46);
        for (int i = 0; i < ORBITS.length; i++) {
            var orbit = ORBITS[i];
            double plane = orbit.plane + roll + orbit.precession * sin((i == 3 ? 2 : 1) * spin + i * 1.86);
            double tilt = orbit.tilt + orbit.wobble * cos(spin * (i == 0 ? 1 : 2) + i * 1.69);
            double angle = orbit.phase + rotation(clip, orbit, phase) + .13 * sin(spin + i * .81) + orbit.offset;
            var basis = new Quaternionf().rotateX(-.30f).rotateZ((float) plane)
                    .rotateX((float) tilt).rotateZ((float) angle);
            var head = basis.transform(new Vector3f(orbit.radius, 0, 0));
            var tangent = basis.transform(new Vector3f(0, -signum(orbit.turns) * orbit.radius, 0));
            ribbon(light, model, orbit, head, tangent, eye, view, gui, spin, i == 3 ? 2.65f : 2.27f);
            float intensity = .89f + .14f * head.dot(view) / orbit.radius;
            sprite(light, model, head, (.47f - .023f * i) * scale, color(orbit.rgb, intensity), SPARK, clock);
        }
    }

    private static int color(int rgb, double intensity) {
        return rgb | (int) round(min(1, max(0, intensity)) * 255) << 24;
    }

    /** Camera-facing cross sections along a 3D circle. Shared edges stay joined as the plane rolls. */
    private static void ribbon(VertexConsumer out, Matrix4f model, Orbit orbit, Vector3f head, Vector3f tangent,
                               Vector3f eye, Vector3f view, boolean gui, double spin, float tail) {
        var p = new Vector3f();
        var ray = new Vector3f();
        var normal = new Vector3f();
        var left = new Vector3f();
        var right = new Vector3f();
        float previousArc = 0;
        int previousColor = 0;
        for (int j = 0; j <= SEGMENTS; j++) {
            float c = COS[j], s = SIN[j];
            p.set(head).mul(c).fma(s, tangent);
            ray.set(eye);
            if (!gui) ray.sub(p);
            normal.set(tangent).mul(c).fma(-s, head).cross(ray);
            if (normal.lengthSquared() > 1e-9f) normal.normalize();
            double arc = TAU * j / SEGMENTS;
            float h = (float) arc / tail;
            float front = .75f + .25f * p.dot(view) / orbit.radius;
            double angle = orbit.offset - signum(orbit.turns) * arc;
            double wave = .92 + .08 * sin(4 * angle + 2 * spin);
            int tint = color(orbit.rgb, (.77 * front + .10) * wave);
            float width = 1.15f;
            if (j > 0) {
                vertex(out, model, left, previousColor, -width, previousArc, TRAIL, 0);
                vertex(out, model, right, previousColor, width, previousArc, TRAIL, 0);
            }
            left.set(p).fma(-width, normal);
            right.set(p).fma(width, normal);
            if (j > 0) {
                vertex(out, model, right, tint, width, h, TRAIL, 0);
                vertex(out, model, left, tint, -width, h, TRAIL, 0);
            }
            previousArc = h;
            previousColor = tint;
        }
    }

    // The shader expands each corner in view space. The apparent limb and flares never turn edge-on.
    private static void sprite(VertexConsumer out, Matrix4f model, Vector3f p, float r, int color, int kind, int clock) {
        vertex(out, model, p, color, -r, -r, kind, clock);
        vertex(out, model, p, color,  r, -r, kind, clock);
        vertex(out, model, p, color,  r,  r, kind, clock);
        vertex(out, model, p, color, -r,  r, kind, clock);
    }

    private static void vertex(VertexConsumer out, Matrix4f model, Vector3f p, int color, float u, float v, int kind, int clock) {
        out.addVertex(model, p.x, p.y, p.z).setColor(color).setUv(u, v).setUv2(kind, clock);
    }

    private RipperCore() {}
}
