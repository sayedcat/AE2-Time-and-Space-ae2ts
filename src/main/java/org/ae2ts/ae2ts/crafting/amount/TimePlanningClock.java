package org.ae2ts.ae2ts.crafting.amount;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class TimePlanningClock {
    private static final ResourceLocation DIAL=ResourceLocation.fromNamespaceAndPath("ae2ts","textures/gui/time_planning_clock.png");
    private static final long STARTED=System.nanoTime();
    private TimePlanningClock() {}

    public static void render(GuiGraphics g,int x,int y) {
        g.blit(DIAL,x,y,18,18,0,0,288,288,288,288);
        // Monotonic decorative time: a visible 24-second sweep, independent of
        // server tick rate, planning progress and system-clock adjustments.
        double seconds=((System.nanoTime()-STARTED)%864_000_000_000L)/1_000_000_000.0;
        g.pose().pushPose();g.pose().translate(x+9,y+9,2);
        hand(g,(float)(seconds*360/864-45),3.5f,.7f,0xff214e87);
        hand(g,(float)(seconds*360/144+30),5.3f,.5f,0xff397fc1);
        hand(g,(float)(seconds*15),6.2f,.3f,0xff388fc5);
        g.pose().pushPose();g.pose().scale(.25f,.25f,1);
        g.fill(-3,-3,3,3,0xff285d98);g.fill(-1,-1,1,1,0xfff4fbff);
        g.pose().popPose();g.pose().popPose();
    }
    private static void hand(GuiGraphics g,float degrees,float length,float thickness,int color) {
        g.pose().pushPose();g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        g.pose().scale(thickness/2,length/24,1);g.fill(-1,-24,1,3,color);
        g.pose().popPose();
    }
}
