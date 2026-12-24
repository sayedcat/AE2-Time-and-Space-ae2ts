package org.ae2ts.ae2ts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import java.nio.file.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class UniversalGridClientChecks {
 private static boolean opened,done;private static int stage,frames;private static long deadline,changed;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.universalGridChecks"))return;
  try{
   mc.options.pauseOnLostFocus=false;if(mc.getOverlay()!=null){if(opened&&System.nanoTime()>deadline)throw new AssertionError("overlay timeout");return;}
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,800);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("timeout stage "+stage);if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;changed=System.nanoTime();frames=0;}
   if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
   if(stage==0){var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);CreativeModeTabs.tryRebuildTabContents(p.serverLevel().enabledFeatures(),true,p.serverLevel().registryAccess());check(true,"Integrated server startup creative rebuild completes (reported crash path)");work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});stage=1;return;}
   if(stage==1){
    CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(),true,mc.level.registryAccess());
    var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse("universalgrid:wireless_universal_grid"));
    var tabs=BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(t->t.getDisplayItems().stream().anyMatch(stack->stack.is(item))).toList();
    check(!tabs.isEmpty(),"Universal Grid appears in actual creative tab");
    var entries=tabs.getFirst().getDisplayItems().stream().filter(stack->stack.is(item)).toList();
    check(entries.size()==2,"One empty and one fully charged normal universal grid");boolean empty=false,full=false;
    for(var stack:entries){var energy=stack.getCapability(Capabilities.EnergyStorage.ITEM);check(Class.forName("com.refinedmods.refinedstorage.neoforge.support.energy.EnergyStorageAdapter").isInstance(energy),"Original concrete RS adapter available on client");empty|=energy.getEnergyStored()==0;full|=energy.getEnergyStored()==energy.getMaxEnergyStored()&&energy.getEnergyStored()>0;check(!stack.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL).isEmpty(),"Original universal grid tooltip works");}
    check(empty&&full,"Actual client creative tab contains distinct empty and full variants");
    mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.player.connection.enabledFeatures(),true));stage=2;frames=0;changed=System.nanoTime();return;
   }
   if(stage==2){check(mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen,"Real creative inventory opens without duplicate-entry exception");
    try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("universalgrid-creative.png"));}
    check(net.neoforged.fml.ModList.get().isLoaded("jei"),"Actual client includes JEI creative ingredient discovery");done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED ").append(e).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("universalgrid-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
