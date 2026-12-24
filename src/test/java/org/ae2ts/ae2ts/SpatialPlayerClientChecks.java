package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpatialPlayerClientChecks {
 private static final BlockPos O=new BlockPos(54,-9,-29);
 private static boolean opened,done;private static int stage;private static long next,deadline;private static CompletableFuture<Void> work;
 private static final StringBuilder report=new StringBuilder();
 private static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.spatialPlayerChecks"))return;var mc=Minecraft.getInstance();if(mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;mc.options.renderDistance().set(10);mc.options.simulationDistance().set(10);mc.createWorldOpenFlows().openWorld("SpatialPlayerCopy",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.player==null||mc.level==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}
   if(System.nanoTime()<next)return;mc.setScreen(null);
   if(stage==0){server(p->{
    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.setInvulnerable(true);p.connection.teleport(47.4,-2,-27.9,-100,15);
    var l=p.serverLevel();var port=(AccessPortBlockEntity)l.getBlockEntity(O);var e=port.spatial();
    report.append("INITIAL loaded=").append(SpatialStructure.loaded(l,O)).append(" shell=").append(e.shell()).append(" formed=").append(e.formed()).append(" online=").append(e.online()).append(" nodeReady=").append(port.mainNode().isReady()).append(" capacity=").append(e.capacity()).append('\n');
    report.append("INSPECT ").append(SpatialStructure.inspect(l,O)).append('\n');
    report.append("SHELL ").append(SpatialStructure.shell(l,O)).append('\n');
    for(int x=(O.getX()-50)>>4;x<=(O.getX()+49)>>4;x++)for(int z=(O.getZ()-50)>>4;z<=(O.getZ()+49)>>4;z++)if(!l.hasChunk(x,z))report.append("MISSING_CHUNK ").append(x).append(',').append(z).append('\n');
   });stage=1;return;}
   if(stage==1){capture("spatial-initial");var port=(AccessPortBlockEntity)mc.level.getBlockEntity(O);report.append("CLIENT formed=").append(port.spatialVisualFormed()).append(" start=").append(port.spatialVisualStart()).append('\n');
    server(p->{var portS=(AccessPortBlockEntity)p.serverLevel().getBlockEntity(O);report.append("LATER formed=").append(portS.spatial().formed()).append(" shell=").append(portS.spatial().shell()).append(" capacity=").append(portS.spatial().capacity()).append(" ready=").append(portS.mainNode().isReady()).append('\n');
     portS.spatial().refresh();report.append("REFRESH formed=").append(portS.spatial().formed()).append('\n');
    });stage=2;return;}
   if(stage==2){capture("spatial-later");done=true;finish();}
  }catch(Throwable e){report.append("FAILED ").append(e);e.printStackTrace();done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("spatial-player-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
