package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.me.crafting.AbstractTableRenderer;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AbstractTableRenderer.class,remap=false)
public abstract class TimePlanningTableLayoutMixin {
    @Shadow @Final protected AEBaseScreen<?> screen;
    @Shadow @Final @Mutable private int rows;
    private boolean ae2ts$wide(){return screen instanceof CraftConfirmScreen confirm
            &&TimePlanningSkin.active(confirm.getMenu())&&screen.getXSize()==262;}
    @Inject(method="render",at=@At("HEAD"))
    private void ae2ts$rows(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,java.util.List<?> entries,int scroll,CallbackInfo ci) {
        // Only AE's original table belongs to this compatibility adjustment.
        // Addon tables may have their own dynamic row count.
        if(((Object)this).getClass()==appeng.client.gui.me.crafting.CraftConfirmTableRenderer.class)rows=ae2ts$wide()?6:5;
    }
    @ModifyConstant(method="render",constant=@Constant(intValue=68))
    private int ae2ts$cellWidth(int original){return ae2ts$wide()?76:original;}
    @ModifyConstant(method="render",constant=@Constant(intValue=67))
    private int ae2ts$cellInner(int original){return ae2ts$wide()?75:original;}
}
