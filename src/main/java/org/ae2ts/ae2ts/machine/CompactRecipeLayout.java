package org.ae2ts.ae2ts.machine;

import java.util.Locale;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class CompactRecipeLayout {
    public static int top(int count,int columns){return 8+Math.max(0,(4-(count+columns-1)/columns)*9);}
    public static IDrawable count(long amount){return new Count(shortCount(amount));}
    public static void timeCost(GuiGraphics g,long milliBuckets,int width,int y){
        if(milliBuckets<=0)return;
        var font=Minecraft.getInstance().font;
        String amount=java.math.BigDecimal.valueOf(milliBuckets,3).stripTrailingZeros().toPlainString();
        var text=net.minecraft.network.chat.Component.translatable("substance.ae2ts.time").append(": "+amount+" B");
        g.drawString(font,text,(width-font.width(text))/2,y,0x555555,false);
    }
    private static String shortCount(long n){
        if(n<1000)return Long.toString(n);
        double unit=n>=1_000_000_000?1_000_000_000.:n>=1_000_000?1_000_000.:1000.;
        String suffix=n>=1_000_000_000?"G":n>=1_000_000?"M":"k";
        double value=n/unit;
        return (value>=10||value==Math.floor(value)?String.format(Locale.ROOT,"%.0f",value):String.format(Locale.ROOT,"%.1f",value))+suffix;
    }
    private record Count(String text) implements IDrawable {
        public int getWidth(){return 16;}
        public int getHeight(){return 16;}
        public void draw(GuiGraphics g,int x,int y){
            var font=Minecraft.getInstance().font;
            float scale=Math.min(.75f,16f/Math.max(1,font.width(text)));
            // JEI already raises slot overlays above the item. An extra 200 here
            // puts the count in front of its later tooltip background.
            g.pose().pushPose();g.pose().translate(x+16,y+16,0);g.pose().scale(scale,scale,1);
            g.drawString(font,text,-font.width(text),-8,0xFFFFFFFF,true);g.pose().popPose();
        }
    }
    private CompactRecipeLayout(){}
}
