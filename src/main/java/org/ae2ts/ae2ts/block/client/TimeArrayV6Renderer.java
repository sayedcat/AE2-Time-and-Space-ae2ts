package org.ae2ts.ae2ts.block.client;
import java.util.*;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.*;
public final class TimeArrayV6Renderer {
 private record Face(BlockPos pos,BakedQuad quad){}
 private static final Map<BlockPos,Integer> GROUPS=new HashMap<>();
 private static final List<RecursiveTimeEntropyBlueprint.Cell> CELLS=new ArrayList<>();
 private static final List<List<Face>> FACES=List.of(new ArrayList<>(),new ArrayList<>(),new ArrayList<>());
 private static Object models;
 private static final WeakHashMap<AccessPortBlockEntity,TimeArrayVisualClock> CLOCKS=new WeakHashMap<>();
 public static List<RecursiveTimeEntropyBlueprint.Cell> handCells(){
  if(CELLS.isEmpty())try(var in=TimeArrayV6Renderer.class.getResourceAsStream("/ae2ts/blueprints/time_array_hands.json")){
   for(var row:JsonParser.parseReader(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonArray()){var a=row.getAsJsonArray();GROUPS.put(new BlockPos(a.get(0).getAsInt(),a.get(1).getAsInt(),a.get(2).getAsInt()),a.get(3).getAsInt());}
   for(var c:RecursiveTimeEntropyBlueprint.cells())if(GROUPS.containsKey(c.offset()))CELLS.add(c);
  }catch(Exception e){throw new IllegalStateException(e);}return CELLS;
 }
 private static void prepare(){
  handCells();var mc=Minecraft.getInstance();var token=mc.getBlockRenderer().getBlockModel(CELLS.getFirst().block().defaultBlockState());if(token==models)return;models=token;FACES.forEach(List::clear);
  for(int g=0;g<3;g++){var states=new HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();for(var c:CELLS)if(GROUPS.get(c.offset())==g)states.put(c.offset(),c.block().defaultBlockState());
   BlockGetter view=new BlockGetter(){public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return states.getOrDefault(p,Blocks.AIR.defaultBlockState());}public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}public int getMinBuildHeight(){return -16;}public int getHeight(){return 32;}};
   for(var e:states.entrySet()){var model=mc.getBlockRenderer().getBlockModel(e.getValue());var data=model instanceof ConstraintCubeClient.ConnectedModel c?c.connections(view,e.getKey(),e.getValue(),ModelData.EMPTY):ModelData.EMPTY;
    for(var d:Direction.values())if(!states.containsKey(e.getKey().relative(d)))for(var q:model.getQuads(e.getValue(),d,net.minecraft.util.RandomSource.create(42),data,RenderType.solid()))FACES.get(g).add(new Face(e.getKey(),q));
   }
  }
 }
 public static void render(AccessPortBlockEntity port,float partial,PoseStack pose,MultiBufferSource buffers){
  if(!TimeCubeAnimationRenderer.visible(port)){TimeArrayMovingRings.track(port,false);return;}prepare();TimeArrayMovingRings.track(port,true);
  double server=Math.max(0,(port.getLevel().getGameTime()-port.cubeAnimationStartTick()+partial)/20d),t=CLOCKS.computeIfAbsent(port,p->new TimeArrayVisualClock()).sample(port.cubeAnimationStartTick(),server,System.nanoTime(),Minecraft.getInstance().isPaused());
  pose.pushPose();pose.translate(.5,.5,.5);var front=port.getBlockState().getValue(AccessPortBlock.FACING);
  var ex=RecursiveTimeEntropyBlueprint.orient(new BlockPos(1,0,0),front);var ey=RecursiveTimeEntropyBlueprint.orient(new BlockPos(0,1,0),front);var ez=RecursiveTimeEntropyBlueprint.orient(new BlockPos(0,0,1),front);
  var orientation=new org.joml.Matrix4f().m00(ex.getX()).m01(ex.getY()).m02(ex.getZ()).m10(ey.getX()).m11(ey.getY()).m12(ey.getZ()).m20(ez.getX()).m21(ez.getY()).m22(ez.getZ());
  pose.last().pose().mul(orientation);pose.last().normal().mul(new org.joml.Matrix3f(orientation));
  double[] periods={120,40,12};var type=RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
  for(int g=0;g<3;g++){pose.pushPose();pose.mulPose(Axis.YP.rotation((float)(-t*Math.PI*2/periods[g])));var v=buffers.getBuffer(type);for(var f:FACES.get(g)){pose.pushPose();pose.translate(f.pos.getX()-.5,f.pos.getY()-.5,f.pos.getZ()-.5);v.putBulkData(pose.last(),f.quad,1,1,1,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);pose.popPose();}pose.popPose();}
  var v=buffers.getBuffer(RenderType.lines());
  for(int ring=0;ring<2;ring++){double r=(220+ring*75)/5.9,phase=t*(ring==0?.07:-.09);for(int j=0;j<8;j++){double a=phase+j*Math.PI/4,b=phase+(j+3)*Math.PI/4;line(v,pose,r*Math.cos(a),.7,r*Math.sin(a),r*Math.cos(b),.7,r*Math.sin(b),ring==0?180:125,ring==0?145:215,255,97);}}
  for(int j=0;j<12;j++){double a=t*.13+j*Math.PI/6;arc(v,pose,318/5.9,a,a+.34,128);}
  arc(v,pose,(15+(t*.1%1)*350)/5.9,0,Math.PI*2,(int)((1-t*.1%1)*64));
  double pulse=.5+.5*Math.sin(t*Math.PI/2),r=(7+pulse*3)/5.9;int alpha=(int)((.15+.45*pulse)*255);
  line(v,pose,-r,1,-r,r,1,-r,125,215,255,alpha);line(v,pose,r,1,-r,r,1,r,125,215,255,alpha);line(v,pose,r,1,r,-r,1,r,125,215,255,alpha);line(v,pose,-r,1,r,-r,1,-r,125,215,255,alpha);
  pose.popPose();
 }
 private static void arc(VertexConsumer v,PoseStack p,double r,double a,double b,int alpha){int n=Math.max(2,(int)((b-a)*32));for(int i=0;i<n;i++){double x=a+(b-a)*i/n,y=a+(b-a)*(i+1)/n;line(v,p,r*Math.cos(x),1,r*Math.sin(x),r*Math.cos(y),1,r*Math.sin(y),150,205,255,alpha);}}
 private static void line(VertexConsumer v,PoseStack p,double x,double y,double z,double a,double b,double c,int r,int g,int blue,int alpha){var n=new org.joml.Vector3f((float)(a-x),(float)(b-y),(float)(c-z)).normalize();v.addVertex(p.last().pose(),(float)x,(float)y,(float)z).setColor(r,g,blue,alpha).setNormal(p.last(),n.x,n.y,n.z);v.addVertex(p.last().pose(),(float)a,(float)b,(float)c).setColor(r,g,blue,alpha).setNormal(p.last(),n.x,n.y,n.z);}
}
