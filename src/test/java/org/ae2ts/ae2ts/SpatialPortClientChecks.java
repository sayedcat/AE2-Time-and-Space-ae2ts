package org.ae2ts.ae2ts;
import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SpatialPortClientChecks {
 static boolean started,done,guard;static int stage;static long next,deadline;static CompletableFuture<Void> work;static final StringBuilder report=new StringBuilder();static final BlockPos P=new BlockPos(120,190,0);
 static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);report.append("PASS ").append(name).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> a){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->a.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
 static void capture(String n)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(n+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  if(done||guard||!Boolean.getBoolean("ae2ts.spatialPortChecks"))return;guard=true;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+2_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);var l=p.serverLevel();
    for(int x=(P.getX()+SpatialStructure.MIN_OFFSET)>>4;x<=(P.getX()+SpatialStructure.MAX_OFFSET)>>4;x++)for(int z=(P.getZ()+SpatialStructure.MIN_OFFSET)>>4;z<=(P.getZ()+SpatialStructure.MAX_OFFSET)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
    l.removeBlock(P,false);l.setBlock(P,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().defaultBlockState(),3);l.setBlock(P.east(),Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
    for(var c:SpatialStructure.cells().subList(0,3))l.setBlock(P.offset(c.offset()),c.block().defaultBlockState(),3);
    p.connection.teleport(120.5,189,-3,0,0);
    l.getBlockState(P).useWithoutItem(l,p,new net.minecraft.world.phys.BlockHitResult(P.getCenter(),Direction.NORTH,P,false));check(p.containerMenu instanceof SpatialPortMenu,"Actual right click opens spatial port");});stage=1;return;}
   if(stage==1&&mc.screen instanceof SpatialScreens.Port screen){check(screen.getMenu().stage()==0&&!screen.getMenu().online(),"Offline incomplete structure still shows menu");capture("spatial-port-shell-button");check(screen.mouseClicked(screen.getGuiLeft()+140,screen.getGuiTop()+11,0),"Actual top-right dismantle button receives click");screen.mouseReleased(screen.getGuiLeft()+140,screen.getGuiTop()+11,0);stage=2;next=System.nanoTime()+2_000_000_000L;return;}
   if(stage==2){server(p->{var l=p.serverLevel();check(l.getBlockEntity(P) instanceof AccessPortBlockEntity,"Central controller preserved");check(l.getBlockState(P.east()).is(Blocks.DIAMOND_BLOCK),"Central neighboring block preserved");check(SpatialStructure.cells().subList(0,3).stream().allMatch(c->l.isEmptyBlock(P.offset(c.offset()))),"Real GUI command removes shell blocks");});stage=3;return;}
   if(stage==3){check(mc.screen instanceof SpatialScreens.Port,"Menu stays available after shell removal");capture("spatial-port-shell-removed");done=true;finish();}
  }catch(Throwable t){t.printStackTrace();report.append("FAILED ").append(t);done=true;finish();}finally{guard=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("spatial-port-result.txt"),report.toString());Minecraft.getInstance().stop();}
}
