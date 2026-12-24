package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.block.client.*;
import org.ae2ts.ae2ts.spatial.*;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialFoldClientChecks {
 static boolean started,done,guard;static int stage;static long next,deadline;static CompletableFuture<Void> work;
 static final BlockPos P=new BlockPos(500,150,0);static final StringBuilder report=new StringBuilder();
 static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
 static void capture(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||guard||!Boolean.getBoolean("ae2ts.spatialFoldChecks"))return;guard=true;var mc=Minecraft.getInstance();
  try{
   mc.options.pauseOnLostFocus=false;
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.renderDistance().set(12);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);p.setNoGravity(true);var l=p.serverLevel();
    for(int x=(P.getX()-47)>>4;x<=(P.getX()+47)>>4;x++)for(int z=(P.getZ()-34)>>4;z<=(P.getZ()+34)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
    l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);l.setBlock(P,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);
    for(var cell:SpatialStructure.constructionCells())l.setBlock(P.offset(cell.offset()),cell.block().defaultBlockState(),2);
    p.connection.teleport(575,184,-85,42,15);
   });stage=1;return;}
   if(stage==1){var port=(AccessPortBlockEntity)mc.level.getBlockEntity(P);check(port!=null&&port.spatialVisualFormed(),"Actual client receives formation/start state");
    check(SpatialStructure.cells().stream().noneMatch(c->SpatialMovingStructure.hides(P.offset(c.offset()),c.block().defaultBlockState())),"All real shell blocks remain visible");
    capture("fold-exterior");stage=2;next=System.nanoTime()+7_000_000_000L;return;}
   if(stage==2){capture("fold-exterior-later");server(p->p.connection.teleport(520,157,-23,42,12));stage=3;return;}
   if(stage==3){capture("fold-interior");server(p->{var cell=SpatialStructure.cells().getFirst();p.serverLevel().setBlock(P.offset(cell.offset()),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);});stage=4;return;}
   if(stage==4){var port=(AccessPortBlockEntity)mc.level.getBlockEntity(P);check(!port.spatialVisualFormed(),"Breaking outer shell synchronizes effect stop");capture("fold-stopped");report.append("PASS completed\n");done=true;finish();}
  }catch(Throwable error){error.printStackTrace();report.append("FAILED ").append(error);done=true;finish();}finally{guard=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("fold-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
