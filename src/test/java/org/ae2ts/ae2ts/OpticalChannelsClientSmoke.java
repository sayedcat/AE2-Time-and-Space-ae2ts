package org.ae2ts.ae2ts;

import Item.ModItem;
import java.nio.file.*;
import java.util.*;
import appeng.api.parts.*;
import appeng.api.networking.GridHelper;
import appeng.api.util.*;
import appeng.client.render.cablebus.*;
import appeng.parts.CableBusContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.fiber.client.OpticalFiberRenderState;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class OpticalChannelsClientSmoke {
 static boolean started,done;static int stage;static long next,deadline;static java.util.concurrent.CompletableFuture<Void> work;
 static final StringBuilder report=new StringBuilder();static List<ItemStack> stacks;
 static void check(boolean ok,String s){if(!ok)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 static CableBusRenderState sample(AECableType type,int channels,boolean straight,boolean optical){
  var s=optical?new OpticalFiberRenderState():new CableBusRenderState();s.setCableType(type);s.setCoreType(CableCoreType.fromCableType(type));
  var dirs=straight?List.of(Direction.NORTH,Direction.SOUTH):List.of(Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.UP);
  for(var d:dirs){s.getConnectionTypes().put(d,type);s.getChannelsOnSide().put(d,channels);s.getCableBusAdjacent().add(d);}return s;
 }
 static List<BakedQuad> quads(CableBusRenderState s){var mc=Minecraft.getInstance();var block=appeng.core.definitions.AEBlocks.CABLE_BUS.block().defaultBlockState();var model=mc.getBlockRenderer().getBlockModel(block);
  return model.getQuads(block,null,net.minecraft.util.RandomSource.create(1),ModelData.builder().with(CableBusRenderState.PROPERTY,s).build(),RenderType.cutout());
 }
 static void validate(){var mc=Minecraft.getInstance();stacks=List.of(ModItem.OPTICAL_FIBER.toStack(),ModItem.COVERED_OPTICAL_FIBER.toStack(),ModItem.SMART_OPTICAL_FIBER.toStack(),ModItem.DENSE_OPTICAL_FIBER.toStack(),ModItem.DENSE_COVERED_OPTICAL_FIBER.toStack());
  for(var stack:stacks){check(stack.getItem() instanceof IPartItem,"Existing id is placeable cable "+stack.getHoverName().getString());check(mc.getItemRenderer().getModel(stack,mc.level,mc.player,0)!=mc.getModelManager().getMissingModel(),"Existing item model retained");}
  for(var type:AECableType.VALIDCABLES)for(boolean straight:new boolean[]{false,true})for(int channel:new int[]{0,1,2,3,4,8,16,32}){
   var optical=quads(sample(type,channel,straight,true));check(!optical.isEmpty(),"Native connected optical geometry "+type+" / "+straight+" / "+channel);
   check(optical.stream().allMatch(q->q.getSprite().contents().name().toString().startsWith("ae2ts:part/optical_fiber/world/")),"All optical core and indicator sprites present");
   var nativeQuads=quads(sample(type,channel,straight,false));check(nativeQuads.stream().allMatch(q->q.getSprite().contents().name().getNamespace().equals("ae2")),"Native cable render cache stays separate");
   check(nativeQuads.size()==optical.size(),"Native topology and channel geometry preserved");
   boolean shading=true,vertices=true;
   for(int i=0;i<optical.size();i++){
    var a=optical.get(i);var b=nativeQuads.get(i);shading&=a.hasAmbientOcclusion()==b.hasAmbientOcclusion()&&a.isShade()==b.isShade();
    var av=a.getVertices();var bv=b.getVertices();int stride=av.length/4;
    for(int v=0;v<av.length;v++)if(v%stride!=4&&v%stride!=5)vertices&=av[v]==bv[v];
   }
   check(shading&&vertices,"Native shading, positions, colors and emissive light unchanged");
   try{
    var model=mc.getBlockRenderer().getBlockModel(appeng.core.definitions.AEBlocks.CABLE_BUS.block().defaultBlockState());
    var method=model.getClass().getMethod("getParticleTextures",CableBusRenderState.class);
    var particles=(List<?>)method.invoke(model,sample(type,channel,straight,true));
    check(!particles.isEmpty()&&particles.stream().allMatch(p->((net.minecraft.client.renderer.texture.TextureAtlasSprite)p).contents().name().getNamespace().equals("ae2ts")),"Optical breaking particles use yellow sprites");
   }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
  }
  for(int i=0;i<5;i++){
   var host=mc.level.getBlockEntity(new BlockPos(i*4,110,0));check(host instanceof appeng.blockentity.networking.CableBusBlockEntity,"Real placed cable host synchronized "+i);
   var rs=((appeng.blockentity.networking.CableBusBlockEntity)host).getCableBus().getRenderState();check(rs instanceof OpticalFiberRenderState,"Real cable render state uses optical cache identity "+i);
   check(quads(rs).stream().allMatch(q->q.getSprite().contents().name().getNamespace().equals("ae2ts")),"Real placed cable uses optical world textures "+i);
  }
 }
 static final class Gallery extends Screen {
  Gallery(){super(Component.literal("光导纤维"));}
  public void render(GuiGraphics g,int x,int y,float dt){g.fill(0,0,width,height,0xff202736);float scale=Math.min(width/760f,height/400f);g.pose().pushPose();g.pose().scale(scale,scale,1);
   g.drawString(font,"光导纤维 · AE2 线缆连接",24,18,0xffffe8a5);
   var types=List.of(AECableType.GLASS,AECableType.COVERED,AECableType.SMART,AECableType.DENSE_SMART,AECableType.DENSE_COVERED);
   for(int i=0;i<5;i++){
    int left=20+i*148;g.fill(left,52,left+138,365,0xff303a48);g.drawWordWrap(font,stacks.get(i).getHoverName(),left+8,62,122,0xfff5e1a5);g.drawString(font,i<3?"4 频道":"8 频道",left+8,88,0xffccd5df);
    for(int row=0;row<2;row++){
     var qs=quads(sample(types.get(i),row==0?0:(i==3?32:4),row==0,true));
     g.pose().pushPose();g.pose().translate(left+69,174+row*118,150);g.pose().scale(70,-70,70);g.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(22));g.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(145));g.pose().translate(-.5,-.5,-.5);
     var buffer=g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));
     for(var q:qs)buffer.putBulkData(g.pose().last(),q,1,1,1,1,15728880,OverlayTexture.NO_OVERLAY);g.flush();g.pose().popPose();
    }
   }g.drawString(font,"上：直线 / 下：多向连接与频道指示",24,382,0xffc5cfdf);g.flush();g.pose().popPose();
  }
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.opticalChannelsSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started&&System.nanoTime()>=deadline)throw new AssertionError("Client timed out stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null||System.nanoTime()<next)return;
   if(stage==0){work=java.util.concurrent.CompletableFuture.runAsync(()->{var level=mc.getSingleplayerServer().overworld();var items=List.of(ModItem.OPTICAL_FIBER.get(),ModItem.COVERED_OPTICAL_FIBER.get(),ModItem.SMART_OPTICAL_FIBER.get(),ModItem.DENSE_OPTICAL_FIBER.get(),ModItem.DENSE_COVERED_OPTICAL_FIBER.get());
     for(int i=0;i<5;i++){var p=new BlockPos(i*4,110,0);level.setChunkForced(p.getX()>>4,0,true);level.setBlock(p,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);PartHelper.setPart(level,p,null,null,(IPartItem<?>)items.get(i));}
     mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().teleportTo(level,8,112,5,180,20);
    },mc.getSingleplayerServer());stage=1;next=System.nanoTime()+3_000_000_000L;return;}
   if(work!=null&&!work.isDone())return;if(work!=null)work.join();
   if(stage==1){validate();mc.setScreen(new Gallery());stage=2;next=System.nanoTime()+1_000_000_000L;return;}
   if(stage==2){try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("optical-channels.png"));}work=mc.reloadResourcePacks();stage=3;return;}
   validate();report.append("PASS Resource reload preserves world models and native/optical separation\n");Files.writeString(Path.of("optical-channels-result.txt"),report.toString());done=true;mc.stop();
  }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("optical-channels-result.txt"),report+"FAILED stage="+stage+" "+t);done=true;mc.stop();}
 }
}
