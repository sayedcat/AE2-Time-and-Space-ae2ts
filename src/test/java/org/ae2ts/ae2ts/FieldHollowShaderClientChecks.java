package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.dimension.portal.*;

/** Real structures, shader switches and screenshots in a disposable world. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class FieldHollowShaderClientChecks {
 private static final BlockPos H=new BlockPos(0,180,0),P=new BlockPos(80,190,24);
 private static boolean opened,done;private static int stage;private static long deadline,next;
 private static CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 private static void camera(net.minecraft.server.level.ServerPlayer p,double x,double y,double z,BlockPos target){
  var d=net.minecraft.world.phys.Vec3.atCenterOf(target).subtract(x,y+1.62,z).normalize();
  p.connection.teleport(x,y,z,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));
 }
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static void shader(String name,boolean enabled)throws Exception{
  if(Boolean.getBoolean("ae2ts.noIris")){check(!net.neoforged.fml.ModList.get().isLoaded("iris"),"Actual client without Iris");return;}
  var iris=Class.forName("net.irisshaders.iris.Iris");var config=iris.getMethod("getIrisConfig").invoke(null);
  config.getClass().getMethod("setShaderPackName",String.class).invoke(config,name);
  config.getClass().getMethod("setShadersEnabled",boolean.class).invoke(config,enabled);
  config.getClass().getMethod("save").invoke(config);iris.getMethod("reload").invoke(null);
  check((boolean)iris.getMethod("isPackInUseQuick").invoke(null)==enabled,"Shader state "+enabled+": "+name);
 }
 private static HollowBlockEntity hollow(net.minecraft.world.level.Level l){return (HollowBlockEntity)l.getBlockEntity(H);}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.fieldHollowChecks"))return;var mc=Minecraft.getInstance();if(mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+360_000_000_000L;mc.options.renderDistance().set(10);mc.options.simulationDistance().set(8);mc.createWorldOpenFlows().openWorld("ShaderCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}
   if(System.nanoTime()<next)return;mc.setScreen(null);mc.options.hideGui=true;mc.options.fov().set(65);mc.getToasts().clear();
   if(stage==0){shader("ComplementaryUnbound_r5.9.3 + EuphoriaPatches_1.10.5",true);server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.setInvulnerable(true);p.getAbilities().flying=true;p.getAbilities().mayfly=true;p.onUpdateAbilities();l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
    for(int x=-3;x<=7;x++)for(int z=-2;z<=5;z++)l.getChunk(x,z);
    for(var c:HollowBlueprint.legacy().cells().subList(3198,4080))l.removeBlock(c.at(H,Direction.NORTH),false);
    for(var c:HollowBlueprint.legacy().cells())l.setBlock(c.at(H,Direction.NORTH),c.block().defaultBlockState(),2);
    hollow(l).invalidate();
    check(hollow(l)!=null&&hollow(l).formed(),"Real tier one dimension cube forms");
    for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)l.setBlock(P.offset(x,-4,z),Blocks.STONE.defaultBlockState(),2);
    for(var o:TimeCollapsePortalStructure.OFFSETS)l.setBlock(P.offset(o),TimeCollapsePortalStructure.expected(o),2);
    l.setBlock(P,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState(),3);
    camera(p,50,211,-30,H.offset(0,24,24));
   });stage=1;return;}
   if(stage==1){check(hollow(mc.level).visualFormed(),"Tier one visual synchronization");capture("tier-one-euphoria");
    server(p->{var l=p.serverLevel();for(var c:HollowBlueprint.legacy().cells().subList(3198,4080))l.setBlock(c.at(H,Direction.NORTH),c.block().defaultBlockState(),2);hollow(l).invalidate();check(hollow(l).formed(),"Real tier two with moving cage and rods forms");});stage=2;return;}
   if(stage==2){check(hollow(mc.level).visualFormed(),"Tier two visual synchronization");capture("tier-two-euphoria");server(p->camera(p,92,197,42,P));stage=3;return;}
   if(stage==3){var portal=(TimeCollapsePortalBlockEntity)mc.level.getBlockEntity(P);check(portal!=null&&portal.isFormed()&&Math.abs(portal.radius(0)-3.5)<.001,"Field forms from real 43-block consumption and syncs radius");capture("field-euphoria");
    shader("BSL_v10.1.1.zip",true);stage=4;next=System.nanoTime()+7_000_000_000L;return;}
   if(stage==4){capture("field-bsl");server(p->camera(p,50,211,-30,H.offset(0,24,24)));stage=5;return;}
   if(stage==5){capture("tier-two-bsl");shader("ComplementaryReimagined_r5.9.3.zip",true);stage=6;next=System.nanoTime()+7_000_000_000L;return;}
   if(stage==6){capture("tier-two-reimagined");server(p->camera(p,92,197,42,P));stage=7;return;}
   if(stage==7){capture("field-reimagined");shader("ComplementaryReimagined_r5.9.3.zip",false);stage=8;next=System.nanoTime()+5_000_000_000L;return;}
   if(stage==8){capture("field-no-shaders");server(p->camera(p,50,211,-30,H.offset(0,24,24)));stage=9;return;}
   if(stage==9){capture("tier-two-no-shaders");server(p->{var l=p.serverLevel();var c=HollowBlueprint.legacy().pieces().getFirst().getFirst();l.removeBlock(c.at(H,Direction.NORTH),false);hollow(l).invalidate();check(!hollow(l).formed(),"Damaging real animated ring stops dimension cube");});stage=10;return;}
   if(stage==10){check(!hollow(mc.level).visualFormed(),"Damage stops client animation");check(HollowBlueprint.legacy().pieces().getFirst().stream().allMatch(c->{var pos=c.at(H,Direction.NORTH);return !HollowRenderer.hides(pos,mc.level.getBlockState(pos));}),"Every static ring block restores");capture("tier-two-damaged");
    server(p->{var l=p.serverLevel();var c=HollowBlueprint.legacy().pieces().getFirst().getFirst();l.setBlock(c.at(H,Direction.NORTH),c.block().defaultBlockState(),3);hollow(l).invalidate();check(hollow(l).formed(),"Repair restores tier two");});stage=11;return;}
   if(stage==11){check(hollow(mc.level).visualFormed(),"Repair visual synchronization");capture("tier-two-repaired");done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED ").append(e).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("field-hollow-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
