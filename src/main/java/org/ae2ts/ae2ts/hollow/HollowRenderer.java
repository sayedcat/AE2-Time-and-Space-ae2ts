package org.ae2ts.ae2ts.hollow;

import java.util.*;
import it.unimi.dsi.fastutil.longs.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.client.ConstraintCubeClient;
import org.joml.Matrix4f;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HollowRenderer implements BlockEntityRenderer<HollowBlockEntity> {
    private static final Map<HollowBlueprint, MeshCache> CACHES = new IdentityHashMap<>();
    private record Visible(HollowBlockEntity entity, HollowBlueprint plan, Direction facing) {}
    private static Object sentinel;
    private static final Map<BlockPos,Visible> ACTIVE=new HashMap<>();
    // Chunk builders read this off-thread: publish a complete snapshot in one write.
    private static volatile Long2ObjectMap<Block> HIDDEN=Long2ObjectMaps.emptyMap();
    private static Set<Long> dirtySections=Set.of();
    private static int visibilityRefresh;
    private static Object world;
    private static final RenderType TYPE=HollowMaterial.TYPE;
    private static final Direction[] FACES = Direction.values();
    private final DimensionCubeMotion motion = new DimensionCubeMotion();
    private static final PoseStack BAKE_POSES=new PoseStack();
    private static final RandomSource RANDOM=RandomSource.create(42);
    private static long frameEpoch;
    private final Matrix4f inner=new Matrix4f(),base=new Matrix4f(),draw=new Matrix4f(),transform=new Matrix4f();
    private final org.joml.Quaternionf facingRotation=new org.joml.Quaternionf();
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre event){frameEpoch++;}
    public HollowRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(HollowRegistration.ENTITY.get(),HollowRenderer::new);}
    private static void rebuild(){
        var old=new LongOpenHashSet(HIDDEN.keySet());var next=new Long2ObjectOpenHashMap<Block>();
        for (var visible : ACTIVE.values()) {
            for (var piece : visible.plan.pieces()) {
                for (var c : piece) next.put(c.at(visible.entity.getBlockPos(), visible.facing).asLong(), c.block());
            }
        }
        HIDDEN=Long2ObjectMaps.unmodifiable(next);visibilityRefresh=0;
        old.addAll(HIDDEN.keySet());var sections=new HashSet<Long>();for(long key:old)sections.add(SectionPos.asLong(BlockPos.of(key)));
        dirtySections=Set.copyOf(sections);refreshSections();
    }
    private static void refreshSections(){
        var renderer=Minecraft.getInstance().levelRenderer;
        for(long key:dirtySections){var s=SectionPos.of(key);renderer.setSectionDirty(s.x(),s.y(),s.z());}
    }
    public static boolean hides(BlockPos pos,BlockState state){return HIDDEN.get(pos.asLong())==state.getBlock();}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();if(world!=mc.level){world=mc.level;ACTIVE.clear();HIDDEN=Long2ObjectMaps.emptyMap();dirtySections=Set.of();visibilityRefresh=0;}
        if(mc.level==null)return;
        boolean changed=ACTIVE.entrySet().removeIf(e -> {
            var visible=e.getValue();
            return !mc.level.hasChunkAt(e.getKey()) || mc.level.getBlockEntity(e.getKey())!=visible.entity
                    || !visible.entity.visualFormed() || visible.plan!=visible.entity.blueprint()
                    || visible.facing!=visible.entity.facing();
        });
        if(changed)rebuild();
        // Re-request after in-flight old chunk builds finish, and after late section loads.
        // Only sections containing moving blocks are touched; geometry and world blocks stay intact.
        if(!dirtySections.isEmpty()&&visibilityRefresh<100){
            visibilityRefresh++;
            if(visibilityRefresh==20||visibilityRefresh==60||visibilityRefresh==100){
                refreshSections();
            }
        }
    }
    @SubscribeEvent public static void chunkLoaded(net.neoforged.neoforge.event.level.ChunkEvent.Load event){
        if(!event.getLevel().isClientSide())return;
        Minecraft.getInstance().execute(()->{if(!ACTIVE.isEmpty())visibilityRefresh=0;});
    }
    private static MeshCache prepare(HollowBlueprint plan) {
        var renderer = Minecraft.getInstance().getBlockRenderer();
        var model = renderer.getBlockModel(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get().defaultBlockState());
        if (sentinel != model) {
            for (var cache : CACHES.values()) cache.close();
            CACHES.clear();
            sentinel = model;
            if (!ACTIVE.isEmpty()) {
                ACTIVE.clear();
                rebuild();
            }
        }
        var cache = CACHES.computeIfAbsent(plan, MeshCache::new);
        cache.prepare();
        return cache;
    }

    /** One incremental bake per layout, shared by all controllers and all render passes. */
    private static final class MeshCache {
        private final HollowBlueprint plan;
        private final List<VertexBuffer> meshes = new ArrayList<>();
        private final List<HollowMotion.LinkPose> linkPoses;
        private final Map<BlockPos, BlockState> states = new HashMap<>();
        private final net.minecraft.world.level.BlockGetter view = new net.minecraft.world.level.BlockGetter() {
            @Override public BlockState getBlockState(BlockPos pos) {
                return states.getOrDefault(pos, Blocks.AIR.defaultBlockState());
            }
            @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
            @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
            @Override public int getMinBuildHeight() { return -plan.centerY(); }
            @Override public int getHeight() { return plan.height(); }
        };
        private Iterator<Map.Entry<BlockPos, BlockState>> pending;
        private ByteBufferBuilder memory;
        private BufferBuilder builder;
        private long lastFrame = Long.MIN_VALUE;

        MeshCache(HollowBlueprint plan) {
            this.plan = plan;
            linkPoses = plan.links().stream().map(HollowMotion.LinkPose::new).toList();
        }

        boolean ready() { return meshes.size() == plan.pieces().size(); }

        void prepare() {
            if (ready() || lastFrame == frameEpoch) return;
            lastFrame = frameEpoch;
            long deadline = System.nanoTime() + 1_000_000;
            if (pending == null) {
                // Bake in the north-facing coordinate system. Keep the original legacy meshes intact.
                boolean legacy = !plan.links().isEmpty();
                for (var c : plan.pieces().get(meshes.size())) {
                    var p = new BlockPos(legacy ? c.x() : -c.x(), c.y() - plan.centerY(), c.depth() - plan.centerDepth());
                    states.put(p, c.block().defaultBlockState());
                }
                pending = states.entrySet().iterator();
                memory = new ByteBufferBuilder(131072);
                builder = new BufferBuilder(memory, TYPE.mode(), TYPE.format());
            }
            var renderer = Minecraft.getInstance().getBlockRenderer();
            int count = 0;
            while (pending.hasNext() && count++ < 256) {
                var entry = pending.next();
                var p = entry.getKey();
                var state = entry.getValue();
                var model = renderer.getBlockModel(state);
                var data = model instanceof ConstraintCubeClient.ConnectedModel connected
                        ? connected.connections(view, p, state, ModelData.EMPTY) : ModelData.EMPTY;
                BAKE_POSES.pushPose();
                BAKE_POSES.translate(p.getX() - .5, p.getY() - .5, p.getZ() - .5);
                for (var face : FACES) {
                    if (states.containsKey(p.relative(face))) continue;
                    float shade = face == Direction.UP ? 1 : face == Direction.DOWN ? .78f
                            : face.getAxis() == Direction.Axis.Z ? .94f : .88f;
                    RANDOM.setSeed(42);
                    for (var quad : model.getQuads(state, face, RANDOM, data, TYPE)) {
                        builder.putBulkData(BAKE_POSES.last(), quad, shade, shade, shade, 1,
                                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                    }
                }
                BAKE_POSES.popPose();
                if (System.nanoTime() >= deadline) break;
            }
            if (!pending.hasNext()) {
                var mesh = new VertexBuffer(VertexBuffer.Usage.STATIC);
                try {
                    mesh.bind();
                    mesh.upload(builder.buildOrThrow());
                    meshes.add(mesh);
                } catch (RuntimeException error) {
                    mesh.close();
                    throw error;
                } finally {
                    VertexBuffer.unbind();
                    memory.close();
                    memory = null;
                    builder = null;
                    pending = null;
                    states.clear();
                }
            }
        }

        void close() {
            for (var mesh : meshes) mesh.close();
            if (memory != null) memory.close();
        }
    }

    @Override public void render(HollowBlockEntity be, float partial, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (!be.visualFormed()) return;
        var plan = be.blueprint();
        var cache = prepare(plan);
        // Leave the real terrain visible until all pieces can be drawn in the same frame.
        if (!cache.ready()) return;
        var current = ACTIVE.get(be.getBlockPos());
        if (current == null || current.entity != be || current.plan != plan || current.facing != be.facing()) {
            ACTIVE.put(be.getBlockPos(), new Visible(be, plan, be.facing()));
            rebuild();
        }
        var back = be.facing().getOpposite();
        poses.pushPose();
        poses.translate(.5 + back.getStepX() * plan.centerDepth(), .5 + plan.centerY(),
                .5 + back.getStepZ() * plan.centerDepth());
        poses.mulPose(facingRotation.rotationY((float) Math.toRadians(switch (be.facing()) {
            case NORTH -> 0; case SOUTH -> 180; case EAST -> -90; default -> 90;
        })));
        base.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
        long ticks = Math.max(0, be.getLevel().getGameTime() - be.visualStart());
        TYPE.setupRenderState();
        try {
            if (be.legacy()) {
                HollowMotion.inner((ticks + partial) / 20.0, inner);
                draw.set(base).mul(inner);
                draw(cache.meshes.get(0), draw);
                draw(cache.meshes.get(1), draw);
                for (int i = 0; i < cache.linkPoses.size(); i++) {
                    draw(cache.meshes.get(i + 2), draw.set(base).mul(cache.linkPoses.get(i).matrix(inner, transform)));
                }
            } else {
                motion.update((ticks % DimensionCubeMotion.PERIOD_TICKS + partial) / 20.0);
                for (int i = 0; i < cache.meshes.size(); i++) {
                    draw(cache.meshes.get(i), draw.set(base).mul(motion.pose(i)));
                }
            }
        } finally {
            VertexBuffer.unbind();
            TYPE.clearRenderState();
            poses.popPose();
        }
    }
    private static void draw(VertexBuffer mesh,Matrix4f matrix){mesh.bind();mesh.drawWithShader(matrix,RenderSystem.getProjectionMatrix(),RenderSystem.getShader());}
    @Override public boolean shouldRenderOffScreen(HollowBlockEntity be){return true;}
    @Override public boolean shouldRender(HollowBlockEntity be,net.minecraft.world.phys.Vec3 camera){return getRenderBoundingBox(be).distanceToSqr(camera)<160*160;}
    @Override public int getViewDistance(){return 160;}
    @Override public AABB getRenderBoundingBox(HollowBlockEntity be){var plan=be.blueprint();
        var center=be.getBlockPos().relative(be.facing().getOpposite(),plan.centerDepth());
        return new AABB(center).inflate(plan.radius(),0,plan.radius()).expandTowards(0,be.legacy()?48:95,0);}
}
