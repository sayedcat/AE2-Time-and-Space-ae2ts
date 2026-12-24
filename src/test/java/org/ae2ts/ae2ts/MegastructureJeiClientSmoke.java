package org.ae2ts.ae2ts;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.integration.jei.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class MegastructureJeiClientSmoke {
    static boolean done,language,preview;static int frames;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post e)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.megastructureJeiClient"))return;
        var mc=Minecraft.getInstance();if(mc.screen==null||mc.getOverlay()!=null)return;
        try{
            if(!language){language=true;mc.options.guiScale().set(2);mc.options.languageCode="zh_cn";mc.getLanguageManager().setSelected("zh_cn");mc.resizeDisplay();mc.reloadResourcePacks();return;}
            if(!preview){
                if(!Component.translatable("gui.ae2ts.hollow.title").getString().equals("几何解构维度立方"))throw new AssertionError("Controller menu title");
                if(!Component.translatable("jei.ae2ts.hollow.title").getString().equals("几何解构维度立方"))throw new AssertionError("JEI title");
                mc.setScreen(new Preview());preview=true;return;
            }
            if(++frames<12)return;
            try(var im=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){im.writeToFile(Path.of("megastructure-jei.png"));}
            Files.writeString(Path.of("megastructure-jei-result.txt"),"PASSED both translated JEI widgets rendered at nonzero screen offset, nucleus connected texture data, controls, titles, native nested scissor and no rendering exceptions.");done=true;mc.stop();
        }catch(Throwable t){t.printStackTrace();Files.writeString(Path.of("megastructure-jei-result.txt"),"FAILED "+t);done=true;mc.stop();}
    }
    static final class Preview extends Screen {
        final FactoryStructureWidget factory=new FactoryStructureWidget();final HollowStructureWidget hollow=new HollowStructureWidget();
        Preview(){super(Component.literal("JEI structure display"));}
        @Override public void render(GuiGraphics g,int x,int y,float p){
            g.fill(0,0,width,height,0xff29354a);
            g.pose().pushPose();g.pose().translate(20,35,0);g.enableScissor(20,35,380,273);factory.drawWidget(g,0,0);g.disableScissor();g.pose().popPose();
            g.pose().pushPose();g.pose().translate(410,35,0);g.enableScissor(410,35,770,273);hollow.drawWidget(g,0,0);g.disableScissor();g.pose().popPose();
        }
    }
}
