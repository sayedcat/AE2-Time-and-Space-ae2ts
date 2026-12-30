package org.ae2ts.ae2ts.yggdrasil.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.ae2ts.ae2ts.yggdrasil.YggdrasilBlueprint;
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
    private static void vertex(BufferBuilder b,int family,int item,float q,float u,float v,float alpha){
        boolean gold=family==1||family==3||family==6||family==7||family==8;
        b.addVertex(family,item,q).setUv(u,v).setColor(gold?1f:.30f,gold?.78f:.84f,gold?.42f:1f,alpha);
    }
    // UV stores the half width (including the feathered edge) and side of each strip.
    private static void ribbon(BufferBuilder b,int family,int count,int segments,float width,float alpha){
        for(int i=0;i<count;i++)for(int j=0;j<segments;j++){
            float a=(float)j/segments,z=(float)(j+1)/segments;
            vertex(b,family,i,a,width,-1,alpha);vertex(b,family,i,a,width,1,alpha);
            vertex(b,family,i,z,width,1,alpha);vertex(b,family,i,z,width,-1,alpha);
        }
    }
    private static void sprites(BufferBuilder b,int family,int count,float alpha){
        for(int i=0;i<count;i++){
            vertex(b,family,i,0,-1,-1,alpha);vertex(b,family,i,0,1,-1,alpha);
            vertex(b,family,i,0,1,1,alpha);vertex(b,family,i,0,-1,1,alpha);
        }
    }
    // Sample only the shared, unscaled blueprint once. The old triple-size trees
    // use the same anchors through the model transform, without loading the legacy tree.
    private static final class Canopy {
        static final BlockPos[] tips=findTips();
        private static BlockPos[] findTips(){
            var result=new BlockPos[3*16];
            int[] best=new int[result.length];
            for(int y=40;y<=YggdrasilBlueprint.MAX_Y;y++){
                var layer=YggdrasilBlueprint.layer(y);
                int band=y<55?0:y<65?1:2;
                for(int i=0;i<layer.size();i++){
                    if(layer.kind()[i]!=2)continue;
                    int x=layer.x()[i],z=layer.z()[i];
                    int sector=(int)Math.floor(Math.atan2(z,x)*8/Math.PI+8)&15;
                    int index=band*16+sector;
                    int radiusSquared=x*x+z*z;
                    if(radiusSquared>best[index]){
                        best[index]=radiusSquared;
                        result[index]=new BlockPos(x,y,z);
                    }
                }
            }
            return result;
        }
    }
    private static void canopy(BufferBuilder b,int lod){
        for(int i=0;i<Canopy.tips.length;i++){
            var tip=Canopy.tips[i];
            // Keep one light per sector at distance, alternating heights.
            boolean persistent=i/16==(i%16)%3;
            if(tip==null||lod!=0&&!persistent)continue;
            for(int corner=0;corner<4;corner++){
                // The three normalized color bytes carry signed blueprint offsets.
                b.addVertex(5,i,persistent?1:0).setUv(corner==0||corner==3?-1:1,corner<2?-1:1)
                        .setColor(128+tip.getX(),128+tip.getY(),128+tip.getZ(),255);
            }
        }
    }
    private static void prepare(int lod){
        if(MESHES[lod]!=null)return;
        int div=lod==0?1:2;
        try(var memory=new ByteBufferBuilder(262144)){
            var b=new BufferBuilder(memory,VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            ribbon(b,0,10,80/div,.32f,.46f);
            ribbon(b,1,3,160/div,.24f,.49f);
            ribbon(b,2,13,32/div,.30f,.35f);
            ribbon(b,3,8,48/div,.29f,.39f);
            ribbon(b,6,1,128/div,.34f,.26f);
            sprites(b,4,lod==0?170:56,.74f);
            canopy(b,lod);
            // Only the first orbit can contain the Sun. Saturn's rings are shaded with its disc.
            sprites(b,7,1,.35f);sprites(b,8,1,.46f);sprites(b,9,3,1);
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
        double distanceSquared=dx*dx+dy*dy+dz*dz;
        int lod=distanceSquared>112*112?1:0;
        prepare(lod);
        float scale=be.visualScale();
        poses.pushPose();
        try{
            poses.translate(.5+(scale==3?4:2),.5-(scale==3?95:32),.5-(scale==3?2:0));
            poses.scale(scale,scale,scale);
            MODEL_VIEW.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
            // Wrap each clock before the float conversion so a long session keeps its sub-tick motion.
            double seconds=be.animationSeconds(partial);
            shader.safeGetUniform("OrbitClock").set((float)(seconds%24/24),(float)(seconds%78));
            shader.safeGetUniform("FlowClock").set((float)(seconds%32/32),(float)(seconds%15/15),
                    (float)(seconds%19/19),(float)(seconds%39/39));
            var projection=RenderSystem.getProjectionMatrix();
            float pixel=2f/Math.max(1f,Math.abs(projection.m11())*Minecraft.getInstance().getWindow().getHeight());
            float detail=(float)Math.clamp((112-Math.sqrt(distanceSquared))/20,0,1);
            shader.safeGetUniform("DrawInfo").set(scale,pixel,detail);
            var type=YggdrasilOriginMaterial.TYPE;type.setupRenderState();
            try{MESHES[lod].bind();MESHES[lod].drawWithShader(MODEL_VIEW,projection,shader);}
            finally{VertexBuffer.unbind();type.clearRenderState();}
        }finally{poses.popPose();}
    }
    private YggdrasilOriginRenderer(){}
}
