package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.block.SchedulerPlacement;
import org.ae2ts.ae2ts.block.SchedulerSelection;
import org.ae2ts.ae2ts.block.StructureSchedulerItem;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class SchedulerOutline {
    private record Readout(String title, String detail, boolean warning) {}
    private static Readout readout;

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        readout = null;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.screen != null) return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof StructureSchedulerItem)) stack = mc.player.getOffhandItem();
        if (!(stack.getItem() instanceof StructureSchedulerItem)) return;
        var choice = SchedulerSelection.read(stack);
        if (choice == null) return;
        int id = choice.id();
        var hit = mc.hitResult instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK ? block : null;
        var preview = SchedulerPlacement.follow(id, choice.facing(), mc.player, hit == null ? null : hit.getBlockPos(),
                hit == null ? null : hit.getDirection());
        if (preview == null) return;

        var facing = preview.target().facing();
        var problem = preview.problem(mc.level);
        boolean warning = problem != null;
        String anchor = preview.controller() ? "已有方块定位" : "底角定位";
        String detail = anchor + "   " + SchedulerLabels.size(preview.box());
        if (SchedulerCatalog.laser(id)) detail += "   " + SchedulerLabels.length(id);
        readout = new Readout(SchedulerLabels.name(id) + "   " + SchedulerLabels.direction(id, facing),
                warning ? problem : detail, warning);

        var offset = event.getCamera().getPosition().scale(-1);
        var box = preview.box().move(offset).inflate(.002);
        var marker = new AABB(preview.marker()).move(offset).inflate(.004);
        var buffers = mc.renderBuffers().bufferSource();
        var lines = RenderType.lines();
        buffers.endBatch(lines);
        float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
        try {
            RenderSystem.setShaderFogStart(1000000);
            RenderSystem.setShaderFogEnd(1000001);
            var vertices = buffers.getBuffer(lines);
            var poses = event.getPoseStack();
            if (warning) LevelRenderer.renderLineBox(poses, vertices, box, 1f, .34f, .32f, 1f);
            else LevelRenderer.renderLineBox(poses, vertices, box, .3f, .8f, 1f, 1f);
            if (!warning) LevelRenderer.renderLineBox(poses, vertices, marker, 1f, .95f, .3f, 1f);
            buffers.endBatch(lines);
            var foreground = BuildObstructionHighlight.Outline.TYPE;
            if (warning) {
                // A misaligned port occupies the whole one-block preview. Draw a single red marker.
                LevelRenderer.renderLineBox(poses, buffers.getBuffer(foreground), marker, 1f, .25f, .2f, 1f);
                buffers.endBatch(foreground);
            } else if (SchedulerCatalog.orientation(id) != SchedulerCatalog.Orientation.FIXED) {
                var side = SchedulerCatalog.indicatedDirection(id, facing);
                // Keep the arrow near the player even when the control block is over 100 blocks away.
                var center = marker.getCenter().add(0, side.getAxis().isVertical() ? 1.95 : 1.16, 0);
                double half = 1.12;
                if (SchedulerCatalog.laser(id)) {
                    center = new Vec3(box.getCenter().x, box.maxY + .24, box.getCenter().z);
                    half = (SchedulerCatalog.laserLength(id) - 1) * .5;
                }
                // The direction must remain visible when repairing an opaque shell.
                arrow(poses.last(), buffers.getBuffer(foreground), center, side, half);
                buffers.endBatch(foreground);
            }
        } finally {
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
        }
    }

    private static void arrow(PoseStack.Pose pose, VertexConsumer vertices, Vec3 center, Direction side, double half) {
        var unit = Vec3.atLowerCornerOf(side.getNormal());
        var tip = center.add(unit.scale(half));
        var base = tip.subtract(unit.scale(.55));
        segment(pose, vertices, center.subtract(unit.scale(half)), tip);
        for (var wing : Direction.values()) {
            if (wing.getAxis() != side.getAxis())
                segment(pose, vertices, tip, base.add(Vec3.atLowerCornerOf(wing.getNormal()).scale(.31)));
        }
    }

    private static void segment(PoseStack.Pose pose, VertexConsumer vertices, Vec3 a, Vec3 b) {
        var n = b.subtract(a).normalize();
        vertices.addVertex(pose, (float) a.x, (float) a.y, (float) a.z)
                .setColor(85, 255, 183, 255).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
        vertices.addVertex(pose, (float) b.x, (float) b.y, (float) b.z)
                .setColor(85, 255, 183, 255).setNormal(pose, (float) n.x, (float) n.y, (float) n.z);
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        var info = readout;
        if (info == null || mc.level == null || mc.screen != null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        var g = event.getGuiGraphics();
        int w = Math.max(mc.font.width(info.title()), mc.font.width(info.detail()));
        g.fill(7, 7, 21 + w, 38, 0xC01E202C);
        g.fill(7, 7, 9, 38, info.warning() ? 0xFFFF776D : 0xFF7CEDC6);
        g.drawString(mc.font, info.title(), 15, 12, 0xFF82EFCE);
        g.drawString(mc.font, info.detail(), 15, 25, info.warning() ? 0xFFFF998C : 0xFFB6DFFF);
    }

    private SchedulerOutline() {}
}
