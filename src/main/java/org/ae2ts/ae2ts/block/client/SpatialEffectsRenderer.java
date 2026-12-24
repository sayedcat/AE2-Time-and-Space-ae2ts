package org.ae2ts.ae2ts.block.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.client.renderer.ShaderInstance;
import org.ae2ts.ae2ts.spatial.SpatialMotion;
import org.ae2ts.ae2ts.spatial.SpatialStructure;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class SpatialEffectsRenderer {
    private record Batch(int family,int first,int count,int segments,float width,float[] color,float alpha){}
    private record Definition(double duration,List<Batch> batches){}
    private static final Definition DEFINITION=load();
    private static final SpatialMotion.Part[] LOCKS=new SpatialMotion.Part[6];
    private static final String[] ANCHOR_UNIFORMS={"Anchor0","Anchor1","Anchor2","Anchor3","Anchor4","Anchor5"};
    private static final Matrix4f LOCK_POSE=new Matrix4f();
    private static final Quaternionf ROTATION=new Quaternionf();
    private static final Vector3f POSITION=new Vector3f();
    private static VertexBuffer mesh;
    private static ShaderInstance meshShader;
    static{
        for(var part:SpatialMotion.definition().parts())if(part.name().startsWith("lock-")){
            var fields=part.name().split("-",3);int axis=Integer.parseInt(fields[1]);
            LOCKS[axis*2+(fields[2].startsWith("-")?1:0)]=part;
        }
        for(var lock:LOCKS)if(lock==null)throw new IllegalStateException("Missing spatial effect anchor");
    }
    private static Definition load(){
        try(var in=SpatialEffectsRenderer.class.getResourceAsStream("/assets/ae2ts/structure_animations/spatial_effects.json")){
            if(in==null)throw new IllegalStateException("Missing spatial effect topology");
            var definition=new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Definition.class);
            if(definition.duration()!=SpatialMotion.definition().duration())throw new IllegalStateException("Spatial effect cycle differs from motion");
            return definition;
        }catch(java.io.IOException e){throw new IllegalStateException(e);}
    }
    static void reset(){
        if(mesh!=null)mesh.close();mesh=null;meshShader=null;
    }
    private static void vertex(BufferBuilder builder,Batch batch,int item,int segment,float end,float side){
        var color=batch.color();
        builder.addVertex(batch.family(),item,segment).setColor(color[0],color[1],color[2],batch.alpha()).setUv(end,side);
    }
    private static void prepare(ShaderInstance shader){
        if(mesh!=null&&meshShader==shader)return;
        reset();
        try(var memory=new ByteBufferBuilder(524288)){
            var builder=new BufferBuilder(memory,VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            for(var batch:DEFINITION.batches())for(int item=batch.first();item<batch.first()+batch.count();item++)
                for(int segment=0;segment<batch.segments();segment++){
                    float width=batch.width()/2;
                    vertex(builder,batch,item,segment,0,-width);vertex(builder,batch,item,segment,0,width);
                    vertex(builder,batch,item,segment,1,width);vertex(builder,batch,item,segment,1,-width);
                }
            mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);
            try{mesh.bind();mesh.upload(builder.buildOrThrow());}finally{VertexBuffer.unbind();}
            meshShader=shader;
        }
    }
    static void render(double time,Matrix4f modelView){
        var shader=SpatialStructureMaterial.effectsShader();if(shader==null)return;
        prepare(shader);
        shader.safeGetUniform("EffectTime").set((float)time);
        shader.safeGetUniform("StructureScale").set(SpatialStructure.EFFECT_SCALE);
        shader.safeGetUniform("ViewForward").set(modelView.m02(),modelView.m12(),modelView.m22());
        for(int i=0;i<LOCKS.length;i++){
            var lock=LOCKS[i];var center=lock.center();
            SpatialMotion.pose(lock,time,LOCK_POSE,ROTATION).transformPosition(
                    POSITION.set((float)center[0],(float)center[1],(float)center[2]));
            shader.safeGetUniform(ANCHOR_UNIFORMS[i]).set(POSITION.x,POSITION.y,POSITION.z);
        }
        var type=SpatialStructureMaterial.EFFECTS;type.setupRenderState();
        try{
            mesh.bind();mesh.drawWithShader(modelView,RenderSystem.getProjectionMatrix(),shader);
        }finally{VertexBuffer.unbind();type.clearRenderState();}
    }
    private SpatialEffectsRenderer(){}
}
