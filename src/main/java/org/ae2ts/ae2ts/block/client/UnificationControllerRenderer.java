package org.ae2ts.ae2ts.block.client;
import java.util.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.*;
@net.neoforged.fml.common.EventBusSubscriber(modid="ae2ts",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class UnificationControllerRenderer implements BlockEntityRenderer<UnificationControllerEntity> {
 private record Face(BlockPos p,BakedQuad quad){}
 private static final List<List<Face>> GROUPS=new ArrayList<>();private static final List<Face> CLOSED=new ArrayList<>();private static Object token;
 public UnificationControllerRenderer(BlockEntityRendererProvider.Context context){}
 @net.neoforged.bus.api.SubscribeEvent public static void register(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(UnificationSquareControllerRegistration.ENTITY.get(),UnificationControllerRenderer::new);}
 private static void prepare(){
  var mc=Minecraft.getInstance();var next=mc.getBlockRenderer().getBlockModel(UnificationSquareControllerRegistration.BLOCK.get().defaultBlockState());if(next==token)return;token=next;GROUPS.clear();CLOSED.clear();for(int i=0;i<27;i++)GROUPS.add(new ArrayList<>());
  var cells=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();for(var c:UnificationStructure.cells())if(c.core())cells.put(c.pos(),c.block().defaultBlockState());
  var shell=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();cells.forEach((p,state)->{if(surface(p)||group(p)==13)shell.put(p,state);});
  final int[] visibleGroup={-1};BlockGetter view=new BlockGetter(){public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return visibleGroup[0]<0?cells.getOrDefault(p,Blocks.AIR.defaultBlockState()):group(p)==visibleGroup[0]?shell.getOrDefault(p,Blocks.AIR.defaultBlockState()):Blocks.AIR.defaultBlockState();}public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}public int getMinBuildHeight(){return -16;}public int getHeight(){return 32;}};
  for(var e:cells.entrySet()){var p=e.getKey();int group=group(p);visibleGroup[0]=group;var model=mc.getBlockRenderer().getBlockModel(e.getValue());var data=model instanceof ConstraintCubeClient.ConnectedModel c?c.connections(view,p,e.getValue(),ModelData.EMPTY):ModelData.EMPTY;
   if(shell.containsKey(p))for(var d:Direction.values()){var n=p.relative(d);if(shell.containsKey(n)&&group(n)==group)continue;for(var q:model.getQuads(e.getValue(),d,net.minecraft.util.RandomSource.create(42),data,RenderType.solid()))GROUPS.get(group).add(new Face(p,q));}
   visibleGroup[0]=-1;var closedData=model instanceof ConstraintCubeClient.ConnectedModel connected?connected.connections(view,p,e.getValue(),ModelData.EMPTY):ModelData.EMPTY;for(var d:Direction.values())if(!cells.containsKey(p.relative(d)))for(var q:model.getQuads(e.getValue(),d,net.minecraft.util.RandomSource.create(42),closedData,RenderType.solid()))CLOSED.add(new Face(p,q));
  }
 }
 // Match the saved V3 preview: surface face patches, edge strips and corner pieces.
 private static boolean surface(BlockPos p){return Math.max(Math.abs(p.getX()),Math.max(Math.abs(p.getY()),Math.abs(p.getZ())))==8;}
 private static int group(BlockPos p){
  if(Math.abs(p.getX())<=1&&Math.abs(p.getY())<=1&&Math.abs(p.getZ())<=1)return 13;
  return Integer.signum(p.getX())+1+(Integer.signum(p.getY())+1)*3+(Integer.signum(p.getZ())+1)*9;
 }
 @Override public void render(UnificationControllerEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  if(!be.formed())return;prepare();double t=(be.getLevel().getGameTime()+partial)/20d,elapsed=t%34;
  double mapped=elapsed<3?elapsed:elapsed<12?3+(elapsed-3)*4/9:elapsed<22?7+elapsed-12:elapsed<31?17+(elapsed-22)*4/9:21+elapsed-31;
  double phase=mapped/24,spread=phase<.125?0:phase<.292?smooth((phase-.125)/.167)*5.8:phase<.708?5.8:phase<.875?(1-smooth((phase-.708)/.167))*5.8:0;
  double unfold=smooth(spread/5.8);pose.pushPose();pose.translate(.5,20.5+Math.sin(t*.8)*.35,.5);pose.mulPose(Axis.YP.rotation((float)(t*.095)));
  var tilt=new org.joml.Matrix3f().set(.7071068f,.5773503f,.4082483f,-.7071068f,.5773503f,.4082483f,0,.5773503f,-.8164966f);pose.mulPose(new org.joml.Quaternionf().setFromNormalized(tilt));
  var type=RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);var v=buffers.getBuffer(type);
  if(unfold<.00001){for(var f:CLOSED){pose.pushPose();pose.translate(f.p.getX()-.5,f.p.getY()-.5,f.p.getZ()-.5);v.putBulkData(pose.last(),f.quad,1,1,1,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);pose.popPose();}}
  else for(int i=0;i<27;i++){
   pose.pushPose();
   if(i!=13){
    int sx=i%3-1,sy=i/3%3-1,sz=i/9-1;
    pose.translate(sx*spread,sy*spread,sz*spread);
    pose.mulPose(Axis.YP.rotation((float)(spread*.07*sy)));
   }
   for(var f:GROUPS.get(i)){pose.pushPose();pose.translate(f.p.getX()-.5,f.p.getY()-.5,f.p.getZ()-.5);v.putBulkData(pose.last(),f.quad,1,1,1,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);pose.popPose();}
   pose.popPose();
  }  var lines=buffers.getBuffer(RenderType.lines());for(int ring=0;ring<2;ring++){pose.pushPose();pose.mulPose(Axis.ZP.rotation(ring==0?.4f:-.55f));double r=14+ring*3+spread*.4;for(int j=0;j<128;j++){double a=t*(ring==0?.12:-.1)+j*Math.PI/64,b=a+Math.PI/64;line(lines,pose,r*Math.cos(a),0,r*Math.sin(a),r*Math.cos(b),0,r*Math.sin(b),100);}pose.popPose();}
  double wave=t%16/2.56;if(wave<1){double r=3+wave*28;for(int j=0;j<96;j++){double a=j*Math.PI/48,b=a+Math.PI/48;line(lines,pose,r*Math.cos(a),-9,r*Math.sin(a),r*Math.cos(b),-9,r*Math.sin(b),(int)((1-wave)*150));}}
  for(int j=0;j<28;j++){double a=j*2.39996+t*.16,r=10+j%7+spread*.5,x=Math.cos(a)*r,y=Math.sin(a)*r*.7,z=Math.sin(a*.7)*r;line(lines,pose,x-.08,y,z,x+.08,y,z,160);}
  double r=.8+Math.sin(t*2.5)*.15;for(int j=0;j<3;j++){pose.pushPose();pose.mulPose(Axis.XP.rotation((float)(t*.4+j)));for(int k=0;k<32;k++){double a=k*Math.PI/16,b=a+Math.PI/16;line(lines,pose,r*Math.cos(a),0,r*Math.sin(a),r*Math.cos(b),0,r*Math.sin(b),210);}pose.popPose();}pose.popPose();
 }
 private static double smooth(double x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
 private static void line(VertexConsumer v,PoseStack p,double x,double y,double z,double a,double b,double c,int alpha){var n=new org.joml.Vector3f((float)(a-x),(float)(b-y),(float)(c-z)).normalize();v.addVertex(p.last().pose(),(float)x,(float)y,(float)z).setColor(155,205,240,alpha).setNormal(p.last(),n.x,n.y,n.z);v.addVertex(p.last().pose(),(float)a,(float)b,(float)c).setColor(155,205,240,alpha).setNormal(p.last(),n.x,n.y,n.z);}
 @Override public boolean shouldRenderOffScreen(UnificationControllerEntity be){return true;}
 @Override public int getViewDistance(){return 256;}
}
