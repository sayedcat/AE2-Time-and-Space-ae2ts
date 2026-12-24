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
    private static final List<VertexBuffer> MESHES=new ArrayList<>();
    private static Object sentinel;
    private static final Map<BlockPos,HollowBlockEntity> ACTIVE=new HashMap<>();
    // Chunk builders read this off-thread: publish a complete snapshot in one write.
    private static volatile Long2ObjectMap<Block> HIDDEN=Long2ObjectMaps.emptyMap();
    private static Set<Long> dirtySections=Set.of();
    private static int visibilityRefresh;
    private static Object world;
    private static final RenderType TYPE=HollowMaterial.TYPE;
    private static List<List<HollowStructure.Cell>> pieces;
    private static List<HollowMotion.LinkPose> linkPoses;
    private static Map<BlockPos,BlockState> states;
    private static net.minecraft.world.level.BlockGetter view;
    private static Iterator<Map.Entry<BlockPos,BlockState>> pending;
    private static ByteBufferBuilder memory;
    private static BufferBuilder builder;
    private static final PoseStack BAKE_POSES=new PoseStack();
    private static final RandomSource RANDOM=RandomSource.create(42);
    private static long frameEpoch,lastPrepareFrame=Long.MIN_VALUE;
    private final Matrix4f inner=new Matrix4f(),base=new Matrix4f(),draw=new Matrix4f(),transform=new Matrix4f();
    private final org.joml.Quaternionf facingRotation=new org.joml.Quaternionf();
    @SubscribeEvent public static void frame(RenderFrameEvent.Pre event){frameEpoch++;}
    public HollowRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(HollowRegistration.ENTITY.get(),HollowRenderer::new);}
    private static void rebuild(){
        var old=new LongOpenHashSet(HIDDEN.keySet());var next=new Long2ObjectOpenHashMap<Block>();
        for(var be:ACTIVE.values()){
            for(var c:HollowStructure.ring())next.put(c.at(be.getBlockPos(),be.facing()).asLong(),c.block());
            for(var c:HollowStructure.additions())next.put(c.at(be.getBlockPos(),be.facing()).asLong(),c.block());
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
        boolean changed=ACTIVE.entrySet().removeIf(e->!mc.level.hasChunkAt(e.getKey())||mc.level.getBlockEntity(e.getKey())!=e.getValue()||!e.getValue().visualFormed());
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
    private static void prepare(){
        if(pieces==null){var list=new ArrayList<List<HollowStructure.Cell>>();list.add(HollowStructure.ring());list.add(HollowStructure.cage());for(var link:HollowStructure.links())list.add(link.cells());pieces=List.copyOf(list);linkPoses=HollowStructure.links().stream().map(HollowMotion.LinkPose::new).toList();}
        var mc=Minecraft.getInstance();var model=mc.getBlockRenderer().getBlockModel(pieces.getFirst().getFirst().block().defaultBlockState());
        if(sentinel!=model){
            for(var mesh:MESHES)mesh.close();MESHES.clear();sentinel=model;
            if(memory!=null)memory.close();memory=null;builder=null;pending=null;states=null;view=null;
            if(!ACTIVE.isEmpty()){ACTIVE.clear();rebuild();}
        }
        if(lastPrepareFrame==frameEpoch)return;lastPrepareFrame=frameEpoch;
        if(MESHES.size()==pieces.size())return;
        if(pending==null)startPiece(pieces.get(MESHES.size()));
        long deadline=System.nanoTime()+1_000_000;int count=0;
        while(pending.hasNext()&&count++<64){
            var entry=pending.next();var p=entry.getKey();var state=entry.getValue();var blockModel=mc.getBlockRenderer().getBlockModel(state);
            var data=blockModel instanceof ConstraintCubeClient.ConnectedModel connected?connected.connections(view,p,state,ModelData.EMPTY):ModelData.EMPTY;
            BAKE_POSES.pushPose();BAKE_POSES.translate(p.getX()-.5,p.getY()-.5,p.getZ()-.5);
            for(var face:Direction.values()){
                if(states.containsKey(p.relative(face)))continue;
                float shade=face==Direction.UP?1:face==Direction.DOWN?.78f:face.getAxis()==Direction.Axis.Z?.94f:.88f;
                RANDOM.setSeed(42);for(var quad:blockModel.getQuads(state,face,RANDOM,data,TYPE))builder.putBulkData(BAKE_POSES.last(),quad,shade,shade,shade,1,15728880,OverlayTexture.NO_OVERLAY);
            }
            BAKE_POSES.popPose();if(System.nanoTime()>=deadline)break;
        }
        if(!pending.hasNext()){
            var mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);
            try{mesh.bind();mesh.upload(builder.buildOrThrow());MESHES.add(mesh);}catch(RuntimeException error){mesh.close();throw error;}finally{VertexBuffer.unbind();memory.close();memory=null;builder=null;pending=null;states=null;view=null;}
        }
    }
    private static void startPiece(List<HollowStructure.Cell> cells){
        states=new HashMap<>();for(var c:cells)states.put(new BlockPos(c.x(),c.y()-24,c.depth()-24),c.block().defaultBlockState());
        view=new net.minecraft.world.level.BlockGetter(){
            @Override public BlockState getBlockState(BlockPos p){return states.getOrDefault(p,Blocks.AIR.defaultBlockState());}
            @Override public FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
            @Override public BlockEntity getBlockEntity(BlockPos p){return null;}
            @Override public int getMinBuildHeight(){return -24;}@Override public int getHeight(){return 49;}
        };
        pending=states.entrySet().iterator();memory=new ByteBufferBuilder(131072);builder=new BufferBuilder(memory,TYPE.mode(),TYPE.format());
    }
    public static Matrix4f motion(double seconds,Matrix4f out){return HollowMotion.inner(seconds,out);}
    @Override public void render(HollowBlockEntity be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(!be.visualFormed())return;
        prepare();
        if(MESHES.size()!=pieces.size())return;
        boolean changed=ACTIVE.put(be.getBlockPos(),be)!=be;
        if(changed)rebuild();
        poses.pushPose();poses.translate(.5,24.5,.5);var back=be.facing().getOpposite();poses.translate(back.getStepX()*24,0,back.getStepZ()*24);
        // The ring is centred on block centres. Its geometry has one-block cube coordinates.
        poses.mulPose(facingRotation.rotationY((float)Math.toRadians(switch(be.facing()){case NORTH->0;case SOUTH->180;case EAST->-90;default->90;})));
        motion(Math.max(0,(be.getLevel().getGameTime()-be.visualStart()+partial)/20.0),inner);
        base.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
        TYPE.setupRenderState();try{
            draw.set(base).mul(inner);draw(MESHES.get(0),draw);draw(MESHES.get(1),draw);
            for(int i=0;i<linkPoses.size();i++)draw(MESHES.get(i+2),draw.set(base).mul(linkPoses.get(i).matrix(inner,transform)));
        }finally{VertexBuffer.unbind();TYPE.clearRenderState();poses.popPose();}
    }
    private static void draw(VertexBuffer mesh,Matrix4f matrix){mesh.bind();mesh.drawWithShader(matrix,RenderSystem.getProjectionMatrix(),RenderSystem.getShader());}
    @Override public boolean shouldRenderOffScreen(HollowBlockEntity be){return true;}
    @Override public boolean shouldRender(HollowBlockEntity be,net.minecraft.world.phys.Vec3 camera){return getRenderBoundingBox(be).distanceToSqr(camera)<160*160;}
    @Override public int getViewDistance(){return 160;}
    @Override public AABB getRenderBoundingBox(HollowBlockEntity be){return new AABB(be.getBlockPos()).inflate(75);}
}
