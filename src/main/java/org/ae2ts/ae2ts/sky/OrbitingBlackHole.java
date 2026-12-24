package org.ae2ts.ae2ts.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class OrbitingBlackHole {
 public static Vec3 direction(double day){double a=day*Math.PI*2;return new Vec3(-Math.sin(a)/Math.sqrt(2),Math.sin(a)/Math.sqrt(2),-Math.cos(a));}
 @SubscribeEvent public static void render(RenderLevelStageEvent event){
  if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_SKY||!org.ae2ts.ae2ts.ClientConfig.TIME_BLACK_HOLE.get())return;
  var mc=Minecraft.getInstance();var level=mc.level;
  if(level==null||!level.dimension().equals(Level.OVERWORLD)||org.ae2ts.ae2ts.block.client.SpatialShaderCompat.shadowPass())return;
  var dir=direction((Math.floorMod(level.getDayTime(),24000L)+event.getPartialTick().getGameTimeDeltaPartialTick(false))/24000d);
  if(dir.y<-.19)return;
  float alpha=(float)Math.clamp((dir.y+.19)/.12,0,1)*(1-level.getRainLevel(0)*.7f);
  var centre=dir.scale(100);var right=dir.cross(new Vec3(0,1,0)).normalize();var up=right.cross(dir).normalize();
  RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableCull();RenderSystem.setShader(GameRenderer::getPositionColorShader);
  try{
   var b=Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_COLOR);// AFTER_SKY supplies no world pose stack. Its fallback stack is identity.
   // The event model-view matrix contains the camera rotation exactly once.
   var matrix=new org.joml.Matrix4f(event.getModelViewMatrix()).m30(0).m31(0).m32(0);
   for(int i=0;i<128;i++){double a=i*Math.PI/64,c=(i+1)*Math.PI/64;vertex(b,matrix,centre,alpha);vertex(b,matrix,centre.add(right.scale(Math.cos(a)*16)).add(up.scale(Math.sin(a)*16)),alpha);vertex(b,matrix,centre.add(right.scale(Math.cos(c)*16)).add(up.scale(Math.sin(c)*16)),alpha);}
   BufferUploader.drawWithShader(b.buildOrThrow());
  }finally{RenderSystem.enableCull();RenderSystem.depthMask(true);RenderSystem.enableDepthTest();RenderSystem.disableBlend();}
 }
 private static void vertex(BufferBuilder b,org.joml.Matrix4f m,Vec3 p,float alpha){b.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(5,6,12,(int)(alpha*255));}
 private OrbitingBlackHole(){}
}
