package org.ae2ts.ae2ts.client;

import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.gui.GuiGraphics;

public final class RecipeWorkIndicator implements IDrawable {
    private final ITickTimer timer;
    public RecipeWorkIndicator(IGuiHelper helper) {
        timer=helper.createTickTimer(80,80,false);
    }
    @Override public int getWidth(){return 29;}
    @Override public int getHeight(){return 27;}
    @Override public void draw(GuiGraphics graphics,int x,int y){
        MachineWorkAnimation.probe(graphics,x,y,timer.getValue()/80f,true);
    }
}
