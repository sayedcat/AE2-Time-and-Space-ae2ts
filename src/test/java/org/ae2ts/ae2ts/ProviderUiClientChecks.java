package org.ae2ts.ae2ts;
import appeng.client.gui.AEBaseScreen;
import appeng.core.definitions.AEBlocks;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.provider.*;
import org.ae2ts.ae2ts.mixin.ProviderToolbarAccessor;
import java.nio.file.*;
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class ProviderUiClientChecks {
 private static boolean done,opened;private static int stage,frames;private static long changed,deadline;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);report.append("PASS ").append(msg).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.providerUiChecks")||mc.getOverlay()!=null)return;
  try{
   mc.options.pauseOnLostFocus=false;
   if(!opened){opened=true;deadline=System.nanoTime()+180_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1100,760);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("Timed out at stage "+stage);
   if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
   if(++frames<40||System.nanoTime()-changed<800_000_000L)return;
   if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(141.5,191,3.5,180,0);var level=p.serverLevel();level.setBlockAndUpdate(new BlockPos(140,190,0),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());for(int i=0;i<2;i++){var pos=new BlockPos(141+i,190,0);level.setBlockAndUpdate(pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());level.setBlockAndUpdate(pos,(i==0?ConjugatePatternProviderRegistration.BLOCK.get():ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get()).defaultBlockState());var be=(PatternProviderBlockEntity)level.getBlockEntity(pos);((ConjugatePatternProviderLogic)be.getLogic()).getMachineMarker().setItemDirect(0,AEBlocks.INSCRIBER.stack());}});stage=1;return;}
   if(stage==1||stage==3){boolean extended=stage==3;server(p->{p.closeContainer();MenuOpener.open(extended?ConjugatePatternProviderRegistration.EXTENDED_MENU.get():ConjugatePatternProviderRegistration.MENU.get(),p,MenuLocators.forBlockEntity(p.serverLevel().getBlockEntity(new BlockPos(extended?142:141,190,0))));});stage++;return;}
   if(stage==2||stage==4){if(!(mc.screen instanceof MachineMarkedProviderScreen<?> screen))return;var bar=((ProviderToolbarAccessor)screen).ae2ts$providerToolbar().getBounds();var slot=screen.getMenu().getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();
    check(slot.x==bar.getX()+1,"Marker left edge aligns native toolbar content; stage="+stage);
    check(slot.x+16<=bar.getX()+bar.getWidth(),"Marker right edge stays inside native toolbar width");
    check(slot.y==bar.getY()+bar.getHeight()+2,"Marker joins directly beneath actual visible toolbar buttons");
    check(slot.getItem().is(AEBlocks.INSCRIBER.asItem()),"Real machine marker synchronizes and renders");
    check(screen.getExclusionZones().stream().anyMatch(r->r.getX()==screen.getGuiLeft()+bar.getX()-2&&r.getHeight()==bar.getHeight()+25),"Merged panel participates in native JEI exclusion geometry");
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(stage==2?"provider-base-merged.png":"provider-extended-merged.png"));}
    if(stage==4){done=true;finish();return;}stage=3;frames=0;return;
   }
  }catch(Throwable ex){report.append("FAILED ").append(ex).append('\n');ex.printStackTrace();done=true;finish();}
 }
 private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable ex){work.completeExceptionally(ex);}});}
 private static void finish()throws Exception{Files.writeString(Path.of("provider-ui-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
