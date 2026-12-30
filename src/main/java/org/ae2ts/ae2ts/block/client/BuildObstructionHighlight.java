package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.BuildObstructionNetwork;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.GAME)
public final class BuildObstructionHighlight {
    private static final long DURATION_NANOS = 30_000_000_000L;
    private record Marker(ClientLevel level, BlockPos pos, Block expected, BlockState initial, AABB box, long started) {}
    private static Marker marker;

    public static void receive(BuildObstructionNetwork.Update payload) {
        marker = null;
        var level = Minecraft.getInstance().level;
        if (payload.expectedState() < 0 || level == null
                || !level.dimension().location().equals(payload.dimension())) return;
        var initial = level.hasChunkAt(payload.pos()) ? level.getBlockState(payload.pos()) : null;
        marker = new Marker(level, payload.pos(), Block.stateById(payload.expectedState()).getBlock(), initial,
                new AABB(payload.pos()).inflate(.002), System.nanoTime());
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var current = marker;
        if (current == null) return;
        var level = Minecraft.getInstance().level;
        if (level != current.level() || System.nanoTime() - current.started() >= DURATION_NANOS) {
            marker = null;
        } else if (level.hasChunkAt(current.pos())) {
            var state = level.getBlockState(current.pos());
            // A correctly typed block may itself be the obstruction when turned the wrong way.
            if (state.isAir() || state.is(current.expected()) && state != current.initial()) marker = null;
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var current = marker;
        if (current == null || Minecraft.getInstance().level != current.level()) return;
        long elapsed = System.nanoTime() - current.started();
        if (elapsed >= DURATION_NANOS || (elapsed / 500_000_000L & 1L) != 0) return;
        var camera = event.getCamera().getPosition();
        if (current.box().distanceToSqr(camera) > 192 * 192 || !event.getFrustum().isVisible(current.box())) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var box = current.box();
        LevelRenderer.renderLineBox(event.getPoseStack(), buffers.getBuffer(Outline.TYPE),
                box.minX - camera.x, box.minY - camera.y, box.minZ - camera.z,
                box.maxX - camera.x, box.maxY - camera.y, box.maxZ - camera.z, 1, 0, 0, 1);
        // Flush only our own layer, preserving other mods' queued rendering and depth buffer.
        buffers.endBatch(Outline.TYPE);
    }

    static final class Outline extends RenderType {
        static final RenderType TYPE = create("ae2ts_build_obstruction",
                DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
                CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(3)))
                        .setDepthTestState(NO_DEPTH_TEST).setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .createCompositeState(false));
        private Outline() {
            super("ae2ts_obstruction_unused", DefaultVertexFormat.POSITION_COLOR_NORMAL,
                    VertexFormat.Mode.LINES, 1536, false, false, () -> {}, () -> {});
        }
    }

    private BuildObstructionHighlight() {}
}
