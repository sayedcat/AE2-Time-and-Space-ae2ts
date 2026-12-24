package org.ae2ts.ae2ts.dimension.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.ae2ts.ae2ts.dimension.*;
import org.ae2ts.ae2ts.lens.*;
import org.ae2ts.ae2ts.lens.client.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.GAME)
public final class CollapseLightRenderer {
    public static void receive(CollapseLightNetwork.Update packet){var l=Minecraft.getInstance().level;
        if(l!=null&&l.dimension().equals(TimeCollapseDimension.KEY))CollapseLight.clientRays(l,packet.rays());}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||org.ae2ts.ae2ts.block.client.SpatialShaderCompat.shadowPass())return;
        var mc=Minecraft.getInstance();var l=mc.level;if(l==null||!l.dimension().equals(TimeCollapseDimension.KEY))return;
        var buffers=mc.renderBuffers().bufferSource();var out=buffers.getBuffer(LensMaterial.BEAM);var poses=e.getPoseStack();
        var camera=e.getCamera().getPosition();poses.pushPose();poses.translate(-camera.x,-camera.y,-camera.z);
        for(var ray:CollapseLight.rays(l)){
            var shape=ray.shape();var start=Vec3.atCenterOf(ray.origin());
            if(start.distanceToSqr(camera)>96*96)continue;var dir=Vec3.atLowerCornerOf(ray.direction().getNormal());
            var side=dir.cross(new Vec3(0,1,0));if(side.lengthSqr()<.01)side=new Vec3(1,0,0);side=side.normalize();var up=dir.cross(side);
            for(int d=0;d<CollapseLight.APPROACH+CollapseLight.POST_ORIGIN_RANGE;d++){
                var p=ray.origin().relative(ray.direction(),d);var next=p.relative(ray.direction());
                if(!l.hasChunkAt(p)||!l.hasChunkAt(next)||!LensBeam.pass(l,p,shape))break;
                boolean lens=d+1>=CollapseLight.APPROACH&&LensBeam.sameLens(shape,l.getBlockState(next));
                boolean blocked=!lens&&!LensBeam.pass(l,next,shape);
                for(int strand=0;strand<8;strand++){
                    double angle=strand*Math.PI/4;var offset=side.scale(Math.cos(angle)*.065).add(up.scale(Math.sin(angle)*.065));
                    var endOffset=lens?LensRenderer.surfaceOffset(l.getBlockState(next),offset,dir):offset;
                    var from=start.add(offset).add(dir.scale(d));var end=start.add(endOffset).add(dir.scale(d+1));
                    if(blocked){
                        end=BeamContact.hit(l,next,from,ray.direction());
                        if(shape.getValue(GravitationalLensBlock.MOUNTED)){
                            var other=BeamContact.hit(l,LensBeam.partner(next,shape),from,ray.direction());
                            if(other!=null&&(end==null||from.distanceToSqr(other)<from.distanceToSqr(end)))end=other;
                        }
                    }
                    if(end!=null)LensRenderer.ray(out,poses.last(),from,end,.016,(d<CollapseLight.APPROACH?ray.brightness():Math.max(1,CollapseLight.POST_ORIGIN_RANGE-(d-CollapseLight.APPROACH)))*9);
                }
                if(lens||blocked)break;
            }
        }
        poses.popPose();buffers.endBatch(LensMaterial.BEAM);
    }
    private CollapseLightRenderer(){}
}
