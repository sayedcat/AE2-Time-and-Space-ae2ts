package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
import org.ae2ts.ae2ts.terminal.TerminalFlowTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=NetworkStorage.class,remap=false)
public abstract class TerminalFlowStorageMixin {
    @Inject(method="insert",at=@At("RETURN"))
    private void input(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir){
        TerminalFlowTracker.record((NetworkStorage)(Object)this,key,cir.getReturnValue(),mode,source,true);
    }
    @Inject(method="extract",at=@At("RETURN"))
    private void output(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir){
        TerminalFlowTracker.record((NetworkStorage)(Object)this,key,cir.getReturnValue(),mode,source,false);
    }
}
