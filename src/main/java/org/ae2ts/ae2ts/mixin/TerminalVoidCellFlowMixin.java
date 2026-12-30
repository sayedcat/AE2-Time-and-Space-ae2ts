package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import org.ae2ts.ae2ts.terminal.TerminalFlowLinks;
import org.ae2ts.ae2ts.terminal.TerminalFlowTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.glodblock.github.extendedae.common.inventory.VoidCellInventory", remap = false)
public abstract class TerminalVoidCellFlowMixin implements TerminalFlowLinks.Mounted {
    @Unique private NetworkStorage ae2ts$network;

    @Override public void ae2ts$setFlowNetwork(NetworkStorage network) { ae2ts$network = network; }

    // ExtendedAE credits the converted product directly to the cell, without a network insert.
    @WrapOperation(method = "fillOutput", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/objects/Object2LongMap;put(Ljava/lang/Object;J)J"), require = 0)
    private long ae2ts$generated(Object2LongMap<Object> amounts, Object key, long count, Operation<Long> original) {
        long previous = original.call(amounts, key, count);
        if (ae2ts$network != null && key instanceof AEKey output && count > previous && previous >= 0)
            TerminalFlowTracker.generated(ae2ts$network, output, count - previous);
        return previous;
    }
}
