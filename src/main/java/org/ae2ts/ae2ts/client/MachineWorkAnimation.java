package org.ae2ts.ae2ts.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class MachineWorkAnimation {
    private static final ResourceLocation INJECTOR=ResourceLocation.parse("ae2ts:textures/gui/time_injector.png");
    private MachineWorkAnimation() {}
    public static void clock(GuiGraphics graphics,int x,int y,int stage) {
        graphics.blit(INJECTOR,x,y,176,Math.clamp(stage,0,6)*32,32,32,256,256);
    }
    public static void probe(GuiGraphics graphics,int x,int y,float progress,boolean hasTask) {
        progress=Math.clamp(progress,0,1);
        graphics.fill(x,y+22,x+29,y+25,0xFF85869B);
        graphics.fill(x+4,y+25,x+25,y+27,0xFFF2F2F8);
        int head=hasTask ? 4+(int)(20*progress) : 14;
        graphics.fill(x+head-2,y+2,x+head+3,y+8,0xFF77798F);
        graphics.fill(x+head,y+8,x+head+1,y+20,0xFF999CAF);
        int litBottom=2+(int)(18*progress);
        if(litBottom>2)graphics.fill(x+head-2,y+2,x+head+3,y+Math.min(8,litBottom),0xFFE5F7FF);
        if(litBottom>8)graphics.fill(x+head,y+8,x+head+1,y+litBottom,0xFFB9E5F7);
    }
}
