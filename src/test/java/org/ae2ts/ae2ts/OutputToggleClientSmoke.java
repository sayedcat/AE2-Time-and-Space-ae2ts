package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class OutputToggleClientSmoke {
 private static final BlockPos POS=new BlockPos(0,190,0);
 private static boolean started,done;private static int stage,variant,frames;private static long deadline;
 private static CompletableFuture<Void> work;
 private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
 private static void server(java.util.function.Consumer<ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 private static void setup(ServerPlayer p){
  p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(.5,191,3.5,180,10);
  var block=switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
  var l=p.serverLevel();l.setBlock(POS,Blocks.AIR.defaultBlockState(),3);l.setBlock(POS,block.defaultBlockState(),3);
  var host=(TimeTechInterfaceBlockEntity)l.getBlockEntity(POS);host.getConfig().setStack(0,new appeng.api.stacks.GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,400000));
  var links=host.vectorConnections();links.cycleMode(false);
  for(int i=0;i<2;i++){var target=POS.offset(4,0,i*2);l.setBlock(target,Blocks.FURNACE.defaultBlockState(),3);links.connect(links.reserve(Direction.EAST),target,Direction.UP);}
 }
 private static void click(TimeTechInterfaceScreen s,int x,int y){float scale=Math.min(1F,Math.min((s.width-8F)/358,(s.height-8F)/246));double px=(int)((s.width-358*scale)/2)+x*scale,py=(int)((s.height-246*scale)/2)+y*scale;check(!net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(s,px,py,0),"Recipe browser must leave panel clicks available");check(s.mouseClicked(px,py,0),"Actual panel click handled");s.mouseReleased(px,py,0);}
 private static com.google.gson.JsonObject row(TimeTechInterfaceMenu m){return com.google.gson.JsonParser.parseString(m.vectorPageData).getAsJsonArray().get(0).getAsJsonObject();}
 private static void shot(Minecraft mc,String name)throws Exception{try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of(name));}}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.outputToggleSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started)check(System.nanoTime()<deadline,"Client timeout at stage "+stage+" variant "+variant);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}if(++frames<20)return;
   if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;stage=1;server(OutputToggleClientSmoke::setup);return;}
   if(stage==1){stage=2;server(p->{var host=(TimeTechInterfaceBlockEntity)p.serverLevel().getBlockEntity(POS);host.openMenu(p,appeng.menu.locator.MenuLocators.forBlockEntity(host));});return;}
   if(!(mc.screen instanceof TimeTechInterfaceScreen s))return;var m=s.getMenu();int tier=variant==0?0:variant==1?2:3;
   if(stage==2){var button=s.children().stream().filter(TimeInterfaceToolbarButton.class::isInstance).map(TimeInterfaceToolbarButton.class::cast).filter(b->b.kind()==TimeInterfaceToolbarButton.Kind.VECTOR).findFirst().orElseThrow();s.mouseClicked(button.getX()+8,button.getY()+8,0);s.mouseReleased(button.getX()+8,button.getY()+8,0);stage++;frames=0;return;}
   if(!m.vectorViewOpen||com.google.gson.JsonParser.parseString(m.vectorPageData).getAsJsonArray().size()!=2)return;var r=row(m);
   if(stage==3){check(!r.get("outputEnabled").getAsBoolean(),"Default no acceleration");shot(mc,"output-toggle-off-"+variant+".png");click(s,104+tier*31,78);stage++;frames=0;return;}
   if(stage==4){if(!r.get("outputEnabled").getAsBoolean()||r.get("output").getAsInt()!=0)return;check(r.get("tier").getAsInt()==tier,"Actual multiplier enables time automatically");shot(mc,"output-toggle-time-"+variant+".png");click(s,130,65);stage++;frames=0;return;}
   if(stage==5){if(r.get("output").getAsInt()!=2)return;shot(mc,"output-toggle-both-"+variant+".png");click(s,104+tier*31,78);stage++;frames=0;return;}
   if(stage==6){if(r.get("output").getAsInt()!=1)return;shot(mc,"output-toggle-items-"+variant+".png");s.resize(mc,320,230);click(s,104+tier*31,78);stage++;frames=0;return;}
   if(stage==7){if(r.get("output").getAsInt()!=2)return;click(s,104+tier*31,78);stage++;frames=0;return;}
   if(stage==8){if(r.get("output").getAsInt()!=1)return;check(com.google.gson.JsonParser.parseString(m.vectorPageData).getAsJsonArray().get(1).getAsJsonObject().get("outputEnabled").getAsBoolean()==false,"Other target unaffected");s.resize(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());stage++;server(p->p.closeContainer());return;}
   if(stage==9)return;
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("output-toggle-result.txt"),"FAILED stage="+stage+" variant="+variant+" "+e);done=true;mc.stop();}
  finally{if(stage==9&&work==null&&!done){variant++;stage=0;frames=0;if(variant==3){Files.writeString(Path.of("output-toggle-result.txt"),"PASSED: Three interface tiers, actual multiplier click automatically enables time; same click disables; item switch independent; other target unchanged; normal and scaled hit testing; screenshots.");done=true;mc.stop();}}}
 }
}
