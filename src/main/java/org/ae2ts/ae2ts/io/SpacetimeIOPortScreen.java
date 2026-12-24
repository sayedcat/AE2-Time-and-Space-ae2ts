package org.ae2ts.ae2ts.io;

import appeng.api.config.*;
import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.ServerSettingToggleButton;
import appeng.client.gui.widgets.SettingToggleButton;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SpacetimeIOPortScreen extends UpgradeableScreen<SpacetimeIOPortMenu> {
    private net.minecraft.client.gui.components.Button filterMode;
    private final SettingToggleButton<FullnessMode> fullness=new ServerSettingToggleButton<>(Settings.FULLNESS_MODE,FullnessMode.EMPTY);
    private final SettingToggleButton<OperationMode> operation=new ServerSettingToggleButton<>(Settings.OPERATION_MODE,OperationMode.EMPTY);
    private final SettingToggleButton<RedstoneMode> redstone=new ServerSettingToggleButton<>(Settings.REDSTONE_CONTROLLED,RedstoneMode.IGNORE);
    public SpacetimeIOPortScreen(SpacetimeIOPortMenu menu,Inventory player,Component title,ScreenStyle style){
        super(menu,player,title,style);addToLeftToolbar(fullness);addToLeftToolbar(redstone);widgets.add("operationMode",operation);
    }
    @Override protected void init(){
        super.init();filterMode=addRenderableWidget(new SilverButton(leftPos+65,topPos+90,46,18));
    }
    private Component modeText(){return Component.translatable(menu.blacklist?"gui.ae2ts.io.blacklist":"gui.ae2ts.io.whitelist");}
    @Override protected void updateBeforeRender(){
        super.updateBeforeRender();fullness.set(menu.fullMode);operation.set(menu.operationMode);redstone.set(menu.getRedStoneMode());redstone.setVisibility(menu.hasUpgrade(AEItems.REDSTONE_CARD));if(filterMode!=null)filterMode.setMessage(modeText());
    }
    @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){
        super.drawBG(g,x,y,mx,my,partial);drawItem(g,x+58,y+17,AEItems.ITEM_CELL_1K.stack());drawItem(g,x+102,y+17,AEBlocks.DRIVE.stack());
        for(var slot:menu.getSlots(appeng.menu.SlotSemantics.CONFIG)){
            int sx=x+slot.x,sy=y+slot.y;g.fill(sx-1,sy-1,sx+17,sy+17,0xff777d83);g.fill(sx,sy,sx+17,sy+17,0xffeeeeee);g.fill(sx,sy,sx+16,sy+16,0xffa3a7aa);
        }
    }
    private final class SilverButton extends net.minecraft.client.gui.components.Button {
        SilverButton(int x,int y,int width,int height){super(x,y,width,height,modeText(),b->menu.setBlacklist(!menu.blacklist),DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY();g.fill(x,y,x+width,y+height,0xff7d858d);
            g.fill(x+1,y+1,x+width-1,y+height-1,isHoveredOrFocused()?0xffe2e7eb:0xffc6ccd2);
            g.fill(x+1,y+1,x+width-1,y+2,0xfff1f3f5);g.fill(x+1,y+height-2,x+width-1,y+height-1,0xff9ba3ab);
            if(isFocused())g.renderOutline(x-1,y-1,width+2,height+2,0xff527d8d);
            g.drawString(font,getMessage(),x+(width-font.width(getMessage()))/2,y+(height-font.lineHeight)/2,0xff343c44,false);
        }
    }
}
