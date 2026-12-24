package org.ae2ts.ae2ts;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;
import java.nio.file.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class VectorRemovalClientChecks {
 private static boolean done,opened;private static int stage,frames;private static long changed,deadline;
 private static final BlockPos ORIGIN=new BlockPos(140,190,0),TARGET=ORIGIN.offset(6,0,2);
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);report.append("PASS ").append(msg).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.vectorRemovalChecks")||mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+180_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1100,760);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timed out at stage "+stage);
   if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
   if(++frames<40||System.nanoTime()-changed<800_000_000L)return;
   if(stage==0){if(mc.screen!=null)mc.setScreen(null);server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(150,196,12,140,24);var level=p.serverLevel();level.setDayTime(6000);for(int x=-2;x<10;x++)for(int z=-2;z<10;z++)for(int y=-1;y<4;y++)level.setBlockAndUpdate(ORIGIN.offset(x,y,z),(y==-1?Blocks.SMOOTH_STONE:Blocks.AIR).defaultBlockState());level.setBlockAndUpdate(TARGET,Blocks.BARREL.defaultBlockState());var variants=java.util.List.of(TimeTechInterfaceRegistration.TIME_BLOCK.get(),TimeTechInterfaceRegistration.CATCHUP_BLOCK.get(),TimeTechInterfaceRegistration.SURPASS_BLOCK.get());for(int i=0;i<3;i++){var pos=ORIGIN.offset(0,0,i*2);level.setBlockAndUpdate(pos,variants.get(i).defaultBlockState());var links=((TimeTechInterfaceBlockEntity)level.getBlockEntity(pos)).vectorConnections();links.connect(links.reserve(Direction.EAST),TARGET,Direction.WEST);}});stage=1;return;}
   if(stage==1){for(int i=0;i<3;i++){var be=mc.level.getBlockEntity(ORIGIN.offset(0,0,i*2));if(!(be instanceof TimeTechInterfaceBlockEntity host)||host.vectorConnections().lines().size()!=1){if(System.nanoTime()-changed<5_000_000_000L)return;throw new AssertionError("Initial link missing");}check(host.vectorConnections().hasVisibleTarget(1),"Variant "+i+" actually synchronizes visible target");}capture("vector-before-removal.png");server(p->check(p.serverLevel().destroyBlock(TARGET,false),"Server destroys actual target barrel"));stage=2;return;}
   if(stage==2){for(int i=0;i<3;i++){var links=((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,i*2))).vectorConnections();if(!links.lines().isEmpty()){if(System.nanoTime()-changed<5_000_000_000L)return;throw new AssertionError("Stale client line");}check(!links.get(1).connected()&&!links.hasVisibleTarget(1),"Variant "+i+" client receives disconnect and hides line, arrow, labels");}capture("vector-after-removal.png");server(p->p.serverLevel().setBlockAndUpdate(TARGET,Blocks.BARREL.defaultBlockState()));stage=3;return;}
   if(stage==3){for(int i=0;i<3;i++){var links=((TimeTechInterfaceBlockEntity)mc.level.getBlockEntity(ORIGIN.offset(0,0,i*2))).vectorConnections();check(links.lines().isEmpty()&&!links.get(1).connected(),"Replacement barrel does not revive variant "+i+" connection");}done=true;finish();}
  }catch(Throwable ex){report.append("FAILED ").append(ex).append('\n');ex.printStackTrace();done=true;finish();}
 }
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable ex){work.completeExceptionally(ex);}});}
 private static void capture(String file)throws Exception{var mc=Minecraft.getInstance();try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of(file));}}
 private static void finish()throws Exception{Files.writeString(Path.of("vector-removal-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
