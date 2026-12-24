package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import org.ae2ts.ae2ts.terminal.GroupedTerminalScreen;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;
import appeng.client.gui.me.common.MEStorageScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Do not pass a triangle's mouse-up to a child that has just moved under it. */
@Mixin(value=AEBaseScreen.class,remap=false)
public abstract class TerminalGroupReleaseMixin {
    // Keep real render coordinates for JEI's foreground/highlight and drag renderer.
    // Only the covered container slots must stop responding to hover.
    @Inject(method="isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noCoveredSlot(Slot slot,double x,double y,CallbackInfoReturnable<Boolean> cir){
        if(TerminalPartitionClient.active(this))cir.setReturnValue(false);
    }
    @Inject(method="renderTooltips",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noCoveredTooltips(GuiGraphics graphics,int x,int y,CallbackInfo ci){
        if(TerminalPartitionClient.active(this)||(Object)this instanceof MEStorageScreen<?> screen&&TerminalPartitionClient.titleAt(screen,x,y))ci.cancel();
    }
    @Inject(method="renderSlotHighlight",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noTitleHighlight(GuiGraphics graphics,Slot slot,int x,int y,float partial,CallbackInfo ci){
        if(TerminalPartitionClient.active(this)||(Object)this instanceof MEStorageScreen<?> screen&&TerminalPartitionClient.titleAt(screen,screen.getGuiLeft()+slot.x+1,screen.getGuiTop()+slot.y+1))ci.cancel();
    }
    @Inject(method="getStackUnderMouse",at=@At("HEAD"),cancellable=true)
    private void ae2ts$noCoveredIngredient(double x,double y,CallbackInfoReturnable<appeng.client.gui.StackWithBounds> cir){
        if(TerminalPartitionClient.active(this)||(Object)this instanceof MEStorageScreen<?> screen&&TerminalPartitionClient.titleAt(screen,x,y))cir.setReturnValue(null);
    }
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void ae2ts$consumeRelease(double x,double y,int button,CallbackInfoReturnable<Boolean> cir) {
        if(this instanceof GroupedTerminalScreen screen&&screen.ae2ts$consumeGroupRelease())cir.setReturnValue(true);
    }
}

