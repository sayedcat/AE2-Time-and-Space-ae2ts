package org.ae2ts.ae2ts.lens.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.lens.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class PrismRenderer<T extends PrismBlockEntity> implements BlockEntityRenderer<T>{
    public PrismRenderer(BlockEntityRendererProvider.Context context){}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(LensRegistration.PRISM_ENTITY.get(),PrismRenderer::new);
        e.registerBlockEntityRenderer(LensRegistration.PORT_ENTITY.get(),PrismRenderer::new);
        e.registerBlockEntityRenderer(LensRegistration.WAVE_ENTITY.get(),PrismRenderer::new);
    }
    @Override public AABB getRenderBoundingBox(PrismBlockEntity prism){
        var box=new AABB(prism.getBlockPos());for(var beam:prism.beams())box=box.minmax(new AABB(beam.from(),beam.to()).inflate(.1));return box;
    }
    @Override public int getViewDistance(){return 96;}
    @Override public void render(PrismBlockEntity prism,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(org.ae2ts.ae2ts.block.client.SpatialShaderCompat.shadowPass())return;
        var out=buffers.getBuffer(LensMaterial.BEAM);var origin=Vec3.atLowerCornerOf(prism.getBlockPos());
        for(var beam:prism.beams()){
            var a=beam.from().subtract(origin);var b=beam.to().subtract(origin);var axis=b.subtract(a).normalize();
            var u=axis.cross(new Vec3(0,1,0));if(u.lengthSqr()<.01)u=axis.cross(new Vec3(1,0,0));u=u.normalize();
            int rgb=PrismSpectrum.COLORS[beam.color()];
            for(var n:new Vec3[]{u,axis.cross(u).normalize()})for(int layer=0;layer<2;layer++){
                var offset=n.scale(layer==0?.045:.012);int alpha=(int)((layer==0?55:235)*(.35+.65*Math.min(1,beam.strength()/16.0)));
                for(var v:new Vec3[]{a.subtract(offset),b.subtract(offset),b.add(offset),a.add(offset)})
                    out.addVertex(pose.last(),(float)v.x,(float)v.y,(float)v.z).setColor(rgb>>16&255,rgb>>8&255,rgb&255,alpha);
            }
        }
    }
}

