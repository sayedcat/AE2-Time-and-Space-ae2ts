package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.widgets.AETextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=MEStorageScreen.class,remap=false)
public interface TerminalPartitionToolbarAccessor {
    @Accessor("searchField") AETextField ae2ts$searchField();
}
