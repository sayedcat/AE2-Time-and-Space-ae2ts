package org.ae2ts.ae2ts.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.ae2ts.ae2ts.terminal.TerminalPartitionClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** JEI's native cursor and tooltips must remain above the modal partition panel. */
@Pseudo
@Mixin(targets="mezz.jei.gui.events.GuiEventHandler",remap=false)
public abstract class TerminalPartitionJeiRenderMixin {
    @WrapMethod(method="drawForScreenForeground")
    private void ae2ts$aboveEditor(Screen screen,GuiGraphics graphics,int x,int y,Operation<Void> original){
        if(!TerminalPartitionClient.active(screen)){original.call(screen,graphics,x,y);return;}
        graphics.pose().pushPose();
        try{
            graphics.pose().translate(0,0,1000);
            original.call(screen,graphics,x,y);
        }finally{graphics.pose().popPose();}
    }
}
