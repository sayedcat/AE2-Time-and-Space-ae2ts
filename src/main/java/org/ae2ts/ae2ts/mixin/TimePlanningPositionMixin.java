package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AEBaseScreen.class,remap=false)
public abstract class TimePlanningPositionMixin<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected TimePlanningPositionMixin(T menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Inject(method="init",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;init()V",shift=At.Shift.AFTER))
    private void ae2ts$leftAlign(CallbackInfo ci) {
        if((Object)this instanceof CraftConfirmScreen screen&&TimePlanningSkin.active(screen.getMenu())) {
            leftPos=Math.max(24,leftPos-Math.min(16,Math.max(0,(width-imageWidth)/6)));
        }
    }
}
