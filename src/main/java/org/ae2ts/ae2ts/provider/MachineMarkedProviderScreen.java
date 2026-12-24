package org.ae2ts.ae2ts.provider;

import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import appeng.client.Point;
import appeng.client.gui.ICompositeWidget;
import org.ae2ts.ae2ts.mixin.ProviderToolbarAccessor;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;

public class MachineMarkedProviderScreen<C extends ConjugatePatternProviderMenu> extends PatternProviderScreen<C> {
    private ConjugateProviderModeButton providerMode;
    public MachineMarkedProviderScreen(C menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
        widgets.add("machineMarkerPanel",new MarkerPanel());
    }

    protected final void addProviderModeButton() {
        providerMode=addToLeftToolbar(new ConjugateProviderModeButton(menu::isNetworkBridge, menu::toggleProviderMode));
    }

    @Override protected void updateBeforeRender(){
        super.updateBeforeRender();
        if(providerMode!=null){providerMode.visible=!menu.isStructureInlet();providerMode.active=providerMode.visible;}
    }

    private final class MarkerPanel implements ICompositeWidget {
        private Rect2i bounds=new Rect2i(0,0,0,0);
        @Override public void setPosition(Point position){}
        @Override public void setSize(int width,int height){}
        @Override public Rect2i getBounds(){return bounds;}
        @Override public void updateBeforeRender(){
            if(menu.isStructureInlet()){
                bounds=new Rect2i(0,0,0,0);
                var pos=(SlotPositionAccessor)menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();
                pos.ae2ts$setX(-10000);pos.ae2ts$setY(-10000);return;
            }
            var bar=((ProviderToolbarAccessor)MachineMarkedProviderScreen.this).ae2ts$providerToolbar().getBounds();
            bounds=new Rect2i(bar.getX()-2,bar.getY()-1,bar.getWidth()+1,bar.getHeight()+25);
            var slot=menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();
            var pos=(SlotPositionAccessor)slot;
            pos.ae2ts$setX(bounds.getX()+3);pos.ae2ts$setY(bounds.getY()+bounds.getHeight()-22);
        }
        @Override public void drawBackgroundLayer(GuiGraphics graphics,Rect2i screen,Point mouse){
            if(menu.isStructureInlet())return;
            int x=screen.getX()+bounds.getX(),y=screen.getY()+bounds.getY();
            graphics.blitSprite(ResourceLocation.parse("ae2:vertical_buttons_bg"),x,y,1,bounds.getWidth(),bounds.getHeight());
            var slot=menu.getSlots(ConjugatePatternProviderMenu.MACHINE_MARKER).getFirst();
            int sx=screen.getX()+slot.x,sy=screen.getY()+slot.y;
            graphics.pose().pushPose();
            graphics.pose().translate(0,0,2);
            graphics.fill(sx-1,sy-1,sx+17,sy+17,0xff848497);
            graphics.fill(sx,sy,sx+17,sy+17,0xffeeeeef);
            graphics.fill(sx,sy,sx+16,sy+16,0xffadaebf);
            graphics.pose().popPose();
        }
    }
}
