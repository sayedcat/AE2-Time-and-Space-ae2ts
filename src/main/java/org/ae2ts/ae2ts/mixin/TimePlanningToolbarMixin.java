package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.widgets.VerticalButtonBar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=VerticalButtonBar.class,remap=false)
public abstract class TimePlanningToolbarMixin {
    @Shadow private Rect2i bounds;
    @Inject(method="drawBackgroundLayer",at=@At("HEAD"),cancellable=true)
    private void ae2ts$blueFrame(net.minecraft.client.gui.GuiGraphics g,Rect2i origin,appeng.client.Point mouse,CallbackInfo ci) {
        if(!(Minecraft.getInstance().screen instanceof CraftConfirmScreen screen)||!TimePlanningSkin.active(screen.getMenu()))return;
        g.pose().pushPose();g.pose().translate(0,0,1);
        int x=origin.getX()+bounds.getX()-2,y=origin.getY()+bounds.getY()-1;
        int width=bounds.getWidth()+1,height=bounds.getHeight()+4;
        TimePlanningSkin.button(g,x,y,width,height,false);
        g.pose().popPose();ci.cancel();
    }
}
