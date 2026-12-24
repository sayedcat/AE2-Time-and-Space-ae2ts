package org.ae2ts.ae2ts.mixin;
import dev.ftb.mods.ftblibrary.ui.Panel;
import dev.ftb.mods.ftblibrary.ui.input.MouseButton;
import org.ae2ts.ae2ts.genesis.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo @Mixin(targets="dev.ftb.mods.ftbchunks.client.gui.WaypointEditorScreen$RowPanel",remap=false)
public abstract class GenesisFtbWaypointRowMixin {
    @Inject(method="addWidgets",at=@At("HEAD"),cancellable=true)
    private void widgets(CallbackInfo ci){if(GenesisFtbWaypoints.addRow((Panel)(Object)this))ci.cancel();}
    @Inject(method="alignWidgets",at=@At("HEAD"),cancellable=true)
    private void align(CallbackInfo ci){if(GenesisFtbWaypoints.alignRow((Panel)(Object)this))ci.cancel();}
    @Inject(method={"mousePressed","mouseDoubleClicked"},at=@At("HEAD"),cancellable=true)
    private void travel(MouseButton button,CallbackInfoReturnable<Boolean> ci){
        var point=GenesisFtbWaypoints.rowPoint(this);
        if(point!=null&&((Panel)(Object)this).isMouseOver()){
            if(button.isLeft())GenesisClient.returnTo(point.source);
            ci.setReturnValue(true);
        }
    }
}
