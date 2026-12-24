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
public final class ParityHelixClientChecks {
 static boolean started,done,guard;static int stage;static long next,deadline;static CompletableFuture<Void> work;
 static final BlockPos P=new BlockPos(500,150,0);static final StringBuilder report=new StringBuilder();
 static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=CompletableFuture.runAsync(()->action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id)),mc.getSingleplayerServer());}
 static void capture(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||guard||!Boolean.getBoolean("ae2ts.parityHelixChecks"))return;guard=true;var mc=Minecraft.getInstance();
  try{
   mc.options.pauseOnLostFocus=false;
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+300_000_000_000L;mc.options.renderDistance().set(12);mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;next=System.nanoTime()+5_000_000_000L;}if(System.nanoTime()<next)return;
   if(stage==0){mc.setScreen(null);server(p->{p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);var l=p.serverLevel();for(var cell:org.ae2ts.ae2ts.parity.ParityHelixStructure.cells())l.setBlock(P.offset(cell.offset()),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),2);
    for(int x=(P.getX()-70)>>4;x<=(P.getX()+70)>>4;x++)for(int z=(P.getZ()-70)>>4;z<=(P.getZ()+70)>>4;z++){l.setChunkForced(x,z,true);l.getChunk(x,z);}
    l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);l.setBlock(P,ParityLeftHelixHubRegistration.BLOCK.get().defaultBlockState(),3);p.setPos(P.getCenter());
    check(org.ae2ts.ae2ts.parity.ParityHelixScheduler.build(p,P),"Actual creative scheduler builds all eight arms");
    check(org.ae2ts.ae2ts.parity.ParityHelixStructure.inspect(l,P).formed(),"Actual game galaxy forms");
    p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);p.connection.teleport(610,206,-125,42,19);
   });stage=1;return;}
   if(stage==1){check(mc.level.getBlockState(P).is(ParityLeftHelixHubRegistration.BLOCK.get()),"Single parity controller synchronized to client");capture("parity-helix-world");
    mc.setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.literal("Parity Helix")){
     final org.ae2ts.ae2ts.integration.jei.ParityHelixWidget widget=new org.ae2ts.ae2ts.integration.jei.ParityHelixWidget();
     public boolean isPauseScreen(){return false;}
     public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float d){g.fill(0,0,width,height,0xff20252e);g.pose().pushPose();g.pose().translate((width-360)/2,(height-238)/2,0);widget.drawWidget(g,-1,-1);g.pose().popPose();g.flush();}
    });stage=2;next=System.nanoTime()+4_000_000_000L;return;}
   if(stage==2){capture("parity-helix-blueprint");check(net.minecraft.network.chat.Component.translatable("block.ae2ts.parity_left_helix_hub").getString().contains("Controller"),"Controller name is updated");report.append("PASS completed\n");done=true;finish();}
  }catch(Throwable error){error.printStackTrace();report.append("FAILED ").append(error);done=true;finish();}finally{guard=false;}
 }
 static void finish()throws Exception{Files.writeString(Path.of("parity-helix-result.txt"),report.toString());Minecraft.getInstance().stop();}
}

