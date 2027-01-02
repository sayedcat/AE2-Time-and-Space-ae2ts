package org.ae2ts.ae2ts.neural;

@mezz.jei.api.JeiPlugin
public final class SympatheticJeiPlugin implements mezz.jei.api.IModPlugin {
    public net.minecraft.resources.ResourceLocation getPluginUid(){return net.minecraft.resources.ResourceLocation.parse("ae2ts:sympathetic_graph");}
    @Override public void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration registration){
        registration.addGuiScreenHandler(SympatheticScreen.class,screen->new mezz.jei.api.gui.handlers.IGuiProperties(){
            public Class<? extends net.minecraft.client.gui.screens.Screen> screenClass(){return screen.getClass();}
            public int guiLeft(){return 0;}public int guiTop(){return 0;}
            public int guiXSize(){return screenWidth();}public int guiYSize(){return screenHeight();}
            // JEI also asks before Screen.init, when the screen itself still reports 0 x 0.
            public int screenWidth(){return screen.width>0?screen.width:net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledWidth();}
            public int screenHeight(){return screen.height>0?screen.height:net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScaledHeight();}
        });
    }
}
