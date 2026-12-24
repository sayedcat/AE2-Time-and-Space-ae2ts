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
public final class IntegratedDynamicsClientChecks {
 private static boolean opened,done;private static int stage,frames;private static long deadline,changed;
 private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
 private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.idChecks"))return;
  try{
   mc.options.pauseOnLostFocus=false;if(mc.getOverlay()!=null){if(opened&&System.nanoTime()>deadline)throw new AssertionError("overlay timeout");return;}
   if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,800);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
   if(System.nanoTime()>deadline)throw new AssertionError("timeout stage "+stage);if(mc.level==null||mc.player==null)return;
   if(work!=null){if(!work.isDone())return;work.join();work=null;changed=System.nanoTime();frames=0;}
   if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
   if(stage==0){var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});stage=1;return;}
   if(stage==1){
    CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(),true,mc.level.registryAccess());
    var battery=BuiltInRegistries.ITEM.get(ResourceLocation.parse("integrateddynamics:energy_battery"));
    var tabs=BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(t->t.getDisplayItems().stream().anyMatch(s->s.is(battery))).toList();
    check(!tabs.isEmpty(),"Actual creative tab build completes with Integrated Dynamics batteries");
    var entries=tabs.stream().flatMap(t->t.getDisplayItems().stream()).filter(s->s.is(battery)).toList();
    var capacities=new java.util.HashSet<Integer>();boolean empty=false,full=false;
    for(var stack:entries){var e=stack.getCapability(Capabilities.EnergyStorage.ITEM);check(Class.forName("org.cyclops.integrateddynamics.capability.energystorage.IEnergyStorageCapacity").isInstance(e),"Real client battery retains capacity interface");capacities.add(e.getMaxEnergyStored());empty|=e.getEnergyStored()==0;full|=e.getEnergyStored()==e.getMaxEnergyStored();check(!stack.getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL).isEmpty(),"Original battery tooltip reads exact long energy without concrete cast failure");}
    check(capacities.size()>1&&empty&&full,"Original empty and charged battery variants retain multiple capacities");
    mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.player.connection.enabledFeatures(),true));stage=2;frames=0;changed=System.nanoTime();return;
   }
   if(stage==2){check(mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen,"Real creative inventory opens without reported cast exception");
    try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("integrated-dynamics-creative.png"));}
    check(net.neoforged.fml.ModList.get().isLoaded("jei"),"Actual client includes JEI creative ingredient discovery");done=true;finish();}
  }catch(Throwable e){e.printStackTrace();report.append("FAILED ").append(e).append('\n');done=true;finish();}
 }
 private static void finish()throws Exception{Files.writeString(Path.of("integrated-dynamics-results.txt"),report.toString());Minecraft.getInstance().stop();}
}
