package org.ae2ts.ae2ts.lens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.TriangularPrismBlock;

/** Render the nine glass edges instead of outlining the steps in the collision shape. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class PrismSelectionHighlight {
    private static final float R = TriangularPrismBlock.HALF_SPAN;
    private static final float H = TriangularPrismBlock.HEIGHT;
    private static final int COLOR = 0x66000000;

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void highlight(RenderHighlightEvent.Block event) {
        var level = Minecraft.getInstance().level;
        var pos = event.getTarget().getBlockPos();
        if (level == null || !level.hasChunkAt(pos)) return;
        var state = level.getBlockState(pos);
        if (!state.is(Ae2ts.TRIANGULAR_PRISM.get())) return;

        event.setCanceled(true);
        var camera = event.getCamera().getPosition();
        var stack = event.getPoseStack();
        var lines = event.getMultiBufferSource().getBuffer(RenderType.lines());
        stack.pushPose();
        try {
            stack.translate(pos.getX() + .5 - camera.x, pos.getY() - camera.y, pos.getZ() + .5 - camera.z);
            if (state.getValue(TriangularPrismBlock.FACING).getAxis() == Direction.Axis.X)
                stack.mulPose(Axis.YP.rotationDegrees(90));
            var pose = stack.last();
            triangle(lines, pose, -R);
            triangle(lines, pose, R);
            edge(lines, pose, -R, 0, -R, -R, 0, R);
            edge(lines, pose,  R, 0, -R,  R, 0, R);
            edge(lines, pose,  0, H, -R,  0, H, R);
        } finally {
            stack.popPose();
        }
    }

    private static void triangle(VertexConsumer out, PoseStack.Pose pose, float z) {
        edge(out, pose, -R, 0, z, R, 0, z);
        edge(out, pose, -R, 0, z, 0, H, z);
        edge(out, pose,  R, 0, z, 0, H, z);
    }

    private static void edge(VertexConsumer out, PoseStack.Pose pose,
                             float x, float y, float z, float u, float v, float w) {
        float dx = u - x, dy = v - y, dz = w - z;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        out.addVertex(pose, x, y, z).setColor(COLOR).setNormal(pose, dx / length, dy / length, dz / length);
        out.addVertex(pose, u, v, w).setColor(COLOR).setNormal(pose, dx / length, dy / length, dz / length);
    }

    private PrismSelectionHighlight() {}
}
