package org.ae2ts.ae2ts.yggdrasil.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import org.ae2ts.ae2ts.yggdrasil.YggdrasilHeartcoreBlockEntity;
import org.joml.Matrix4f;

public final class YggdrasilOriginRenderer {
    private static final VertexBuffer[] MESHES=new VertexBuffer[2];
    private static final int[] VERTICES=new int[2];
    private static final Matrix4f MODEL_VIEW=new Matrix4f();
    private static int uploads;
    static void reset(){
        for(int i=0;i<MESHES.length;i++){if(MESHES[i]!=null)MESHES[i].close();MESHES[i]=null;VERTICES[i]=0;}
    }
    public static int uploads(){return uploads;}
    public static int vertices(int lod){return VERTICES[lod];}
    private static void vertex(BufferBuilder b,int family,int item,float q,float other,float side,float alpha){
        boolean gold=family==1||family==3||family==6||family==7||family==8||family==10;
        b.addVertex(family,item,q).setUv(other,side).setColor(gold?.88f:.32f,gold?.75f:.76f,gold?.36f:1f,alpha);
    }
    private static void ribbon(BufferBuilder b,int family,int count,int segments,float width,float alpha){
        for(int i=0;i<count;i++)for(int j=0;j<segments;j++){
            float a=(float)j/segments,z=(float)(j+1)/segments;
            vertex(b,family,i,a,z,-width,alpha);vertex(b,family,i,a,z,width,alpha);
            vertex(b,family,i,z,a,width,alpha);vertex(b,family,i,z,a,-width,alpha);
        }
    }
    private static void sprites(BufferBuilder b,int family,int count,float alpha){
        for(int i=0;i<count;i++){
            vertex(b,family,i,0,-1,-1,alpha);vertex(b,family,i,0,1,-1,alpha);
            vertex(b,family,i,0,1,1,alpha);vertex(b,family,i,0,-1,1,alpha);
        }
    }
    private static void prepare(int lod){
        if(MESHES[lod]!=null)return;
        int div=lod==0?1:2;
        try(var memory=new ByteBufferBuilder(262144)){
            var b=new BufferBuilder(memory,VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            ribbon(b,0,10,96/div,.045f,.43f);
            ribbon(b,1,3,160/div,.038f,.33f);
            ribbon(b,2,13,64/div,.035f,.16f);
            ribbon(b,3,8,64/div,.035f,.14f);
            ribbon(b,6,1,128/div,.035f,.16f);
            ribbon(b,10,3,64/div,.10f,.8f);
            sprites(b,4,lod==0?170:56,.38f);sprites(b,5,lod==0?44:16,.5f);
            sprites(b,7,1,.35f);sprites(b,8,3,.3f);sprites(b,9,3,1);
            var data=b.buildOrThrow();VERTICES[lod]=data.drawState().vertexCount();
            var mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);
            try{mesh.bind();mesh.upload(data);MESHES[lod]=mesh;uploads++;}
            catch(Throwable e){mesh.close();throw e;}
            finally{VertexBuffer.unbind();}
        }
    }
    public static boolean visible(YggdrasilHeartcoreBlockEntity be){return be.formed()&&!be.isRemoved()&&be.getLevel()!=null;}
    public static void render(YggdrasilHeartcoreBlockEntity be,float partial,PoseStack poses){
        if(!visible(be))return;
        var shader=YggdrasilOriginMaterial.shader();if(shader==null)return;
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var pos=be.getBlockPos();
        double dx=camera.x-pos.getX(),dy=camera.y-pos.getY(),dz=camera.z-pos.getZ();
        int lod=dx*dx+dy*dy+dz*dz>112*112?1:0;
        prepare(lod);
        float scale=be.visualScale();
        poses.pushPose();
        try{
            poses.translate(.5+(scale==3?4:2),.5-(scale==3?95:32),.5-(scale==3?2:0));
            poses.scale(scale,scale,scale);
            MODEL_VIEW.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
            // Common period for stars and the 24/32/39/15/19s secondary flows.
            shader.safeGetUniform("EffectTime").set((float)(be.animationSeconds(partial)%118560));
            shader.safeGetUniform("ViewRight").set(MODEL_VIEW.m00(),MODEL_VIEW.m10(),MODEL_VIEW.m20());
            shader.safeGetUniform("ViewUp").set(MODEL_VIEW.m01(),MODEL_VIEW.m11(),MODEL_VIEW.m21());
            shader.safeGetUniform("ViewForward").set(MODEL_VIEW.m02(),MODEL_VIEW.m12(),MODEL_VIEW.m22());
            var type=YggdrasilOriginMaterial.TYPE;type.setupRenderState();
            try{MESHES[lod].bind();MESHES[lod].drawWithShader(MODEL_VIEW,RenderSystem.getProjectionMatrix(),shader);}
            finally{VertexBuffer.unbind();type.clearRenderState();}
        }finally{poses.popPose();}
    }
    private YggdrasilOriginRenderer(){}
}
