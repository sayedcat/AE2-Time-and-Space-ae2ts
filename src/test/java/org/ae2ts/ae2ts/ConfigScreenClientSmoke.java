package org.ae2ts.ae2ts;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ConfigScreenClientSmoke {
 static int stage,frames;
 @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
  if(!Boolean.getBoolean("ae2ts.configScreenSmoke"))return;
  var mc=net.minecraft.client.Minecraft.getInstance();if(mc.getOverlay()!=null||mc.screen==null)return;
  try{
   if(stage==0){var container=net.neoforged.fml.ModList.get().getModContainerById("ae2ts").orElseThrow();
    var factory=container.getCustomExtension(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class).orElseThrow();
    var screen=factory.createScreen(container,mc.screen);if(!(screen instanceof net.neoforged.neoforge.client.gui.ConfigurationScreen))throw new AssertionError("Native config factory");
    mc.setScreen(screen);stage=1;return;
   }
   if(stage==1&&++frames>30){
    java.nio.file.Files.writeString(java.nio.file.Path.of("result.txt"),"PASS registered configuration factory and actual native configuration screen initialized/rendered; children="+mc.screen.children().size());
    try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(java.nio.file.Path.of("config.png"));}stage=2;mc.stop();
   }
  }catch(Throwable e){java.nio.file.Files.writeString(java.nio.file.Path.of("result.txt"),"FAILED "+e);stage=2;mc.stop();}
 }
}
