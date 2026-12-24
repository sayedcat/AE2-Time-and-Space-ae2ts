package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import mezz.jei.api.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;
import org.ae2ts.ae2ts.integration.jei.*;
import org.ae2ts.ae2ts.spatial.*;
@JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialSizeClientChecks implements IModPlugin {
 static IJeiRuntime runtime;static boolean started,done,guard;static int stage;static long next,deadline;static CompletableFuture<Void> work;
 static final StringBuilder report=new StringBuilder();static final BlockPos P=new BlockPos(120,190,0);static Probe probe;
 @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:spatial_size60_checks");}
 @Override public void onRuntimeAvailable(IJeiRuntime r){runtime=r;}
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);report.append("PASS ").append(name).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> a){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->a.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
 static void capture(String n)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(n+".png"));}}
 static void waitSeconds(int n){next=System.nanoTime()+n*1_000_000_000L;}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||guard||!Boolean.getBoolean("ae2ts.spatialSizeChecks"))return;guard=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.renderDistance().set(10);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null||runtime==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;waitSeconds(4);}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);var l=p.serverLevel();
    for(int x=(P.getX()-30)>>4;x<=(P.getX()+29)>>4;x++)for(int z=(P.getZ()-30)>>4;z<=(P.getZ()+29)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
    l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);l.removeBlock(P,false);l.setBlock(P,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
    var port=(AccessPortBlockEntity)l.getBlockEntity(P);p.setPos(P.getCenter());
    check(SpatialScheduler.build(p,port),"Actual scheduler builds 3792-cell shell");
    for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)for(int z=-1;z<=1;z++)if(x!=0||y!=0||z!=0){
     int n=Math.abs(x)+Math.abs(y)+Math.abs(z);l.setBlock(P.offset(x,y,z),(n==1?ProgressiveSpatialCoreRegistration.BLOCK.get():n==3?AeUnitRegistration.ZHONGTIAN_ASSEMBLY.block().get():AeUnitRegistration.SPACETIME_PATTERN.block().get()).defaultBlockState(),3);
    }
    p.connection.teleport(120.5,205,-108,0,8);
   });stage=1;return;}
   if(stage==1){var port=(AccessPortBlockEntity)mc.level.getBlockEntity(P);check(port!=null&&port.spatialVisualFormed(),"60 cube visual formation synchronizes to real client");
    check(SpatialStructure.cells().size()==3792&&SpatialStructure.referenceGroundHeight()==30,"Client blueprint count and ground reference agree");
    var f=SpatialStructureRenderer.class.getDeclaredField("MESHES");f.setAccessible(true);if(((List<?>)f.get(null)).size()!=18){waitSeconds(3);return;}
    check(SpatialStructure.cells().stream().allMatch(c->SpatialMovingStructure.hides(P.offset(c.offset()),c.block().defaultBlockState())),"All 3792 static cells hidden after 18 GPU meshes load");
    var shaderMethod=SpatialStructureMaterial.class.getDeclaredMethod("effectsShader");shaderMethod.setAccessible(true);var material=(net.minecraft.client.renderer.ShaderInstance)shaderMethod.invoke(null);check(material!=null&&material.getUniform("StructureScale")!=null,"Real GPU shader compiles with structure-scale uniform");
    capture("spatial-size60-motion");stage=2;waitSeconds(6);return;}
   if(stage==2){capture("spatial-size60-motion-later");var category=runtime.getRecipeManager().getRecipeCategory(SpatialEntropyJeiPlugin.TYPE);check(category!=null,"Real JEI spatial category registered");
    var recipes=runtime.getRecipeManager().createRecipeLookup(SpatialEntropyJeiPlugin.TYPE).get().toList();check(recipes.size()==1,"JEI exposes one shared structure recipe");runtime.getRecipesGui().showRecipes(category,recipes,List.of());stage=3;waitSeconds(3);return;}
   if(stage==3){capture("spatial-size60-jei-real");probe=new Probe();mc.setScreen(probe);stage=4;waitSeconds(2);return;}
   if(stage==4){capture("spatial-size60-jei-materials");for(int i=0;i<65;i++)probe.widget.mouseClicked(155,215,0);check(probe.layer()==-30,"JEI lower layer clamps to -30");stage=5;waitSeconds(2);return;}
   if(stage==5){capture("spatial-size60-jei-lower-layer");for(int i=0;i<65;i++)probe.widget.mouseClicked(220,215,0);check(probe.layer()==29,"JEI upper layer clamps to 29");stage=6;waitSeconds(2);return;}
   if(stage==6){capture("spatial-size60-jei-upper-layer");probe.widget.mouseClicked(280,215,0);stage=7;waitSeconds(2);return;}
   if(stage==7){capture("spatial-size60-jei-rules");check(Component.translatable("jei.ae2ts.spatial.rule_fill").getString().contains("3792"),"JEI rules use current shell count");mc.setScreen(null);server(p->{var l=p.serverLevel();var c=SpatialStructure.cells().getFirst();l.setBlock(P.offset(c.offset()),Blocks.AIR.defaultBlockState(),3);});stage=8;return;}
   if(stage==8){var port=(AccessPortBlockEntity)mc.level.getBlockEntity(P);check(!port.spatialVisualFormed(),"Breaking new shell stops actual animation");check(SpatialStructure.cells().stream().noneMatch(c->SpatialMovingStructure.hides(P.offset(c.offset()),c.block().defaultBlockState())),"Broken structure restores static cell rendering");capture("spatial-size60-broken");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED ").append(t);done=true;finish();}finally{guard=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("spatial-size60-result.txt"),report.toString());Minecraft.getInstance().stop();}
 static final class Probe extends Screen{
  final SpatialEntropyWidget widget=new SpatialEntropyWidget();Probe(){super(Component.literal("Spatial JEI verification"));}
  int layer()throws Exception{var f=SpatialEntropyWidget.class.getDeclaredField("layer");f.setAccessible(true);return f.getInt(widget);}
  @Override public boolean isPauseScreen(){return false;}
  @Override public void render(GuiGraphics g,int x,int y,float d){g.fill(0,0,width,height,0xff20252e);g.pose().pushPose();g.pose().translate((width-360)/2,(height-238)/2,0);widget.drawWidget(g,-1,-1);g.pose().popPose();g.flush();}
 }
}
