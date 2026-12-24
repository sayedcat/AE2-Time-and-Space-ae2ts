package org.ae2ts.ae2ts.equipment.compass;
import Item.ModItem;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.ae2ts.ae2ts.worldgen.*;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class VanishingCompassClientSmoke {
 static boolean started,done;static int stage,frames;static long deadline;static BlockPos first,second;static CompletableFuture<Void> work;static StringBuilder report=new StringBuilder();
 static void check(boolean b,String s){if(!b)throw new AssertionError(s);report.append("PASS ").append(s).append('\n');}
 static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();work=new CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));work.complete(null);}catch(Throwable t){work.completeExceptionally(t);}});}
 static class Preview extends Screen {
  Preview(){super(Component.literal("Vanishing Compass - live model"));}public boolean isPauseScreen(){return false;}
  public void render(GuiGraphics g,int x,int y,float dt){g.fill(0,0,width,height,0xff211e2c);g.drawCenteredString(font,title,width/2,25,0xffead9ff);g.pose().pushPose();g.pose().translate(width/2-96,height/2-96,0);g.pose().scale(12,12,1);g.renderItem(ModItem.VANISHING_COMPASS.toStack(),0,0);g.pose().popPose();g.drawCenteredString(font,Component.literal("Intact core target: "+VanishingCompassClient.target()),width/2,height-45,0xffd7b6f1);}
 }
 @SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception {
  if(done||!Boolean.getBoolean("ae2ts.compassSmoke"))return;var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try{
   if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;deadline=System.nanoTime()+240_000_000_000L;mc.createWorldOpenFlows().openWorld("CompassCheck",mc::stop);return;}
   if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);
   if(mc.level==null||mc.player==null||mc.getOverlay()!=null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
   if(++frames<30)return;frames=0;
   if(stage==0){mc.options.guiScale().set(2);mc.resizeDisplay();server(p->{
    var l=p.serverLevel();p.getInventory().clearContent();p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.VANISHING_COMPASS.toStack());p.setNoGravity(true);p.setInvulnerable(true);p.teleportTo(8.5,250,8.5);
    var structure=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ResourceLocation.parse("ae2ts:fallen_star"));
    var set=l.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(ResourceLocation.parse("ae2ts:fallen_star"));var spread=(net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)set.placement();
    for(int i=0;i<2;i++){var chunk=spread.getPotentialStructureChunk(l.getSeed(),(i+2)*80,0);var center=new BlockPos(chunk.getMiddleBlockX(),245,chunk.getMiddleBlockZ());var piece=new FallenStarPiece(l.getStructureManager(),FallenStarVariant.SMALL,center.offset(-3,-3,-4),Rotation.NONE,10);l.getChunk(chunk.x,chunk.z).setStartForStructure(structure,new StructureStart(structure,chunk,0,new PiecesContainer(List.of(piece))));l.setBlockAndUpdate(center,FallenStarPiece.motherRock(10));if(i==0)first=center;else second=center;}
    p.teleportTo(first.getX()+.5,250,first.getZ()+.5);
    p.inventoryMenu.broadcastChanges();});stage=1;return;}
   if(stage==1){if(!first.equals(VanishingCompassClient.target()))return;check(true,"Real server target packet selects first natural core");var stack=ModItem.VANISHING_COMPASS.toStack();var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);check(model!=mc.getModelManager().getMissingModel(),"Dynamic compass model baked");var transformed=model.applyTransform(net.minecraft.world.item.ItemDisplayContext.GUI,new com.mojang.blaze3d.vertex.PoseStack(),false);var quads=transformed.getQuads(null,null,net.minecraft.util.RandomSource.create());check(!quads.isEmpty(),"Live rotated pointer/base quads render");mc.setScreen(new Preview());stage=2;return;}
   if(stage==2){try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("compass-first.png"));}server(p->p.serverLevel().setBlockAndUpdate(first,Blocks.AIR.defaultBlockState()));stage=3;return;}
   if(stage==3){if(VanishingCompassClient.target()==null||first.equals(VanishingCompassClient.target()))return;check(true,"Real core removal retargets client to another intact structure");mc.player.setYRot(90);mc.player.yRotO=90;stage=4;return;}
   if(stage==4){try(var im=Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("compass-next.png"));}server(p->p.serverLevel().setBlockAndUpdate(second,Blocks.AIR.defaultBlockState()));stage=5;return;}
   if(stage==5){if(first.equals(VanishingCompassClient.target())||second.equals(VanishingCompassClient.target()))return;check(true,"Harvested cores no longer displayed");Files.writeString(Path.of("result.txt"),report+"PASS completed\n");done=true;mc.stop();}
  }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("result.txt"),report+"FAIL stage="+stage+" "+t);done=true;mc.stop();}
 }
}
