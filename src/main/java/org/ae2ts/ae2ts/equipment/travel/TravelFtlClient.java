package org.ae2ts.ae2ts.equipment.travel;

import java.math.BigInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Receives authoritative speed and displays persistent threshold text above the hotbar. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TravelFtlClient {
    private static BigInteger speed=TravelFtlFlight.INITIAL;
    private static Object player;
    private static ResourceLocation dimension;
    private static int crossingTicks;
    public static void progress(int ticks){crossingTicks=Math.max(0,Math.min(100,ticks));}
    public static void receive(TravelArmorNetwork.FlightState packet){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.level==null||!mc.level.dimension().location().equals(packet.dimension())||packet.speed().signum()<=0)return;
        player=mc.player;dimension=packet.dimension();speed=packet.speed();if(speed.compareTo(BigInteger.valueOf(65536))<0)crossingTicks=0;
    }
    public static BigInteger speed(){
        var mc=Minecraft.getInstance();
        return mc.player!=null&&mc.player==player&&mc.level!=null
                &&mc.level.dimension().location().equals(dimension)&&TravelFtlFlight.active(mc.player)?speed:TravelFtlFlight.INITIAL;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.player!=player||!TravelFtlFlight.active(mc.player)){speed=TravelFtlFlight.INITIAL;player=null;dimension=null;crossingTicks=0;}
    }
    @SubscribeEvent public static void layers(RegisterGuiLayersEvent event){
        event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE,ResourceLocation.parse("ae2ts:ftl_warning"),(g,dt)->render(g));
    }
    public static void render(GuiGraphics g){
        var mc=Minecraft.getInstance();int level=TravelFtlFlight.warning(speed());
        if(level==0||mc.options.hideGui||mc.screen!=null)return;
        var text=level==2&&mc.level.dimension().equals(org.ae2ts.ae2ts.dimension.TimeCollapseDimension.KEY)
                ?Component.translatable("ae2ts.genesis.progress",crossingTicks/20,5)
                :Component.translatable("hud.ae2ts.travel_armor."+(level==2?"light":"escape"));
        int x=(g.guiWidth()-mc.font.width(text))/2,y=g.guiHeight()-76;
        g.fill(x-5,y-3,x+mc.font.width(text)+5,y+12,0x99101b2a);
        g.drawString(mc.font,text,x,y,level==2?0xffffdf90:0xffb8ecff,true);
    }
    private TravelFtlClient(){}
}
