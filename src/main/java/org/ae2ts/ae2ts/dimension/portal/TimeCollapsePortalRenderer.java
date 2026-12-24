package org.ae2ts.ae2ts.dimension.portal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class TimeCollapsePortalRenderer implements BlockEntityRenderer<TimeCollapsePortalBlockEntity> {
    private static final int SEGMENTS = 48;
    private static final List<Vec3[]> SPHERE_MESH=mesh(24,48);
    private static final List<Vec3[]> SPHERE_MESH_LOW=mesh(12,24);
    public TimeCollapsePortalRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public boolean shouldRenderOffScreen(TimeCollapsePortalBlockEntity field) { return false; }
    @Override public net.minecraft.world.phys.AABB getRenderBoundingBox(TimeCollapsePortalBlockEntity field) { return field.bounds().inflate(.3).expandTowards(0,-5,0); }


    @Override public void render(TimeCollapsePortalBlockEntity portal, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        double radius = portal.radius(partial);
        poses.pushPose();
        poses.translate(.5,.5,.5);
        VertexConsumer solid = buffers.getBuffer(TimeCollapseFieldMaterial.CORE);
        // A depth-writing sphere hides the world behind it from every viewing direction.
        double distanceSq=net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(portal.getBlockPos()));
        for(var quad:(distanceSq>48*48?SPHERE_MESH_LOW:SPHERE_MESH)){
            for(var point:quad)vertex(solid,poses.last(),point.scale(radius),1,2,4,255);
        }
        VertexConsumer glow = buffers.getBuffer(TimeCollapseFieldMaterial.GLOW);
        if(distanceSq<=48*48)TimeCollapseRippleRenderer.render(portal,radius,partial,poses.last(),glow);
        poses.pushPose();
        poses.mulPose(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        ring(glow, poses.last(), radius * 1.035, .08, 0, Math.PI * 2, 255, portal.isExcited()?224:245, portal.isExcited()?128:255, 255);
        ring(glow, poses.last(), radius * 1.055, .14, 0, Math.PI * 2, portal.isExcited()?255:162, 202, portal.isExcited()?112:230, 55);
        poses.popPose();
        double time = (portal.getLevel().getGameTime() + partial) * .014;
        for (int band = 0; band < 2; band++) {
            poses.pushPose();
            poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(band == 0 ? 22 : -48));
            poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(band == 0 ? 72 : 43));
            double phase = time * (band == 0 ? 1 : -.7);
            ring(glow, poses.last(), radius * 1.055, .065, phase, phase + 4.9, portal.isExcited()?255:225, 240, portal.isExcited()?180:255, 225);
            poses.popPose();
        }
        poses.popPose();
    }

    private static List<Vec3[]> mesh(int latitudes,int longitudes){
        var result=new java.util.ArrayList<Vec3[]>();
        for(int lat=0;lat<latitudes;lat++){
            double a=Math.PI*lat/latitudes,b=Math.PI*(lat+1)/latitudes;
            for(int lon=0;lon<longitudes;lon++){
                double c=2*Math.PI*lon/longitudes,d=2*Math.PI*(lon+1)/longitudes;
                result.add(new Vec3[]{sphere(1,a,c),sphere(1,b,c),sphere(1,b,d),sphere(1,a,d)});
            }
        }
        return List.copyOf(result);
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
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor(r,g,b,alpha);
    }
}



