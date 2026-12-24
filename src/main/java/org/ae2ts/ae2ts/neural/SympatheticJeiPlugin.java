package org.ae2ts.ae2ts.neural;

@mezz.jei.api.JeiPlugin
public final class SympatheticJeiPlugin implements mezz.jei.api.IModPlugin {
    public net.minecraft.resources.ResourceLocation getPluginUid(){return net.minecraft.resources.ResourceLocation.parse("ae2ts:sympathetic_graph");}
    @Override public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration){
        registration.addGuiScreenHandler(SympatheticScreen.class,screen->new mezz.jei.api.gui.handlers.IGuiProperties(){
            public Class<? extends net.minecraft.client.gui.screens.Screen> screenClass(){return screen.getClass();}
            public int guiLeft(){return 0;}public int guiTop(){return 0;}public int guiXSize(){return screen.width;}public int guiYSize(){return screen.height;}
            public int screenWidth(){return screen.width;}public int screenHeight(){return screen.height;}
        });
    }
}
