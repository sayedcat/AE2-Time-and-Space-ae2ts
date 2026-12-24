package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.client.gui.style.*;
import net.minecraft.client.Minecraft;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ScreenStyle.class,remap=false)
public abstract class TimePlanningPaletteMixin {
    private static final Color ae2ts$blue=new Color(31,66,113,255);
    @Inject(method="getColor",at=@At("HEAD"),cancellable=true)
    private void ae2ts$text(PaletteColor name,CallbackInfoReturnable<Color> cir) {
        if(name==PaletteColor.DEFAULT_TEXT_COLOR&&Minecraft.getInstance().screen instanceof CraftConfirmScreen screen
                &&screen.getStyle()==(Object)this&&TimePlanningSkin.active(screen.getMenu()))cir.setReturnValue(ae2ts$blue);
    }
}
