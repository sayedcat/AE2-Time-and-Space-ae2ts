package org.ae2ts.ae2ts.lithography;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.core.*;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.joml.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class LithographyWaferRenderer implements BlockEntityRenderer<LithographyInputEntity>{
 private LithographyStructure.Formed formed;private long checked=Long.MIN_VALUE;
 public LithographyWaferRenderer(BlockEntityRendererProvider.Context context){}
 @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(LithographyRegistration.ENTITY.get(),LithographyWaferRenderer::new);}
 @Override public AABB getRenderBoundingBox(LithographyInputEntity be){return new AABB(be.getBlockPos()).inflate(6);}
 @Override public void render(LithographyInputEntity be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay){
  var level=be.getLevel();if(level==null)return;var item=be.displayed();if(item.isEmpty())return;
  // Renderer instances are shared: key the cached structure by its input, too.
  if(formed==null||!formed.input().equals(be.getBlockPos())||level.getGameTime()-checked>=5){formed=LithographyStructure.find(level,be.getBlockPos());checked=level.getGameTime();}
  if(formed==null)return;
  var f=formed.facing();var origin=formed.origin().subtract(be.getBlockPos());
  var x=SchedulerCatalog.orient(new BlockPos(1,0,0),f);var y=SchedulerCatalog.orient(new BlockPos(0,1,0),f);var z=SchedulerCatalog.orient(new BlockPos(0,0,1),f);
  var matrix=new Matrix3f().setColumn(0,new Vector3f(x.getX(),x.getY(),x.getZ())).setColumn(1,new Vector3f(y.getX(),y.getY(),y.getZ())).setColumn(2,new Vector3f(z.getX(),z.getY(),z.getZ()));
  poses.pushPose();poses.translate(origin.getX(),origin.getY(),origin.getZ());poses.mulPose(new Quaternionf().setFromNormalized(matrix));
  poses.translate(2.5,1.025,1.5);poses.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));poses.scale(.82f,.82f,.82f);
  var motion=be.motion(partial);
  poses.pushPose();
  if(motion!=null)poses.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(motion.angle()));
  Minecraft.getInstance().getItemRenderer().renderStatic(item,ItemDisplayContext.FIXED,light,overlay,poses,buffers,level,0);
  poses.popPose();
  if(motion!=null&&be.running()){
   var out=buffers.getBuffer(RenderType.debugQuads());
   var transform=poses.last().pose();
   float scan=(motion.row()-7.5f)/16f;
   stripe(out,transform,-.48f,.48f,scan,.008f,-.06f,0xbaffc855);
   if(motion.beam()>0){
    float head=(be.column()+1-motion.beam())/16f-.5f;
    stripe(out,transform,head-.021f,head+.021f,scan,.022f,-.067f,0xfffff1b2);
   }
  }
  poses.popPose();
 }
 private static void stripe(com.mojang.blaze3d.vertex.VertexConsumer out,Matrix4f pose,float left,float right,
                            float y,float half,float z,int color){
  out.addVertex(pose,left,y-half,z).setColor(color);
  out.addVertex(pose,left,y+half,z).setColor(color);
  out.addVertex(pose,right,y+half,z).setColor(color);
  out.addVertex(pose,right,y-half,z).setColor(color);
 }
}
