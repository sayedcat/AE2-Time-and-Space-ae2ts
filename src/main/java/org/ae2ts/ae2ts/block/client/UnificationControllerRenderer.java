package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class UnificationControllerRenderer implements BlockEntityRenderer<UnificationControllerEntity> {
    public UnificationControllerRenderer(BlockEntityRendererProvider.Context context) {}

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(UnificationSquareControllerRegistration.ENTITY.get(), UnificationControllerRenderer::new);
    }

    public static Object modelToken() {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(
                UnificationSquareControllerRegistration.BLOCK.get().defaultBlockState());
    }

    private record Face(BakedQuad quad, float shade) {}

    /** Cache only exposed faces. Every group has an independent connected-texture neighborhood. */
    public static final class Mesh {
        private final List<Face> faces = new ArrayList<>();

        public Mesh(Collection<UnificationStructure.Cell> cells) {
            var states = new HashMap<BlockPos, BlockState>();
            for (var cell : cells) states.put(cell.pos(), cell.block().defaultBlockState());
            var view = new BlockGetter() {
                @Override public BlockState getBlockState(BlockPos p) { return states.getOrDefault(p, Blocks.AIR.defaultBlockState()); }
                @Override public FluidState getFluidState(BlockPos p) { return getBlockState(p).getFluidState(); }
                @Override public BlockEntity getBlockEntity(BlockPos p) { return null; }
                @Override public int getMinBuildHeight() { return -64; }
                @Override public int getHeight() { return 128; }
            };
            var random = RandomSource.create(42);
            var renderer = Minecraft.getInstance().getBlockRenderer();
            for (var cell : cells) {
                var pos = cell.pos();
                var state = states.get(pos);
                var model = renderer.getBlockModel(state);
                var data = model instanceof ConstraintCubeClient.ConnectedModel connected
                        ? connected.connections(view, pos, state, ModelData.EMPTY) : ModelData.EMPTY;
                for (var dir : Direction.values()) {
                    if (states.containsKey(pos.relative(dir))) continue;
                    float shade = dir == Direction.UP ? 1 : dir == Direction.DOWN ? .62f : dir.getAxis() == Direction.Axis.X ? .88f : .76f;
                    random.setSeed(42);
                    for (var quad : model.getQuads(state, dir, random, data, RenderType.solid())) add(pos, quad, shade);
                }
                random.setSeed(42);
                for (var quad : model.getQuads(state, null, random, data, RenderType.solid())) add(pos, quad, 1);
            }
        }

        // Bake the translation once. Model quads are shared by the atlas and must never be modified.
        private void add(BlockPos pos, BakedQuad quad, float shade) {
            var data = quad.getVertices().clone();
            int stride = data.length / 4;
            for (int i = 0; i < data.length; i += stride) {
                data[i] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i]) + pos.getX() - .5f);
                data[i+1] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i+1]) + pos.getY() - .5f);
                data[i+2] = Float.floatToRawIntBits(Float.intBitsToFloat(data[i+2]) + pos.getZ() - .5f);
            }
            faces.add(new Face(new BakedQuad(data, quad.getTintIndex(), quad.getDirection(), quad.getSprite(),
                    quad.isShade(), quad.hasAmbientOcclusion()), shade));
        }

        public void draw(PoseStack pose, MultiBufferSource buffers) {
            var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
            var transform = pose.last();
            for (var face : faces)
                vertices.putBulkData(transform, face.quad, face.shade, face.shade, face.shade, 1,
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    /** JEI projects along its rotated Z axis, independently of the player's camera. */
    public static void drawParts(PoseStack poses, MultiBufferSource buffers, double seconds) {
        var m = poses.last().pose();
        var direction = new Vector3f(m.m02(), m.m12(), m.m22()).normalize();
        poses.pushPose();
        poses.translate(0, UnificationStructure.CENTER_Y, 0);
        RipperCore.draw(poses.last().pose(), buffers, seconds, direction, true);
        poses.popPose();
    }

    private record CoreDraw(Matrix4f model, double seconds, Vector3f eye) {}
    private static final List<CoreDraw> deferred = new ArrayList<>();

    @Override public void render(UnificationControllerEntity be, float partial, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || !be.formed() || SpatialShaderCompat.shadowPass()) return;
        var center = be.getBlockPos().above(UnificationStructure.CENTER_Y).getCenter();
        var eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(center).toVector3f();
        poses.pushPose();
        poses.translate(.5, .5 + UnificationStructure.CENTER_Y, .5);
        double seconds = (be.getLevel().getGameTime() % 240 + partial) / 20d;
        if (SpatialShaderCompat.shaderPackActive()) {
            deferred.add(new CoreDraw(new Matrix4f(poses.last().pose()), seconds, eye));
        } else {
            RipperCore.draw(poses.last().pose(), buffers, seconds, eye, false);
        }
        poses.popPose();
        UnificationMovingRings.track(be);
    }

    // Shader packs composite clouds over pixels with no opaque depth. Draw after that pass,
    // while the world's depth buffer still masks the core behind the columns and terrain.
    @SubscribeEvent public static void afterLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            deferred.clear();
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || deferred.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var draw : deferred) {
            var model = new Matrix4f(event.getModelViewMatrix()).mul(draw.model);
            RipperCore.draw(model, buffers, draw.seconds, draw.eye, false);
            buffers.endBatch(RipperCoreMaterial.LIGHT);
        }
        deferred.clear();
    }

    @Override public AABB getRenderBoundingBox(UnificationControllerEntity be) {
        return new AABB(be.getBlockPos().above(UnificationStructure.CENTER_Y)).inflate(24);
    }
    @Override public boolean shouldRenderOffScreen(UnificationControllerEntity be) { return true; }
    @Override public int getViewDistance() { return 256; }
}
