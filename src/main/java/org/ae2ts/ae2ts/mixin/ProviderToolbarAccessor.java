package org.ae2ts.ae2ts.mixin;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.widgets.VerticalButtonBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=AEBaseScreen.class,remap=false)
public interface ProviderToolbarAccessor {
    @Accessor("verticalToolbar") VerticalButtonBar ae2ts$providerToolbar();
}
