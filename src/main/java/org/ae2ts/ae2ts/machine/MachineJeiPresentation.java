package org.ae2ts.ae2ts.machine;

import java.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** One native recipe page; every compatible tier appears in JEI's catalyst rail. */
public final class MachineJeiPresentation {
    public static ItemStack icon(int tier){return switch(tier){
        case 1->org.ae2ts.ae2ts.injector.TimeInjectorRegistration.ITEM.toStack();
        case 2->org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.ITEM.toStack();
        case 3->org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.ITEM.toStack();
        case 4->org.ae2ts.ae2ts.block.SpacetimeFactoryNucleusRegistration.ITEM.toStack();
        default->org.ae2ts.ae2ts.block.GeometricDeconstructionCubeRegistration.ITEM.toStack();};}
    public static String energy(double fe){return java.math.BigDecimal.valueOf(fe).stripTrailingZeros().toPlainString()+" FE";}
    public static void draw(GuiGraphics g,int tier,int ticks,double fe,long time,int width){
        var font=Minecraft.getInstance().font;
        g.drawString(font,energy(fe),3,75,0x555555,false);
        CompactRecipeLayout.timeCost(g,time,width,86);
    }
    private MachineJeiPresentation(){}
}
