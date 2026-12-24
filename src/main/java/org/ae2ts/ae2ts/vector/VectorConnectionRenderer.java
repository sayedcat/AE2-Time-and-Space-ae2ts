package org.ae2ts.ae2ts.vector;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

public final class VectorConnectionRenderer implements BlockEntityRenderer<TimeTechInterfaceBlockEntity> {
    public VectorConnectionRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public AABB getRenderBoundingBox(TimeTechInterfaceBlockEntity host) { return host.vectorConnections().bounds(); }
    @Override public int getViewDistance() { return 160; }
    @Override public boolean shouldRender(TimeTechInterfaceBlockEntity host, Vec3 camera) {
        return host.vectorConnections().display() && host.vectorConnections().bounds().distanceToSqr(camera) <= 160 * 160;
    }
    @Override public void render(TimeTechInterfaceBlockEntity host, float partialTick, PoseStack poses,
            MultiBufferSource buffers, int light, int overlay) {
        if (!host.vectorConnections().display()) return;
        var lines = host.vectorConnections().lines();
        if (lines.isEmpty()) return;
        var out = buffers.getBuffer(RenderType.debugQuads());
        // Resolve shared targets across all visible interfaces before drawing any surface.
        for(var mark:host.vectorConnections().faceMarks()){
            if(mark.position().equals(host.getBlockPos()))continue;
            int directions=VectorFaceGeometry.directions(mark,host.vectorConnections()::settings,host.vectorConnections()::hasVisibleTarget);
            VectorTargetFaceRenderer.collect(host.getBlockPos(),mark,directions);
        }
        for (int direction = 0; direction < 2; direction++) {
            boolean exporting = direction == 1;
            int color = VectorLinkGeometry.color(exporting);
            int arrowColor = VectorLinkGeometry.arrowColor(exporting);
            for (var line : lines) {
                if (!host.vectorConnections().hasVisibleTarget(line.number())) continue;
                var settings = host.vectorConnections().settings(line.number());
                boolean input = settings.inputEnabled(), output = settings.outputEnabled();
                if (exporting ? !output : !input) continue;
                poses.pushPose();
                if (input && output) {
                    double sign = exporting ? 1 : -1;
                    var offset = line.laneOffset();
                    poses.translate(offset.x * sign, offset.y * sign, offset.z * sign);
                }
                var pose = poses.last();
                float[] vertices = line.vertices();
                for (int i = 0; i < vertices.length; i += 3)
                    out.addVertex(pose, vertices[i], vertices[i+1], vertices[i+2]).setColor(color);
                float[] arrow = line.arrow(exporting);
                for (int i = 0; i < arrow.length; i += 3)
                    out.addVertex(pose, arrow[i], arrow[i+1], arrow[i+2]).setColor(arrowColor);
                poses.popPose();
            }
        }
        var mc = Minecraft.getInstance();
        var camera = mc.gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerOf(host.getBlockPos()));
        for (var line : lines) {
            if (!host.vectorConnections().hasVisibleTarget(line.number())) continue;
            var settings = host.vectorConnections().settings(line.number());
            boolean input = settings.inputEnabled();
            if (!input && !settings.outputEnabled()) continue;
            int color = VectorLinkGeometry.color(!input);
            if (camera.distanceToSqr(line.start()) < 32 * 32) label(line.number(), line.start(), poses, buffers, color);
            if (camera.distanceToSqr(line.end()) < 32 * 32) label(line.number(), line.end(), poses, buffers, color);
        }
    }
    private static void label(int number, Vec3 pos, PoseStack poses, MultiBufferSource buffers, int color) {
        var mc = Minecraft.getInstance();
        var text = Component.translatable("gui.ae2ts.vector.port", number);
        poses.pushPose(); poses.translate(pos.x, pos.y + .15, pos.z);
        poses.mulPose(mc.gameRenderer.getMainCamera().rotation());
        poses.scale(-.016F, -.016F, .016F);
        mc.font.drawInBatch(text, -mc.font.width(text)/2F, 0, color, false, poses.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0x60000000, 15728880);
        poses.popPose();
    }
}
