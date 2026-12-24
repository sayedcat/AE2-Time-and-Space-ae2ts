package org.ae2ts.ae2ts.engraver.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.engraver.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeEngraverRenderer implements BlockEntityRenderer<TimeEngraverBlockEntity>{
    private static final ResourceLocation WHITE=ResourceLocation.parse("ae2ts:textures/block/spacetime_assembly_unit/light.png");
    public TimeEngraverRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(TimeEngraverRegistration.ENTITY.get(),TimeEngraverRenderer::new);}
    @Override public int getViewDistance(){return 48;}
    @Override public void render(TimeEngraverBlockEntity be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(!be.animationVisible()||be.getLevel()==null)return;
        poses.pushPose();poses.translate(.5,0,.5);
        poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees(switch(be.getBlockState().getValue(TimeEngraverBlock.FACING)){case EAST->-90;case SOUTH->180;case WEST->90;default->0;}));
        poses.translate(-.5,0,-.5);draw(poses,buffers,be.animationSeconds(partial),be.visualCardCount());poses.popPose();
    }
    public static void draw(PoseStack poses,MultiBufferSource buffers,double seconds,int cards){
        var out=buffers.getBuffer(RenderType.entityTranslucent(WHITE));
        for(var p:TimeEngraverAnimation.cached(seconds,cards)){
            // MC UV layout: top u=+x/v=+z, north u=+x/v=-y.
            double x=p.x()/16.0,X=(p.x()+1)/16.0;
            if(p.top()){
                double z=p.y()/16.0,Z=(p.y()+1)/16.0,y=1.00015;
                emit(out,poses.last(),x,y,z,p.color());emit(out,poses.last(),x,y,Z,p.color());emit(out,poses.last(),X,y,Z,p.color());emit(out,poses.last(),X,y,z,p.color());
            }else{
                double y=1-(p.y()+1)/16.0,Y=1-p.y()/16.0,z=-.00015;
                emit(out,poses.last(),X,Y,z,p.color());emit(out,poses.last(),X,y,z,p.color());emit(out,poses.last(),x,y,z,p.color());emit(out,poses.last(),x,Y,z,p.color());
            }
        }
    }
    private static void emit(VertexConsumer out,PoseStack.Pose pose,double x,double y,double z,int c){out.addVertex(pose,(float)x,(float)y,(float)z).setColor((c>>16&255)/255f,(c>>8&255)/255f,(c&255)/255f,1).setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,1,0);}
}
