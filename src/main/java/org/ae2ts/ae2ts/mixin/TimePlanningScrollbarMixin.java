package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.widgets.Scrollbar;
import net.minecraft.client.Minecraft;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=Scrollbar.class,remap=false)
public abstract class TimePlanningScrollbarMixin {
    @Shadow private int displayX;
    @Shadow private int displayY;
    @Shadow private boolean visible;
    @Shadow @Final private Scrollbar.Style style;
    @Shadow private int maxScroll;
    @Shadow protected abstract int getHandleYOffset();
    @Inject(method="drawForegroundLayer",at=@At("HEAD"),cancellable=true)
    private void ae2ts$blueHandle(net.minecraft.client.gui.GuiGraphics graphics,net.minecraft.client.renderer.Rect2i bounds,appeng.client.Point mouse,CallbackInfo ci) {
        if(!(Minecraft.getInstance().screen instanceof CraftConfirmScreen screen)||!TimePlanningSkin.active(screen.getMenu()))return;
        if(visible&&maxScroll>0)TimePlanningSkin.button(graphics,displayX,displayY+getHandleYOffset(),style.handleWidth(),style.handleHeight(),false);
        ci.cancel();
    }
}
