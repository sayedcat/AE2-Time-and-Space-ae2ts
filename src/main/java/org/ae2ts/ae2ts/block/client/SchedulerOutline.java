package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.block.SchedulerSelection;
import org.ae2ts.ae2ts.block.StructureSchedulerItem;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class SchedulerOutline {
    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        var stack = mc.player.getMainHandItem();
        if (!(stack.getItem() instanceof StructureSchedulerItem)) stack = mc.player.getOffhandItem();
        if (!(stack.getItem() instanceof StructureSchedulerItem)) return;
        var hit = mc.hitResult instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK ? block : null;
        var preview = SchedulerSelection.preview(stack, mc.player, hit == null ? null : hit.getBlockPos(),
                hit == null ? null : hit.getDirection());
        if (preview == null) return;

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
            LevelRenderer.renderLineBox(event.getPoseStack(), vertices, box, .3f, .8f, 1f, 1f);
            LevelRenderer.renderLineBox(event.getPoseStack(), vertices, marker, 1f, .95f, .3f, 1f);
            buffers.endBatch(lines);
        } finally {
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
        }
    }

    private SchedulerOutline() {}
}
