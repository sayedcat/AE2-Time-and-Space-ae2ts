package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.widgets.OpenGuideButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=IconButton.class,remap=false)
public abstract class TimePlanningGuideMixin extends AbstractWidget {
    protected TimePlanningGuideMixin(int x,int y,int w,int h,Component title){super(x,y,w,h,title);}
    @Inject(method="renderWidget",at=@At("HEAD"),cancellable=true)
    private void ae2ts$blueGuide(net.minecraft.client.gui.GuiGraphics graphics,int mx,int my,float partial,CallbackInfo ci) {
        if(!((Object)this instanceof OpenGuideButton)||!(Minecraft.getInstance().screen instanceof CraftConfirmScreen screen)
                ||!TimePlanningSkin.active(screen.getMenu()))return;
        graphics.pose().pushPose();graphics.pose().translate(0,0,20);
        TimePlanningSkin.button(graphics,getX(),getY(),getWidth(),getHeight(),isHoveredOrFocused());
        var font=Minecraft.getInstance().font;
        graphics.drawString(font,"?",getX()+(getWidth()-font.width("?"))/2,getY()+(getHeight()-9)/2,0xff214e87,false);
        graphics.pose().popPose();
        ci.cancel();
    }
}
