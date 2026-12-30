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
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class UnificationControllerRenderer implements BlockEntityRenderer<UnificationControllerEntity> {
    public UnificationControllerRenderer(BlockEntityRendererProvider.Context context) {}

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(UnificationSquareControllerRegistration.ENTITY.get(), UnificationControllerRenderer::new);
    }

    private static float angle(double degrees) { return (float) Math.toRadians(degrees % 360); }
    private static final Quaternionf MOUNT = new Quaternionf().rotateY(angle(80.54)).rotateX(angle(-25.21)).rotateZ(angle(1.77));

    // AE2TS-Orrery motion, in local axes. The core follows the inner ring with a 13 s phase lead.
    private record Band(double spin, double roll, Vector3f normal, Vector3f axis, Quaternionf align) {
        Band(double spin, double roll, float x, float y, float z, float rx, float ry, float rz) {
            this(spin, roll, new Vector3f(x,y,z).normalize(), new Vector3f(rx,ry,rz).normalize(),
                    new Quaternionf().rotationAxis((float)Math.atan2(Math.hypot(x,y), Math.abs(z)),
                            new Vector3f(-Math.signum(z)*y, Math.signum(z)*x, 0).normalize()));
        }
        Quaternionf rotation(double t) {
            return new Quaternionf(MOUNT).rotateAxis(angle(roll*t), axis).rotateAxis(angle(spin*t), normal).mul(align);
        }
    }
    private static final Band[] BANDS = {
            new Band(6,4.5,-.003f,.650f,-.760f,.866f,.350f,.358f),
            new Band(-11,-7.5,.004f,.986f,-.168f,-.420f,.280f,.863f),
            new Band(17,12,-.254f,.864f,.435f,.280f,-.880f,-.383f)
    };

    private static Object token;
    private static List<Mesh> parts;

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

    /** Called with the origin at the controller's center in both the world and JEI. */
    public static void drawParts(PoseStack poses, MultiBufferSource buffers, double seconds) {
        var current = modelToken();
        if (current != token || parts == null) {
            parts = UnificationStructure.movingParts().stream().map(group -> new Mesh(group.cells())).toList();
            token = current;
        }
        for (int i = 0; i < parts.size(); i++) {
            double t = (seconds + 116.6 + (i == 3 ? 13 : 0)) % 720;
            poses.pushPose();
            poses.translate(0, UnificationStructure.CENTER_Y, 0);
            poses.mulPose(BANDS[Math.min(i, 2)].rotation(t));
            poses.scale(.5f, .5f, .5f);
            parts.get(i).draw(poses, buffers);
            poses.popPose();
        }
    }

    @Override public void render(UnificationControllerEntity be, float partial, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null || !be.formed()) return;
        poses.pushPose();
        poses.translate(.5, .5, .5);
        drawParts(poses, buffers, (be.getLevel().getGameTime() % 14400 + partial) / 20d);
        poses.popPose();
    }

    @Override public AABB getRenderBoundingBox(UnificationControllerEntity be) {
        return new AABB(be.getBlockPos().above(UnificationStructure.CENTER_Y)).inflate(20);
    }
    @Override public boolean shouldRenderOffScreen(UnificationControllerEntity be) { return true; }
    @Override public int getViewDistance() { return 256; }
}
