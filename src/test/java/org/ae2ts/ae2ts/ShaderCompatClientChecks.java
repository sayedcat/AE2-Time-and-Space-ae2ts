package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;

/** Isolated copy of the player's mining-dimension region, loaded as a test overworld. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class ShaderCompatClientChecks {
 private static final BlockPos O=new BlockPos(-184,254,820);
 private static boolean opened,done;private static int stage;private static long deadline,next;
 private static CompletableFuture<Void> work;
 private static final StringBuilder report=new StringBuilder();
 private static final boolean BASE=Boolean.getBoolean("ae2ts.shaderBaseline");
 private static final boolean VANILLA=Boolean.getBoolean("ae2ts.shaderVanilla");
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){
  var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();
  mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
 }
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of((BASE?"before-":"after-")+name+".png"));}}
 private static void shaders(String pack)throws Exception{
  var iris=Class.forName("net.irisshaders.iris.Iris");var config=iris.getMethod("getIrisConfig").invoke(null);
  config.getClass().getMethod("setShaderPackName",String.class).invoke(config,pack);
  config.getClass().getMethod("setShadersEnabled",boolean.class).invoke(config,true);
  config.getClass().getMethod("save").invoke(config);
  iris.getMethod("reload").invoke(null);
  check((boolean)iris.getMethod("isPackInUseQuick").invoke(null),"Shader pack active: "+pack);
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.shaderChecks"))return;var mc=Minecraft.getInstance();if(mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+360_000_000_000L;mc.createWorldOpenFlows().openWorld("ShaderCopy",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+6_000_000_000L;}
   if(System.nanoTime()<next)return;
   mc.setScreen(null);mc.options.hideGui=true;mc.options.fov().set(70);
   if(stage==0){server(p->{
    p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.setInvulnerable(true);
    p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();
    p.teleportTo(-163.7457,262.6132,864.2607);p.connection.teleport(-163.7457,262.6132,864.2607,156,-15);
    var l=p.serverLevel();l.setDayTime(6000);p.server.getWorldData().overworldData().setGameTime(100000);for(var c:RecursiveTimeEntropyBlueprint.cells())l.getChunkAt(O.offset(c.offset()));
    var port=(AccessPortBlockEntity)l.getBlockEntity(O);check(port!=null,"Original screenshot access port exists at -184,254,820");
    check(port.refreshCubeAnimation(),"Original player structure forms without reconstruction");
    var tag=port.saveWithoutMetadata(l.registryAccess());tag.putLong("CubeAnimationStart",l.getGameTime()-1600);port.loadWithComponents(tag,l.registryAccess());
    l.sendBlockUpdated(O,port.getBlockState(),port.getBlockState(),3);
   });stage=1;return;}
   var port=mc.level.getBlockEntity(O) instanceof AccessPortBlockEntity p?p:null;if(port==null)return;
   if(stage==1){check(port.cubeAnimationFormed(),"Original structure synchronizes to client");TimeArrayMovingRings.track(port,true);
    int count=0;for(var c:RecursiveTimeEntropyBlueprint.cells())if(TimeArrayMovingRings.ringY(c.offset().getY())){
     var pos=O.offset(c.offset());if(!TimeArrayMovingRings.hides(pos,mc.level.getBlockState(pos)))throw new AssertionError("Visible ring "+pos);count++;
    }check(count==2016,"2016 ring cells covered");capture("sodium-no-shaders");
    if(VANILLA){stage=4;next=System.nanoTime()+3_000_000_000L;return;}
    shaders("ComplementaryReimagined_r5.9.3.zip");stage=2;next=System.nanoTime()+10_000_000_000L;return;}
   if(stage==2){capture("complementary-reimagined");if(BASE){done=true;finish();return;}shaders("ComplementaryUnbound_r5.9.3.zip");stage=3;next=System.nanoTime()+8_000_000_000L;return;}
   if(stage==3){capture("complementary-unbound");shaders("BSL_v10.1.1.zip");stage=4;next=System.nanoTime()+8_000_000_000L;return;}
   if(stage==4){capture("bsl");server(p->{p.serverLevel().setBlock(TimeCoreAssembly.center(O).offset(3,3,3),Blocks.AIR.defaultBlockState(),3);((AccessPortBlockEntity)p.serverLevel().getBlockEntity(O)).refreshCubeAnimation();});stage=5;return;}
   if(stage==5){check(!port.cubeAnimationFormed(),"Damaged assembly stops animation");
    for(var c:RecursiveTimeEntropyBlueprint.cells())if(TimeArrayMovingRings.ringY(c.offset().getY())){
     var pos=O.offset(c.offset());if(TimeArrayMovingRings.hides(pos,mc.level.getBlockState(pos)))throw new AssertionError("Ring not restored "+pos);
    }check(true,"All 2016 static ring cells restore after damage");capture("damaged");server(p->{p.serverLevel().setBlock(TimeCoreAssembly.center(O).offset(3,3,3),FieldFoundationRegistration.FIELD_SHELL.get().defaultBlockState(),3);check(((AccessPortBlockEntity)p.serverLevel().getBlockEntity(O)).refreshCubeAnimation(),"Repair reforms original assembly");});stage=6;return;}
   if(stage==6){check(port.cubeAnimationFormed(),"Repair synchronizes under active shaders");capture("repaired");done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED ").append(e).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of((BASE?"before":"after")+"-results.txt"),report.toString());Minecraft.getInstance().stop();}
}

