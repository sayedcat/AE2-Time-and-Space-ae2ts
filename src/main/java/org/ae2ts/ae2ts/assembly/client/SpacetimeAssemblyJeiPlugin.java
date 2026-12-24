package org.ae2ts.ae2ts.assembly.client;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class SpacetimeAssemblyJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:spacetime_assembly_gui"); }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(SpacetimeAssemblyScreen.class,
                new mezz.jei.api.gui.handlers.IGuiContainerHandler<SpacetimeAssemblyScreen>() {
                    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(SpacetimeAssemblyScreen screen) {
                        return screen.extraGuiAreas();
                    }
                });
    }
}
