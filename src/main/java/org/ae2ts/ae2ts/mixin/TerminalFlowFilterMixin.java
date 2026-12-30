package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.AEKey;
import appeng.me.storage.MEInventoryHandler;
import org.ae2ts.ae2ts.terminal.TerminalFlowLinks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = MEInventoryHandler.class, remap = false)
public abstract class TerminalFlowFilterMixin implements TerminalFlowLinks.Filter {
    @Shadow private boolean filterAvailableContents;
    @Shadow protected abstract boolean canExtract(AEKey key);

    @Override public boolean ae2ts$shows(AEKey key) {
        // Mirror MEInventoryHandler.getAvailableStacks without enumerating the subnet.
        return !filterAvailableContents || canExtract(key);
    }
}
