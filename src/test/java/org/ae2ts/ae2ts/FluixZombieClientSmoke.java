package org.ae2ts.ae2ts;

import java.nio.file.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.entity.*;
import org.ae2ts.ae2ts.entity.client.FluixZombieRenderer;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class FluixZombieClientSmoke {
 private static boolean started,done;private static int stage,frames;private static long deadline;
 private static java.util.UUID uuid;private static CompletableFuture<Void> work;
 private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
 private static void setup(){
  var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{
   mc.getSingleplayerServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL,true);
   var l=mc.getSingleplayerServer().overworld();l.setDayTime(18000);var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(.5,191,4,180,10);p.setNoGravity(true);p.getAbilities().flying=true;p.onUpdateAbilities();
   var pos=new BlockPos(0,190,0);l.setBlock(pos.below(),Blocks.SMOOTH_STONE.defaultBlockState(),3);l.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
   for(var old:l.getEntitiesOfClass(FluixInfectedZombie.class,new net.minecraft.world.phys.AABB(pos).inflate(3)))old.discard();
   var stack=FluixZombieRegistration.EGG.get().getDefaultInstance();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);
   var result=p.gameMode.useItemOn(p,l,stack,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(pos.below().getCenter().add(0,.5,0),net.minecraft.core.Direction.UP,pos.below(),false));
   check(result.consumesAction(),"Real egg use accepted");var entities=l.getEntitiesOfClass(FluixInfectedZombie.class,new net.minecraft.world.phys.AABB(pos).inflate(3));check(entities.size()==1,"Real egg creates one infected zombie");var z=entities.getFirst();z.setBaby(false);z.setNoAi(true);z.setInvulnerable(true);z.setPersistenceRequired();uuid=z.getUUID();work.complete(null);
  }catch(Throwable e){work.completeExceptionally(e);}});
 }
 private static class Preview extends Screen {
  final FluixInfectedZombie z;
  Preview(FluixInfectedZombie z){super(Component.literal("Fluix zombie client preview"));this.z=z;}
  @Override public boolean isPauseScreen(){return false;}
  @Override public void render(GuiGraphics g,int mx,int my,float dt){
   z.clearFire();
   g.fill(0,0,width,height,0xff171c25);g.drawCenteredString(font,Component.literal("福鲁伊克斯侵蚀僵尸 · 游戏内渲染"),width/2,15,0xffe5d7f5);
   InventoryScreen.renderEntityInInventoryFollowsAngle(g,width/6-44,39,width/6+44,height-35,65,0F,0F,0F,z);
   z.yBodyRot=180;z.setYRot(180);z.yHeadRot=180;
   InventoryScreen.renderEntityInInventory(g,width/2,height-40,65,new org.joml.Vector3f(),new org.joml.Quaternionf().rotationZ((float)Math.PI).rotateY((float)Math.PI),null,z);
   z.yBodyRot=0;z.setYRot(0);z.yHeadRot=0;
   var stack=FluixZombieRegistration.EGG.get().getDefaultInstance();g.pose().pushPose();g.pose().translate(width*5/6F-32,height/2F-32,0);g.pose().scale(4,4,1);g.renderItem(stack,0,0);g.pose().popPose();
   g.drawCenteredString(font,Component.literal("原版僵尸模型与动画 · 无头顶尖锥"),width/2,height-20,0xffaeb2bf);
  }
 }
 @SubscribeEvent public static void frame(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
  if(done||!Boolean.getBoolean("ae2ts.fluixZombieSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;deadline=System.nanoTime()+240000000000L;Files.writeString(Path.of("fluix-zombie-progress.txt"),"Opening fixture world from "+mc.screen.getClass().getName());mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(started)check(System.nanoTime()<deadline,"Client timed out stage="+stage);
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}if(++frames<30)return;
   if(stage==0){if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;setup();stage=1;return;}
   if(stage==1){
    var entity=mc.level.entitiesForRendering();FluixInfectedZombie found=null;for(var e:entity)if(e.getUUID().equals(uuid))found=(FluixInfectedZombie)e;if(found==null)return;
    check(mc.getEntityRenderDispatcher().getRenderer(found) instanceof FluixZombieRenderer,"Client registers actual native zombie renderer");
    check(mc.getResourceManager().getResource(FluixZombieRenderer.TEXTURE).isPresent(),"Entity skin available");
    var stack=FluixZombieRegistration.EGG.get().getDefaultInstance();var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);check(model!=mc.getModelManager().getMissingModel(),"Egg model loads");
    check(model.getParticleIcon().contents().name().toString().equals("ae2ts:item/fluix_infected_zombie_spawn_egg"),"Egg uses original custom sprite without tint layers");
    var quads=model.getQuads(null,null,net.minecraft.util.RandomSource.create(0));
    check(!quads.isEmpty(),"Egg has actual baked item quads");
    for(var quad:quads)if(quad.isTinted())check(mc.getItemColors().getColor(stack,quad.getTintIndex())==0xFFFFFFFF,"Precolored egg quads must retain their original RGB colors");
    check(found.getName().getString().equals("福鲁伊克斯侵蚀僵尸")&&stack.getHoverName().getString().equals("福鲁伊克斯侵蚀僵尸刷怪蛋"),"Entity and egg Chinese names resolved");
    mc.setScreen(new Preview(found));stage=2;frames=0;return;
   }
   if(stage==2){try(var img=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){img.writeToFile(Path.of("fluix-zombie-client.png"));}Files.writeString(Path.of("fluix-zombie-result.txt"),"PASSED: real spawn-egg use creates entity; server-to-client entity sync; custom zombie renderer and exact original texture; custom egg sprite and localized names; actual baked egg tint is white and preserves original RGB; actual GUI-rendered front/back and inventory egg screenshot.");done=true;mc.stop();}
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("fluix-zombie-result.txt"),"FAILED stage="+stage+" "+e);done=true;mc.stop();}
 }
}
