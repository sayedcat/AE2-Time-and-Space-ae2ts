package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.api.storage.cells.StorageCell;
import appeng.me.storage.DelegatingMEInventory;
import appeng.me.storage.NetworkStorage;
import org.ae2ts.ae2ts.terminal.TerminalFlowLinks;
import org.ae2ts.ae2ts.terminal.TerminalFlowTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DelegatingMEInventory.class, remap = false)
public abstract class TerminalFlowDelegateMixin implements TerminalFlowLinks.Bridge {
    @Shadow private MEStorage delegate;
    @Unique private NetworkStorage ae2ts$network;

    @Override public NetworkStorage ae2ts$flowNetwork() { return ae2ts$network; }

    @Override public void ae2ts$setFlowNetwork(NetworkStorage network) {
        if (ae2ts$network == network) return;
        if (ae2ts$network != null) TerminalFlowLinks.connect(this, delegate, null);
        ae2ts$network = network;
        if (network != null) TerminalFlowLinks.connect(this, delegate, network);
    }

    @Inject(method = "setDelegate", at = @At("HEAD"))
    private void ae2ts$changeTarget(MEStorage next, CallbackInfo ci) {
        if (ae2ts$network != null && next != null && next != delegate) {
            TerminalFlowLinks.connect(this, delegate, null);
            TerminalFlowLinks.connect(this, next, ae2ts$network);
        }
    }

    // A drive or chest can also be operated directly, bypassing NetworkStorage.
    @Inject(method = "insert", at = @At("RETURN"))
    private void ae2ts$directInput(AEKey key, long amount, Actionable mode, IActionSource source, CallbackInfoReturnable<Long> cir) {
        if (mode == Actionable.MODULATE && ae2ts$network != null && delegate instanceof StorageCell && !TerminalFlowLinks.busy(ae2ts$network))
            TerminalFlowTracker.record(ae2ts$network, key, cir.getReturnValue(), mode, source, true);
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void ae2ts$directOutput(AEKey key, long amount, Actionable mode, IActionSource source, CallbackInfoReturnable<Long> cir) {
        if (mode == Actionable.MODULATE && ae2ts$network != null && delegate instanceof StorageCell && !TerminalFlowLinks.busy(ae2ts$network))
            TerminalFlowTracker.record(ae2ts$network, key, cir.getReturnValue(), mode, source, false);
    }
}
