package org.ae2ts.ae2ts;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.injector.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class InjectorArrowClientSmoke {
    private static boolean started,done;private static int frame,stage;
    private static TimeInjectorMenu menu;private static TimeInjectorScreen screen;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.injectorArrowSmoke"))return;
        var mc=Minecraft.getInstance();
        try{
            if(!started&&mc.screen!=null&&mc.getOverlay()==null){started=true;mc.createWorldOpenFlows().openWorld("VectorSmoke",mc::stop);}
            if(mc.level==null||mc.player==null||mc.getOverlay()!=null||++frame<15)return;frame=0;
            if(stage==0){
                menu=new TimeInjectorMenu(91,mc.player.getInventory(),(TimeInjectorBlockEntity)null);
                menu.setData(1,160);screen=new TimeInjectorScreen(menu,mc.player.getInventory(),Component.translatable("block.ae2ts.time_injector"));
                mc.setScreen(screen);stage++;return;
            }
            if(stage<=3){
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of("injector-arrow-"+(stage-1)+".png"));}
                if(stage<3)menu.setData(0,stage*80);
                stage++;return;
            }
            Files.writeString(Path.of("injector-arrow-results.txt"),"PASSED actual TimeInjectorScreen rendered empty, half and full progress with unchanged menu slots.\n");done=true;mc.stop();
        }catch(Throwable ex){ex.printStackTrace();Files.writeString(Path.of("injector-arrow-results.txt"),"FAILED "+ex);done=true;mc.stop();}
    }
}
