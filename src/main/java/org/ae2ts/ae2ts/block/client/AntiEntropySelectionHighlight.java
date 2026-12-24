package org.ae2ts.ae2ts.block.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import org.ae2ts.ae2ts.block.AntiEntropyBlockRegistration;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class AntiEntropySelectionHighlight {
    @SubscribeEvent public static void highlight(RenderHighlightEvent.Block event){
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.screen!=null)return;
        var pos=event.getTarget().getBlockPos();
        if(!mc.level.getBlockState(pos).is(AntiEntropyBlockRegistration.BLOCK.get()))return;
        var camera=event.getCamera().getPosition();
        LevelRenderer.renderLineBox(event.getPoseStack(),event.getMultiBufferSource().getBuffer(RenderType.lines()),
                pos.getX()-camera.x-.002,pos.getY()-camera.y-.002,pos.getZ()-camera.z-.002,
                pos.getX()-camera.x+1.002,pos.getY()-camera.y+1.002,pos.getZ()-camera.z+1.002,
                .55f,.88f,1f,1f);
        event.setCanceled(true);
    }
    private AntiEntropySelectionHighlight(){}
}
