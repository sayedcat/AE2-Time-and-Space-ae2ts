package org.ae2ts.ae2ts.integration.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceScreen;

@JeiPlugin
public final class VectorInterfaceJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.parse("ae2ts:vector_interface"); }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(appeng.client.gui.me.crafting.CraftConfirmScreen.class,new IGuiContainerHandler<appeng.client.gui.me.crafting.CraftConfirmScreen>() {
            @Override public java.util.List<Rect2i> getGuiExtraAreas(appeng.client.gui.me.crafting.CraftConfirmScreen screen){return screen.getExclusionZones();}
        });
        registration.addGuiContainerHandler(TimeTechInterfaceScreen.class, new IGuiContainerHandler<TimeTechInterfaceScreen>() {
            @Override public java.util.List<Rect2i> getGuiExtraAreas(TimeTechInterfaceScreen screen) {
                return screen.getExclusionZones();
            }
        });
    }
}
