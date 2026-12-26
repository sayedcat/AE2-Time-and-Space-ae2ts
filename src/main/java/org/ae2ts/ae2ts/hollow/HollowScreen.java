package org.ae2ts.ae2ts.hollow;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HollowScreen extends AbstractContainerScreen<HollowMenu> {
    public HollowScreen(HollowMenu menu,Inventory inv,Component title){super(menu,inv,title);imageWidth=176;imageHeight=208;inventoryLabelY=114;}
    @SubscribeEvent public static void register(RegisterMenuScreensEvent event){event.register(HollowRegistration.MENU.get(),HollowScreen::new);}
    @Override protected void init(){
        super.init();
        addRenderableWidget(net.minecraft.client.gui.components.Button.builder(Component.translatable("gui.ae2ts.hollow.dismantle"),
                button->{if(minecraft!=null&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,HollowMenu.DISMANTLE);})
                .bounds(leftPos+130,topPos+5,40,16)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.ae2ts.hollow.dismantle_hint"))).build());
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        g.fill(leftPos,topPos,leftPos+176,topPos+208,0xff555564);g.fill(leftPos+1,topPos+1,leftPos+175,topPos+207,0xfff3f3f7);g.fill(leftPos+3,topPos+3,leftPos+173,topPos+205,0xffc8c8d0);
        for(var s:menu.slots){int x=leftPos+s.x,y=topPos+s.y;g.fill(x-1,y-1,x+17,y+17,0xff777786);g.fill(x,y,x+17,y+17,0xffeeeeef);g.fill(x,y,x+16,y+16,0xffa2a2ad);}
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        super.renderLabels(g,mx,my);
        g.drawString(font,Component.translatable("gui.ae2ts.hollow.structure_"+menu.value(0)),8,27,menu.value(0)==1?0x247e79:0x845e41,false);
        g.drawString(font,Component.translatable(menu.legacy()?"gui.ae2ts.hollow.legacy_size":"gui.ae2ts.hollow.size"),8,42,0x45455b,false);
        g.drawString(font,Component.translatable("gui.ae2ts.hollow.left_"+menu.value(1)),8,57,0x45455b,false);
        g.drawString(font,Component.translatable("gui.ae2ts.hollow.right_"+menu.value(2)),8,72,0x45455b,false);
        g.drawString(font,Component.translatable(menu.value(3)==1?"gui.ae2ts.hollow.processing":"gui.ae2ts.hollow.waiting"),8,87,0x45455b,false);
    }
    @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);}
}
