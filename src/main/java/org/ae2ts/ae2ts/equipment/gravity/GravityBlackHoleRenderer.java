package org.ae2ts.ae2ts.equipment.gravity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class GravityBlackHoleRenderer extends EntityRenderer<GravityBlackHole> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("ae2ts", "textures/entity/time_collapse_white.png");
    private static final int SEGMENTS = 96;
    public GravityBlackHoleRenderer(EntityRendererProvider.Context context) { super(context); shadowRadius = 0; }
    @Override public ResourceLocation getTextureLocation(GravityBlackHole portal) { return WHITE; }

    @Override public void render(GravityBlackHole portal, float yaw, float partial, PoseStack poses, MultiBufferSource buffers, int light) {
        double radius = portal.visualRadius(partial);
        poses.pushPose();
        VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        // A depth-writing sphere hides the world behind it from every viewing direction.
        for (int lat = 0; lat < 16; lat++) {
            double a = Math.PI * lat / 16, b = Math.PI * (lat + 1) / 16;
            for (int lon = 0; lon < 32; lon++) {
                double c = 2 * Math.PI * lon / 32, d = 2 * Math.PI * (lon + 1) / 32;
                vertex(solid, poses.last(), sphere(radius, a, c), 1, 2, 4, 255);
                vertex(solid, poses.last(), sphere(radius, b, c), 1, 2, 4, 255);
                vertex(solid, poses.last(), sphere(radius, b, d), 1, 2, 4, 255);
                vertex(solid, poses.last(), sphere(radius, a, d), 1, 2, 4, 255);
            }
        }
        VertexConsumer glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE, false));
        poses.pushPose();
        poses.mulPose(entityRenderDispatcher.cameraOrientation());
        ring(glow, poses.last(), radius * 1.035, .08, 0, Math.PI * 2, 235, 245, 255, 255);
        ring(glow, poses.last(), radius * 1.055, .14, 0, Math.PI * 2, 162, 202, 230, 55);
        poses.popPose();
        double time = (portal.level().getGameTime() + partial) * .014;
        for (int band = 0; band < 2; band++) {
            poses.pushPose();
            poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(band == 0 ? 22 : -48));
            poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(band == 0 ? 72 : 43));
            double phase = time * (band == 0 ? 1 : -.7);
            ring(glow, poses.last(), radius * 1.055, .065, phase, phase + 4.9, 225, 240, 255, 225);
            poses.popPose();
        }
        poses.popPose();
    }

    private static Vec3 sphere(double r, double lat, double lon) {
        return new Vec3(r * Math.sin(lat) * Math.cos(lon), r * Math.cos(lat), r * Math.sin(lat) * Math.sin(lon));
    }
    private static void ring(VertexConsumer out, PoseStack.Pose pose, double radius, double width,
                             double start, double end, int r, int g, int b, int alpha) {
        for (int i = 0; i < SEGMENTS; i++) {
            double a = start + (end - start) * i / SEGMENTS, c = start + (end - start) * (i + 1) / SEGMENTS;
            vertex(out, pose, new Vec3(Math.cos(a)*(radius-width), Math.sin(a)*(radius-width), 0), r,g,b,alpha);
            vertex(out, pose, new Vec3(Math.cos(c)*(radius-width), Math.sin(c)*(radius-width), 0), r,g,b,alpha);
            vertex(out, pose, new Vec3(Math.cos(c)*(radius+width), Math.sin(c)*(radius+width), 0), r,g,b,alpha);
            vertex(out, pose, new Vec3(Math.cos(a)*(radius+width), Math.sin(a)*(radius+width), 0), r,g,b,alpha);
        }
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 p, int r, int g, int b, int alpha) {
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor(r,g,b,alpha).setUv(.5F,.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,1,0);
    }
}
