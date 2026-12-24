package org.ae2ts.ae2ts.vector;

import java.util.LinkedHashMap;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.Ae2ts;

/** Merge only visible BER contributions for this render pass; never scan the world. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorTargetFaceRenderer {
    private record Face(BlockPos position,Direction side){}
    private record Draw(BlockPos origin,VectorFaceGeometry.Mark mark,int directions){}
    private static final LinkedHashMap<Face,Draw> faces=new LinkedHashMap<>();
    static void collect(BlockPos origin,VectorFaceGeometry.Mark mark,int directions){
        if(directions==0)return;
        var key=new Face(mark.position(),mark.face());var previous=faces.get(key);
        faces.put(key,previous==null?new Draw(origin,mark,directions):new Draw(previous.origin(),previous.mark(),previous.directions()|directions));
    }
    @SubscribeEvent public static void stage(RenderLevelStageEvent event){
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_ENTITIES){faces.clear();return;}
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES||faces.isEmpty())return;
        if(org.ae2ts.ae2ts.block.client.SpatialShaderCompat.shadowPass()){faces.clear();return;}
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        var out=buffers.getBuffer(Surface.TYPE);var poses=event.getPoseStack();var camera=event.getCamera().getPosition();
        for(var draw:faces.values()){
            poses.pushPose();poses.translate(draw.origin().getX()-camera.x,draw.origin().getY()-camera.y,draw.origin().getZ()-camera.z);
            var mark=draw.mark();
            if(draw.directions()==3){
                face(out,poses,mark.blueFrame(),0xD048E0E8);face(out,poses,mark.whiteFrame(),0xE0FFFFFF);
            }else face(out,poses,mark.surface(),draw.directions()==1?VectorFaceGeometry.CYAN:VectorFaceGeometry.WHITE);
            poses.popPose();
        }
        buffers.endBatch(Surface.TYPE);
    }
    private static void face(VertexConsumer out,PoseStack poses,float[] vertices,int color){
        for(int i=0;i<vertices.length;i+=3)out.addVertex(poses.last(),vertices[i],vertices[i+1],vertices[i+2]).setColor(color);
    }
    private static final class Surface extends RenderType {
        private static final RenderType TYPE=create("ae2ts_vector_target_face",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE).setCullState(NO_CULL).setTransparencyState(TRANSLUCENT_TRANSPARENCY).createCompositeState(false));
        private Surface(){super("unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,false,()->{},()->{});}
    }
    private VectorTargetFaceRenderer(){}
}
