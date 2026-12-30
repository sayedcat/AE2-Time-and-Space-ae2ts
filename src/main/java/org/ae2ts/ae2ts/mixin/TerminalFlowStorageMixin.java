package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import org.ae2ts.ae2ts.terminal.TerminalFlowLinks;
import org.ae2ts.ae2ts.terminal.TerminalFlowTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=NetworkStorage.class,remap=false)
public abstract class TerminalFlowStorageMixin implements TerminalFlowLinks.Network {
    @Shadow private boolean mountsInUse;
    @Override public boolean ae2ts$usingMounts(){return mountsInUse;}

    @Inject(method="mount",at=@At("RETURN"))
    private void ae2ts$mount(int priority,MEStorage inventory,CallbackInfo ci){
        // AE2 queues mount changes during transfers and calls mount/unmount again when applied.
        if(!mountsInUse && inventory instanceof TerminalFlowLinks.Mounted mounted)
            mounted.ae2ts$setFlowNetwork((NetworkStorage)(Object)this);
    }
    @Inject(method="unmount",at=@At("RETURN"))
    private void ae2ts$unmount(MEStorage inventory,CallbackInfo ci){
        if(!mountsInUse && inventory instanceof TerminalFlowLinks.Mounted mounted)
            mounted.ae2ts$setFlowNetwork(null);
    }
    @Inject(method="insert",at=@At("RETURN"))
    private void input(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir){
        TerminalFlowTracker.record((NetworkStorage)(Object)this,key,cir.getReturnValue(),mode,source,true);
    }
    @Inject(method="extract",at=@At("RETURN"))
    private void output(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir){
        TerminalFlowTracker.record((NetworkStorage)(Object)this,key,cir.getReturnValue(),mode,source,false);
    }
}
