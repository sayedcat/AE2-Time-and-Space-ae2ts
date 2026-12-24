package org.ae2ts.ae2ts.crafting.amount;

import appeng.menu.me.crafting.CraftConfirmMenu;
import net.minecraft.resources.ResourceLocation;

public final class TimePlanningSkin {
    public static final int BG=0xfff1f6fb,PANEL=0xffffffff,INK=0xff18334e,MUTED=0xff536d83,LINE=0xffc3d6e5,CELL=0xfff5f9fc,WARNING=0xffa54b28;
    public static void panel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h){g.fill(x,y,x+w,y+h,LINE);g.fill(x+1,y+1,x+w-1,y+h-1,BG);}
    public static void cell(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,boolean missing,boolean selected){
        g.fill(x,y,x+w,y+h,LINE);g.fill(x+1,y+1,x+w-1,y+h-1,missing?0xffeee8ed:CELL);
        for(int i=0;i<3;i++)g.fill(x+3+i*2,y+2,x+4+i*2,y+3,0xffafc3d4);
        if(selected){g.fill(x+2,y+2,x+w-2,y+3,0xff54a6c2);g.fill(x+2,y+h-3,x+w-2,y+h-2,0xff54a6c2);g.fill(x+2,y+2,x+3,y+h-2,0xff54a6c2);g.fill(x+w-3,y+2,x+w-2,y+h-2,0xff54a6c2);}
    }
    public static void label(net.minecraft.client.gui.GuiGraphics g,net.minecraft.network.chat.Component text,int x,int y,int color,float scale,int maxWidth){
        var f=net.minecraft.client.Minecraft.getInstance().font;String value=text.getString();int limit=Math.max(1,(int)(maxWidth/scale));
        if(f.width(value)>limit)value=f.plainSubstrByWidth(value,Math.max(0,limit-f.width("…")))+"…";
        g.pose().pushPose();g.pose().translate(x,y,1);g.pose().scale(scale,scale,1);g.drawString(f,value,0,0,color,false);g.pose().popPose();
    }
    public static void center(net.minecraft.client.gui.GuiGraphics g,net.minecraft.network.chat.Component text,int x,int y,int width,int color,float scale){var f=net.minecraft.client.Minecraft.getInstance().font;float fitted=Math.min(scale,width/(float)Math.max(1,f.width(text)));label(g,text,x+Math.max(0,(width-Math.round(f.width(text)*fitted))/2),y,color,fitted,width);}
    public static void button(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,boolean hovered) {
        g.fill(x,y,x+w,y+h,LINE);g.fill(x+1,y+1,x+w-1,y+h-1,hovered?0xffe1f1f7:PANEL);
    }
    public static void dial(net.minecraft.client.gui.GuiGraphics g,int x,int y,int size){g.blit(ResourceLocation.fromNamespaceAndPath("ae2ts","textures/gui/chronology_dial.png"),x,y,size,size,0,0,256,256,256,256);}
    public static void item(net.minecraft.client.gui.GuiGraphics g,appeng.api.stacks.AEKey key,int x,int y,int size){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size/16f,size/16f,1);appeng.api.client.AEKeyRendering.drawInGui(net.minecraft.client.Minecraft.getInstance(),g,0,0,key);g.pose().popPose();}
    public static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("ae2ts","textures/gui/time_planning.png");
    public static final ResourceLocation WIDE_TEXTURE=ResourceLocation.fromNamespaceAndPath("ae2ts","textures/gui/time_planning_wide.png");
    public static boolean active(CraftConfirmMenu menu) {
        return TimePlanningMenu.active(menu);
    }
    private TimePlanningSkin(){}
}
