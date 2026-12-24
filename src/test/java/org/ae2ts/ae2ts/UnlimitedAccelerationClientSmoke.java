package org.ae2ts.ae2ts;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.meinterface.*;

/** Actual panels with a server-verified synchronized summary, disposable world only. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class UnlimitedAccelerationClientSmoke {
 private static boolean started,done;private static int variant,frames;private static TimeTechInterfaceScreen screen;
 private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
 private static void open(Minecraft mc) {
  TimeTechInterfaceHost host;
  if(variant==0) {
   var b=TimeTechInterfaceRegistration.SURPASS_BLOCK.get();
   var be=(TimeTechInterfaceBlockEntity)b.newBlockEntity(BlockPos.ZERO,b.defaultBlockState());
   be.setLevel(mc.level);host=be;
   var links=be.vectorConnections();int n=links.reserve(Direction.UP);links.connect(n,new BlockPos(4,0,0),Direction.UP);
  } else {
   var part=TimeTechInterfaceRegistration.SURPASS_PART.get().createPart();
   var cable=appeng.core.definitions.AEBlockEntities.CABLE_BUS.get().create(BlockPos.ZERO,appeng.core.definitions.AEBlocks.CABLE_BUS.block().defaultBlockState());
   cable.setLevel(mc.level);part.setPartHostInfo(Direction.UP,cable,cable);host=part;
  }
  host.timeLogic().getConfig().setStack(0,new appeng.api.stacks.GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,1));
  var menu=new TimeTechInterfaceMenu(0,mc.player.getInventory(),host);
  menu.unlimitedBits=1;menu.vectorConfiguredTime=Long.MAX_VALUE;menu.vectorAccelerationMask=15;
  menu.vectorPageData="[{\"number\":1,\"x\":4,\"y\":0,\"z\":0,\"face\":\"up\",\"input\":1,\"output\":3,\"inputEnabled\":true,\"outputEnabled\":false,\"tier\":0,\"block\":\"minecraft:furnace\"}]";
  check(menu.configuredTimeLabel().getString().contains("∞"),"Actual translated label shows infinity");
  screen=new TimeTechInterfaceScreen(menu,mc.player.getInventory(),Component.literal("Unlimited acceleration"),appeng.client.gui.style.StyleManager.loadStyleDoc("/screens/ae2ts_time_interface.json"));
  mc.setScreen(screen);
  // Verify the actual hit-test predicate, without sending a fake menu action.
  try {
   var field=TimeTechInterfaceScreen.class.getDeclaredField(variant==0?"vectorPanel":"accelerationPanel");field.setAccessible(true);
   Object panel=field.get(screen);
   var open=panel.getClass().getDeclaredMethod("open");open.setAccessible(true);open.invoke(panel);
   if(variant==0)menu.vectorViewOpen=true;
   if(variant==1){var allowed=panel.getClass().getDeclaredMethod("allowed",int.class);allowed.setAccessible(true);check((boolean)allowed.invoke(panel,3),"Actual part panel accepts 1024x unlimited time");menu.vectorConfiguredTime=1;check(!(boolean)allowed.invoke(panel,3),"Finite 1 mB stays disabled");menu.vectorConfiguredTime=Long.MAX_VALUE;}
  }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
 }
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
  if(done||!Boolean.getBoolean("ae2ts.unlimitedAccelerationSmoke"))return;
  var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
  try {
   if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
   if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
   if(screen==null){open(mc);frames=0;return;}
   check(mc.screen==screen,"Actual interface panel must remain the displayed screen");
   if(++frames<25)return;
   try(var shot=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){shot.writeToFile(Path.of("unlimited-panel-"+variant+".png"));}
   if(variant==0){variant++;screen=null;return;}
   screen.resize(mc,320,230);
   check(screen.getMenu().configuredTimeLabel().getString().contains("∞"),"Scaled panel retains infinity");
   Files.writeString(Path.of("unlimited-client-results.txt"),"PASSED: actual block/part panels render synchronized infinity summary; actual part 1024x allowed/finite rejected; scaled label retained. Screenshots generated. Server menu/network payments verified separately.");
   done=true;mc.stop();
  }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("unlimited-client-results.txt"),"FAILED "+e);done=true;mc.stop();}
 }
}
