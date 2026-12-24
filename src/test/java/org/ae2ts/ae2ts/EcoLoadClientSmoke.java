package org.ae2ts.ae2ts;

import java.nio.file.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class EcoLoadClientSmoke {
    static boolean done;static int frames;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        if(done||!Boolean.getBoolean("ae2ts.ecoLoadSmoke"))return;var mc=Minecraft.getInstance();
        if(mc.getOverlay()==null&&mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen){mc.screen.onClose();return;}
        if(!(mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen)||mc.getOverlay()!=null||++frames<30)return;
        try{
            var version=ModList.get().getModContainerById("neoecoae").orElseThrow().getModInfo().getVersion().toString();
            if(!version.equals("21.3.0"))throw new AssertionError("Wrong ECO version "+version);
            if(!BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse("neoecoae:integrated_working_station")))throw new AssertionError("Workstation missing");
            Class.forName("cn.dancingsnow.neoecoae.blocks.entity.ECOIntegratedWorkingStationBlockEntity");
            Class.forName("net.pedroksl.advanced_ae.common.entities.ReactionChamberEntity");
            Files.writeString(Path.of("eco-client-result.txt"),"PASSED: actual client reached title; ECO 21.3.0 workstation and AdvancedAE reaction chamber classes transformed and loaded\n");
        }catch(Throwable t){Files.writeString(Path.of("eco-client-result.txt"),"FAILED "+t);t.printStackTrace();}
        done=true;mc.stop();
    }
}
