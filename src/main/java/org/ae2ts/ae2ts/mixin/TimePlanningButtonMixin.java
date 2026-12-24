package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import appeng.client.gui.widgets.AE2Button;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AE2Button.class,remap=false)
public abstract class TimePlanningButtonMixin extends AbstractWidget {
    protected TimePlanningButtonMixin(int x,int y,int w,int h,Component text){super(x,y,w,h,text);}
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void ae2ts$timeButton(GuiGraphics graphics,int mx,int my,float partial,CallbackInfo ci) {
        if(!(Minecraft.getInstance().screen instanceof CraftConfirmScreen screen)||!TimePlanningSkin.active(screen.getMenu()))return;
        int x=getX(),y=getY(),w=getWidth(),h=getHeight();
        boolean start=y-screen.getGuiTop()>screen.getYSize()-35&&x-screen.getGuiLeft()>screen.getXSize()/2;
        TimePlanningSkin.button(graphics,x,y,w,h,active&&isHoveredOrFocused());
        if(start)graphics.fill(x+1,y+1,x+w-1,y+h-1,active?TimePlanningSkin.INK:0xff9aabba);
        // AE's text renderer has no heavy Minecraft button shadow and retains
        // clipping/scrolling for long CPU names.
        TimePlanningSkin.center(graphics,getMessage(),x+4,y+(h-8)/2,w-8,start?0xffffffff:active?TimePlanningSkin.INK:TimePlanningSkin.MUTED,.9f);
        if(!start&&y-screen.getGuiTop()<screen.getYSize()-35)TimePlanningSkin.label(graphics,Component.literal("⌄"),x+w-12,y+8,TimePlanningSkin.MUTED,.8f,8);
        ci.cancel();
    }
}
