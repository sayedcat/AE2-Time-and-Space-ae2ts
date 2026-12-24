package org.ae2ts.ae2ts.cosmiceye;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class CosmicEyeScreen extends AbstractContainerScreen<CosmicEyeMenu> {
    public CosmicEyeScreen(CosmicEyeMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=228;imageHeight=214;inventoryLabelY=120;}
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event){event.register(CosmicEyeSystems.MENU.get(),CosmicEyeScreen::new);}
    @Override protected void init(){
        super.init();
        addRenderableWidget(new net.minecraft.client.gui.components.Button(leftPos+160,topPos+5,62,18,
                Component.translatable("gui.ae2ts.cosmic_eye.dismantle"),button->{if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0);},supplier->supplier.get()){
            @Override protected void renderWidget(GuiGraphics g,int x,int y,float partial){
                org.ae2ts.ae2ts.client.AeGuiTheme.button(g,getX(),getY(),width,height,isHoveredOrFocused());
                g.drawString(net.minecraft.client.Minecraft.getInstance().font,getMessage(),getX()+(width-net.minecraft.client.Minecraft.getInstance().font.width(getMessage()))/2,getY()+5,0xff413f54,false);
            }
        });
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        org.ae2ts.ae2ts.client.AeGuiTheme.panel(g,leftPos,topPos,imageWidth,imageHeight);
        for(var s:menu.slots)org.ae2ts.ae2ts.client.AeGuiTheme.slot(g,leftPos+s.x,topPos+s.y);
        org.ae2ts.ae2ts.client.AeGuiTheme.inventory(g,menu,leftPos,topPos);
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawString(font,Component.translatable("gui.ae2ts.cosmic_eye.title"),8,9,0x413f54,false);
        g.drawString(font,Component.translatable("gui.ae2ts.cosmic_eye.formed_"+menu.value(0)),8,32,0x413f54,false);
        g.drawString(font,Component.translatable("gui.ae2ts.cosmic_eye.network_"+menu.value(1)),8,47,0x413f54,false);
        g.drawString(font,"63 × 63 × 47",8,62,0x413f54,false);
        g.drawString(font,Component.translatable("gui.ae2ts.cosmic_eye."+(menu.value(2)==1?"day":"night")),8,77,0x413f54,false);
        g.drawString(font,Component.translatable("gui.ae2ts.cosmic_eye.time"),8,92,0x413f54,false);
        g.drawString(font,playerInventoryTitle,8,120,0x413f54,false);
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);}
}
