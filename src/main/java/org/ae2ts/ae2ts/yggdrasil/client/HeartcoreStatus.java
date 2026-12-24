package org.ae2ts.ae2ts.yggdrasil.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.ae2ts.ae2ts.yggdrasil.YggdrasilHeartcoreBlockEntity;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HeartcoreStatus {
    public static boolean visible(YggdrasilHeartcoreBlockEntity heart,boolean targeting,boolean hidden){return targeting&&!hidden&&heart!=null&&heart.growing();}
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();
        if(net.neoforged.fml.ModList.get().isLoaded("jade"))return;
        if(mc.level==null||mc.options.hideGui||!(mc.hitResult instanceof BlockHitResult hit))return;
        if(mc.level.getBlockEntity(hit.getBlockPos()) instanceof YggdrasilHeartcoreBlockEntity heart&&visible(heart,true,false)){
            var text=Component.translatable("gui.ae2ts.yggdrasil.growing");
            event.getGuiGraphics().drawString(mc.font,text,(mc.getWindow().getGuiScaledWidth()-mc.font.width(text))/2,mc.getWindow().getGuiScaledHeight()/2+17,0xffffff55);
        }
    }
}
