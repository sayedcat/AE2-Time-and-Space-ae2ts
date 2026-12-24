package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.cosmiceye.*;
import org.ae2ts.ae2ts.integration.jei.CosmicEyeStructureWidget;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class CosmicEyeMegastructureClientSmoke {
 static final BlockPos ORIGIN=new BlockPos(512,140,512);
 static boolean started,done;static int stage,frames;static long deadline;static CompletableFuture<Void> work;
 static final StringBuilder report=new StringBuilder();
 static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
 static void capture(String name)throws Exception{var mc=Minecraft.getInstance();try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of(name+".png"));}}
 static final class Preview extends Screen {
  final CosmicEyeStructureWidget widget=new CosmicEyeStructureWidget();
  Preview(){super(Component.literal("Cosmic Eye JEI"));}
  @Override public void render(GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xff202a38);g.pose().pushPose();float scale=Math.min(width/380f,height/260f);g.pose().scale(scale,scale,1);g.pose().translate(10,10,0);widget.drawWidget(g,0,0);g.pose().popPose();}
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.cosmicEyeMegastructureSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+360_000_000_000L;mc.options.renderDistance().set(10);mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
   if(++frames<65)return;frames=0;
   if(stage==0){mc.setScreen(null);server(p->{var l=p.serverLevel();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();l.setDayTime(6000);l.setWeatherParameters(6000,0,false,false);
    for(int x=29;x<=35;x++)for(int z=29;z<=35;z++){l.getChunk(x,z);l.setChunkForced(x,z,true);}
    l.setBlock(ORIGIN,CosmicEyeRegistration.BLOCK.get().defaultBlockState().setValue(CosmicEyeBlock.FACING,Direction.UP),3);
    var be=(CosmicEyeBlockEntity)l.getBlockEntity(ORIGIN);check(CosmicEyeOperations.build(p,be),"Actual scheduler builds full approved eye structure");
    l.setBlock(ORIGIN.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
    var camera=ORIGIN.offset(72,55,-72).getCenter();var d=ORIGIN.above(10).getCenter().subtract(camera).normalize();p.connection.teleport(camera.x,camera.y,camera.z,(float)Math.toDegrees(Math.atan2(-d.x,d.z)),(float)-Math.toDegrees(Math.asin(d.y)));
   });stage=1;return;}
   if(stage==1){mc.options.hideGui=true;check(mc.level.getBlockState(ORIGIN).getValue(CosmicEyeBlock.FACING)==Direction.UP,"Upward core synchronized");
    for(var facing:Direction.values()){var state=CosmicEyeRegistration.BLOCK.get().defaultBlockState().setValue(CosmicEyeBlock.FACING,facing);var model=mc.getBlockRenderer().getBlockModel(state);check(model!=mc.getModelManager().getMissingModel(),"Baked model "+facing);var q=model.getQuads(state,facing,net.minecraft.util.RandomSource.create(1));check(!q.isEmpty()&&q.getFirst().getSprite().contents().name().getPath().endsWith("/front"),"Eye sprite faces "+facing);}
    capture("cosmic-eye-world");server(p->{p.connection.teleport(ORIGIN.getX()+.5,ORIGIN.getY()+1,ORIGIN.getZ()-2,0,10);p.serverLevel().getBlockState(ORIGIN).useWithoutItem(p.serverLevel(),p,new net.minecraft.world.phys.BlockHitResult(ORIGIN.getCenter(),Direction.NORTH,ORIGIN,false));});stage=2;return;
   }
   if(stage==2){mc.options.hideGui=false;if(!(mc.screen instanceof CosmicEyeScreen screen))return;
    var buttons=screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button).map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).toList();
    check(buttons.size()==1&&buttons.getFirst().equals(Component.translatable("gui.ae2ts.cosmic_eye.dismantle").getString()),"Right-click opens actual screen with dismantle button");
    check(screen.getMenu().value(0)==1&&screen.getMenu().value(1)==1,"Actual formed and online menu synchronization");capture("cosmic-eye-menu");server(p->p.closeContainer());stage=3;return;
   }
   if(stage==3){check(net.neoforged.fml.ModList.get().isLoaded("jei"),"Actual JEI library loaded");mc.setScreen(new Preview());stage=4;return;}
   if(stage==4){capture("cosmic-eye-jei");var preview=(Preview)mc.screen;preview.widget.mouseClicked(245,215,0);stage=5;return;}
   if(stage==5){capture("cosmic-eye-jei-rules");var preview=(Preview)mc.screen;preview.widget.mouseClicked(245,215,0);preview.widget.mouseClicked(201,215,0);stage=6;return;}
   capture("cosmic-eye-jei-layer");Files.writeString(Path.of("cosmic-eye-megastructure-results.txt"),"PASSED\n"+report);done=true;mc.stop();
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("cosmic-eye-megastructure-results.txt"),"FAILED stage="+stage+" "+e+"\n"+report);done=true;mc.stop();}
 }
}
