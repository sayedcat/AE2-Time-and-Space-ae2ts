package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Iterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import org.ae2ts.ae2ts.block.TimeCoreAssembly;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation.Point;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class TimeCubeAnimationRenderer implements BlockEntityRenderer<AccessPortBlockEntity> {
    private static final ResourceLocation SURFACE=ResourceLocation.parse("ae2ts:textures/entity/time_polyhedron_surface.png");
    private static final Vector3f KEY=new Vector3f(-.55F,1F,.6F).normalize();
    private static final Vector3f FILL=new Vector3f(.8F,.3F,-.6F).normalize();
    private static final int FULL_LIGHT=15728880;
    // Kept for compatibility with the previous optional smoke probe.
    public static final int CYAN_RED=188,CYAN_GREEN=235,CYAN_BLUE=242;
    private record RingQuad(BlockPos offset,BakedQuad quad){}
    private record MeshCell(BlockPos offset,net.minecraft.world.level.block.Block block) {}
    private final ArrayList<RingQuad> upper=new ArrayList<>(),lower=new ArrayList<>();
    private Iterator<MeshCell> pendingRings;
    private final RandomSource ringRandom=RandomSource.create(42);
    private Object modelManager;
    private long sampledKey=Long.MIN_VALUE;
    private TimePolyhedronAnimation.Frame sampled;
    private final java.util.WeakHashMap<AccessPortBlockEntity,TimeArrayVisualClock> clocks=new java.util.WeakHashMap<>();
    private final VertexBuffer[][] ringMeshes=new VertexBuffer[2][6];
    private int pendingUpload;
    private final org.joml.Matrix4f ringView=new org.joml.Matrix4f();
    private static long frameEpoch;
    private long lastPrepareFrame=Long.MIN_VALUE;
    public static void beginFrame(){frameEpoch++; TimeArrayV6Renderer.beginFrame();}
    public TimeCubeAnimationRenderer(BlockEntityRendererProvider.Context context){}
    // Both shells span many sections: the controller section must not gate the whole structure.
    // NeoForge still frustum-culls global block entities using getRenderBoundingBox below.
    @Override public boolean shouldRenderOffScreen(AccessPortBlockEntity port){return true;}
    @Override public boolean shouldRender(AccessPortBlockEntity port,net.minecraft.world.phys.Vec3 camera){
        return getRenderBoundingBox(port).distanceToSqr(camera)<getViewDistance()*getViewDistance();
    }
    @Override public int getViewDistance(){return 160;}
    @Override public AABB getRenderBoundingBox(AccessPortBlockEntity port){
        if(port.isSpatialPort())return SpatialStructureRenderer.bounds(port);
        var p=port.getBlockPos();return new AABB(p).inflate(visible(port) ? 134 : 65);
    }
    public static boolean visible(AccessPortBlockEntity port){return port.getLevel()!=null&&port.cubeAnimationFormed(); }
    @Override public void render(AccessPortBlockEntity port,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(port.isSpatialPort()){SpatialStructureRenderer.render(port,partial,poses,buffers);return;}
        TimeArrayV6Renderer.render(port,partial,poses,buffers);
    }
    public static void renderPolyhedron(TimePolyhedronAnimation.Frame frame,Quaternionf rotation,PoseStack poses,MultiBufferSource buffers){
        renderPolyhedron(frame,rotation,poses,buffers,1);
    }
    private static void renderPolyhedron(TimePolyhedronAnimation.Frame frame,Quaternionf rotation,PoseStack poses,MultiBufferSource buffers,float alpha){
        if(alpha<=0)return;
        var out=buffers.getBuffer(alpha<1?RenderType.entityTranslucent(SURFACE):RenderType.entitySolid(SURFACE));
        var n=new Vector3f();
        for(var face:frame.mesh())for(var triangle:face.surface()){
            var normal=triangle.normal();n.set((float)normal.x(),(float)normal.y(),(float)normal.z()).rotate(rotation);
            float shade=.76F+Math.max(0,n.dot(KEY))*.20F+Math.max(0,n.dot(FILL))*.04F;
            vertex(out,poses.last(),triangle.a(),normal,triangle.color(),shade,alpha);
            vertex(out,poses.last(),triangle.b(),normal,triangle.color(),shade,alpha);
            vertex(out,poses.last(),triangle.c(),normal,triangle.color(),shade,alpha);
            vertex(out,poses.last(),triangle.c(),normal,triangle.color(),shade,alpha);
        }
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,TimePolyhedronAnimation.DrawVertex vertex,Point normal,int color,float shade,float alpha){
            var p=vertex.point();
            out.addVertex(pose,(float)p.x(),(float)p.y(),(float)p.z()).setColor(((color>>16)&255)/255f*shade,((color>>8)&255)/255f*shade,(color&255)/255f*shade,alpha)
                    .setUv(vertex.u(),vertex.v()).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_LIGHT)
                    .setNormal(pose,(float)normal.x(),(float)normal.y(),(float)normal.z());
    }
    private static void starVertex(VertexConsumer out,PoseStack.Pose pose,Point p,int color,float alpha){
        out.addVertex(pose,(float)p.x(),(float)p.y(),(float)p.z())
                .setColor(((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f,alpha)
                .setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_LIGHT).setNormal(pose,0,1,0);
    }
    private static void renderStars(double seconds,PoseStack poses,MultiBufferSource buffers){
        float global=(float)TimeStarRingAnimation.opacity(seconds);if(global<=0)return;
        for(var arc:TimeStarRingAnimation.arcsView()){
            float alpha=global*(float)TimeStarRingAnimation.trackOpacity(arc.track().index(),seconds);
            if(alpha<=0)continue;
            poses.pushPose();poses.mulPose(TimeStarRingAnimation.rotation(arc.track(),seconds));
            var out=buffers.getBuffer(RenderType.beaconBeam(SURFACE,alpha<1));
            for(var q:arc.mesh()){
                starVertex(out,poses.last(),q.a(),q.color(),alpha);starVertex(out,poses.last(),q.b(),q.color(),alpha);
                starVertex(out,poses.last(),q.c(),q.color(),alpha);starVertex(out,poses.last(),q.d(),q.color(),alpha);
                starVertex(out,poses.last(),q.d(),q.color(),alpha);starVertex(out,poses.last(),q.c(),q.color(),alpha);
                starVertex(out,poses.last(),q.b(),q.color(),alpha);starVertex(out,poses.last(),q.a(),q.color(),alpha);
            }
            poses.popPose();
        }
    }
    private static void renderOutline(TimePolyhedronAnimation.Frame frame,double seconds,PoseStack poses,MultiBufferSource buffers){
        float alpha=(float)TimePolyhedronAnimation.outlineOpacity(seconds);if(alpha<=0)return;
        var out=buffers.getBuffer(RenderType.beaconBeam(SURFACE,true));
        double progress=TimePolyhedronAnimation.sweep(seconds,.15,2.3);
        for(var face:frame.faces())for(int i=0;i<face.points().size();i++){
            var a=face.points().get(i);var b=face.points().get((i+1)%face.points().size());var center=a.add(b).mul(.5);
            a=center.add(a.sub(center).mul(progress));b=center.add(b.sub(center).mul(progress));
            var side=b.sub(a).cross(face.normal()).normal().mul(.025);
            for(var p:List.of(a.sub(side),a.add(side),b.add(side),b.sub(side)))
                vertex(out,poses.last(),new TimePolyhedronAnimation.DrawVertex(p,.5f,.5f),face.normal(),0x8ed6e5,1,alpha);
        }
    }
    private HashMap<BlockPos,net.minecraft.world.level.block.Block> ringCells;
    private final net.minecraft.world.level.BlockGetter ringBlockView=new net.minecraft.world.level.BlockGetter(){
        @Override public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos pos){
            var block=ringCells.get(pos);return (block==null?net.minecraft.world.level.block.Blocks.AIR:block).defaultBlockState();
        }
        @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos pos){return getBlockState(pos).getFluidState();}
        @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos pos){return null;}
        @Override public int getMinBuildHeight(){return 0;}
        @Override public int getHeight(){return TimeCoreAssembly.CENTER_Y+2;}
    };
    private void prepareRings(){
        var manager=Minecraft.getInstance().getModelManager();
        var sentinel=manager.getBlockModelShaper().getBlockModel(RecursiveTimeEntropyBlueprint.cells().getFirst().block().defaultBlockState());
        if(modelManager!=sentinel){
            for(var ring:ringMeshes)for(int i=0;i<ring.length;i++){if(ring[i]!=null)ring[i].close();ring[i]=null;}
            pendingUpload=0;
            modelManager=sentinel;
            upper.clear();lower.clear();ringCells=new HashMap<>();var pending=new ArrayList<MeshCell>();
            for(var cell:RecursiveTimeEntropyBlueprint.cells())if(TimeArrayMovingRings.ringY(cell.offset().getY())){
                ringCells.put(cell.offset(),cell.block());pending.add(new MeshCell(cell.offset(),cell.block()));
            }
            pendingRings=pending.iterator();
        }
        if(lastPrepareFrame==frameEpoch)return;
        lastPrepareFrame=frameEpoch;
        if(!pendingRings.hasNext()){
            if(pendingUpload<12){int index=pendingUpload++;uploadRing(index/6,Direction.values()[index%6]);}
            return;
        }
        var renderer=Minecraft.getInstance().getBlockRenderer();var random=ringRandom;
        long deadline=System.nanoTime()+1_000_000;int count=0;
        while(pendingRings.hasNext()&&count++<64){
            var cell=pendingRings.next();var pos=cell.offset();var state=cell.block().defaultBlockState();var model=renderer.getBlockModel(state);
            // Only this rigid ring's blueprint neighbors participate; no live-world reads during motion.
            var data=model instanceof ConstraintCubeClient.ConnectedModel connected?connected.connections(ringBlockView,pos,state,ModelData.EMPTY):ModelData.EMPTY;
            var result=TimeArrayMovingRings.upperRingY(pos.getY())?upper:lower;
            for(var dir:Direction.values()){
                if(ringCells.containsKey(pos.relative(dir)))continue;
                random.setSeed(42);
                for(var quad:model.getQuads(state,dir,random,data,RenderType.solid()))result.add(new RingQuad(pos,quad));
            }
            random.setSeed(42);
            for(var quad:model.getQuads(state,null,random,data,RenderType.solid()))result.add(new RingQuad(pos,quad));
            if(System.nanoTime()>=deadline)break;
        }
    }
    private void uploadRing(int ring,Direction direction){
        var type=TimeArrayRingMaterial.TYPE;
        try(var memory=new ByteBufferBuilder(262144)){
            var builder=new BufferBuilder(memory,type.mode(),type.format());var pose=new PoseStack();
            for(var face:ring==0?upper:lower){
                if(face.quad.getDirection()!=direction)continue;
                pose.pushPose();pose.translate(face.offset.getX()-.5,face.offset.getY(),face.offset.getZ()-.5);
                builder.putBulkData(pose.last(),face.quad,1,1,1,1,FULL_LIGHT,OverlayTexture.NO_OVERLAY);pose.popPose();
            }
            var data=builder.build();if(data==null)return;
            var mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);mesh.bind();mesh.upload(data);VertexBuffer.unbind();
            ringMeshes[ring][direction.ordinal()]=mesh;
        }
    }
    private void renderRing(int ring,double angle,PoseStack poses){
        poses.pushPose();poses.translate(.5,0,.5);poses.mulPose(Axis.YP.rotation((float)angle));
        var rotation=new Quaternionf().rotationY((float)angle);
        var n=new Vector3f();
        ringView.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
        var type=TimeArrayRingMaterial.TYPE;type.setupRenderState();
        try{for(var direction:Direction.values()){
            var mesh=ringMeshes[ring][direction.ordinal()];if(mesh==null)continue;
            n.set(direction.getStepX(),direction.getStepY(),direction.getStepZ()).rotate(rotation);
            float shade=.53F+Math.max(0,n.dot(KEY))*.52F*.85F+Math.max(0,n.dot(FILL))*.15F*.65F;
            RenderSystem.setShaderColor(shade,shade,shade,1);mesh.bind();
            mesh.drawWithShader(ringView,RenderSystem.getProjectionMatrix(),RenderSystem.getShader());
        }}finally{VertexBuffer.unbind();RenderSystem.setShaderColor(1,1,1,1);type.clearRenderState();}
        poses.popPose();
    }
}
