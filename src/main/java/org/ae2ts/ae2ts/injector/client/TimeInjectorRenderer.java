package org.ae2ts.ae2ts.injector.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.injector.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeInjectorRenderer implements BlockEntityRenderer<TimeInjectorBlockEntity> {
    private static final ResourceLocation WHITE=ResourceLocation.parse("ae2ts:textures/block/spacetime_assembly_unit/light.png");
    public TimeInjectorRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(TimeInjectorRegistration.ENTITY.get(),TimeInjectorRenderer::new);}
    @Override public int getViewDistance(){return 48;}
    @Override public void render(TimeInjectorBlockEntity be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
        if(!be.animationVisible()||be.getLevel()==null)return;
        poses.pushPose();poses.translate(.5,0,.5);
        poses.mulPose(com.mojang.math.Axis.YP.rotationDegrees(switch(be.getBlockState().getValue(TimeInjectorBlock.FACING)){case EAST->-90;case SOUTH->180;case WEST->90;default->0;}));
        poses.translate(-.5,0,-.5);draw(poses,buffers,be.animationSeconds(partial),be.visualCardCount());poses.popPose();
    }
    public static void draw(PoseStack poses,MultiBufferSource buffers,double seconds,int cards){
        var out=buffers.getBuffer(RenderType.entityTranslucent(WHITE));
        for(var q:TimeInjectorAnimation.sampleCached(seconds,cards)){
            if(q.alpha()<=0)continue;
            emit(out,poses.last(),q.a(),q);emit(out,poses.last(),q.b(),q);emit(out,poses.last(),q.c(),q);emit(out,poses.last(),q.d(),q);
            emit(out,poses.last(),q.d(),q);emit(out,poses.last(),q.c(),q);emit(out,poses.last(),q.b(),q);emit(out,poses.last(),q.a(),q);
        }
    }
    private static void emit(VertexConsumer out,PoseStack.Pose pose,TimeInjectorAnimation.Point p,TimeInjectorAnimation.Quad q){out.addVertex(pose,(float)p.x()/16,(float)p.y()/16,(float)p.z()/16).setColor((q.color()>>16&255)/255f,(q.color()>>8&255)/255f,(q.color()&255)/255f,q.alpha()).setUv(.5f,.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose,0,1,0);}
}
