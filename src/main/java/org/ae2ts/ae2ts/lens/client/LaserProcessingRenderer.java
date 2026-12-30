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
import org.ae2ts.ae2ts.block.LaserAssemblySequence;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class LaserProcessingRenderer implements BlockEntityRenderer<LaserReceiverEntity>{
 public LaserProcessingRenderer(BlockEntityRendererProvider.Context context){}
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(LensRegistration.LASER_ENTITY.get(),LaserProcessingRenderer::new);}
 @Override public AABB getRenderBoundingBox(LaserReceiverEntity b){return new AABB(b.getBlockPos()).inflate(1);}
 @Override public void render(LaserReceiverEntity b,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  if(b.getLevel()==null||b.processingDuration<=0||b.processingProgress<=0||b.getLevel().getGameTime()>b.processingUntil||org.ae2ts.ae2ts.block.client.SpatialShaderCompat.shadowPass())return;
  double time=b.getLevel().getGameTime()+partial;int rgb=PrismSpectrum.COLORS[Math.clamp(b.processingColor,0,4)];var out=buffers.getBuffer(LensMaterial.BEAM);
  var source=new Vec3(.5,.3,.5);var target=new Vec3(.5+Math.sin(time*.2)*.16,-.84,.5+Math.cos(time*.15)*.16);
  line(out,pose,source,target,rgb,.009);
  for(int i=0;i<32;i++){double a=time*.1+i*Math.PI/16,c=a+Math.PI/16;line(out,pose,new Vec3(.5+Math.cos(a)*.22,.28,.5+Math.sin(a)*.22),new Vec3(.5+Math.cos(c)*.22,.28,.5+Math.sin(c)*.22),rgb,.009);}
  int count=LaserAssemblySequence.STEPS.size();
  for(int i=0;i<=b.processingStep&&i<count;i++){double a=i*Math.PI*2/count;line(out,pose,new Vec3(.5+Math.cos(a)*.29,.3,.5+Math.sin(a)*.29),new Vec3(.5+Math.cos(a)*.34,.3,.5+Math.sin(a)*.34),rgb,.018);}
 }
 private static void line(VertexConsumer out,PoseStack pose,Vec3 a,Vec3 b,int rgb,double width){for(var n:new Vec3[]{new Vec3(width,0,0),new Vec3(0,0,width)})for(var v:new Vec3[]{a.subtract(n),b.subtract(n),b.add(n),a.add(n)})out.addVertex(pose.last(),(float)v.x,(float)v.y,(float)v.z).setColor(rgb>>16&255,rgb>>8&255,rgb&255,220);}
}
