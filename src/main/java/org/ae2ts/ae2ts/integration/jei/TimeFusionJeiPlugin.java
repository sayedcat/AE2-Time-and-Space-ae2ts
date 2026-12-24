package org.ae2ts.ae2ts.integration.jei;
import mezz.jei.api.*;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;
@JeiPlugin
public final class TimeFusionJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid(){return ResourceLocation.parse("ae2ts:time_fusion");}
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration){
        if(net.neoforged.fml.ModList.get().isLoaded("draconicevolution"))Loaded.register(registration);
    }
    private static final class Loaded {
        static void register(IGuiHandlerRegistration registration){
            registration.addGuiContainerHandler(com.brandon3055.draconicevolution.client.gui.FusionCraftingCoreGui.Screen.class,
                new mezz.jei.api.gui.handlers.IGuiContainerHandler<com.brandon3055.draconicevolution.client.gui.FusionCraftingCoreGui.Screen>(){
                    @Override public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(com.brandon3055.draconicevolution.client.gui.FusionCraftingCoreGui.Screen screen){
                        // The button now fits inside the native GUI bounds; no outside exclusion is needed.
                        return java.util.List.of();
                    }
                });
        }
    }
}
