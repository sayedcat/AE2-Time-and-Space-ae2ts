package org.ae2ts.ae2ts.client;

import net.minecraft.client.gui.GuiGraphics;

public final class AeGuiTheme {
    public static final int PANEL=0xffcbccd4, SLOT=0xffadb0c4, INSET=0xff9a9fb4;
    public static final int EDGE=0xff413f54, SHADOW=0xff878fa5, LIGHT=0xfff2f2f2;
    public static final int TEXT=0xff413f54;
    public static void panel(GuiGraphics g,int x,int y,int w,int h){
        g.fill(x,y,x+w,y+h,EDGE);
        g.fill(x+1,y+1,x+w-1,y+h-1,LIGHT);
        g.fill(x+2,y+2,x+w-2,y+h-2,PANEL);
        g.fill(x+w-2,y+2,x+w-1,y+h-1,SHADOW);
        g.fill(x+2,y+h-2,x+w-1,y+h-1,SHADOW);
    }
    public static void slot(GuiGraphics g,int x,int y){
        g.fill(x-1,y-1,x+17,y+17,LIGHT);
        g.fill(x,y,x+16,y+16,SLOT);
        g.fill(x,y,x+16,y+1,INSET);
    }
    public static void inventory(GuiGraphics g,net.minecraft.world.inventory.AbstractContainerMenu menu,int left,int top){
        var rows=new java.util.TreeMap<Integer,java.util.List<net.minecraft.world.inventory.Slot>>();
        for(var slot:menu.slots)if(slot.container instanceof net.minecraft.world.entity.player.Inventory)
            rows.computeIfAbsent(slot.y,k->new java.util.ArrayList<>()).add(slot);
        var ys=new java.util.ArrayList<>(rows.keySet());
        for(int start=0;start<ys.size();){
            int end=start;
            while(end+1<ys.size()&&ys.get(end+1)-ys.get(end)<=20)end++;
            int minX=Integer.MAX_VALUE,maxX=Integer.MIN_VALUE;
            for(int i=start;i<=end;i++)for(var slot:rows.get(ys.get(i))){minX=Math.min(minX,slot.x);maxX=Math.max(maxX,slot.x);}
            int x=left+minX,y=top+ys.get(start),bottom=top+ys.get(end)+16;
            g.fill(x-1,y-1,left+maxX+17,bottom+1,LIGHT);
            g.fill(x,y,left+maxX+16,bottom,PANEL);
            for(int i=start;i<=end;i++)for(var slot:rows.get(ys.get(i))){
                int sx=left+slot.x,sy=top+slot.y;
                g.fill(sx,sy,sx+16,sy+16,SLOT);g.fill(sx,sy,sx+16,sy+1,INSET);
            }
            start=end+1;
        }
    }

    public static void button(GuiGraphics g,int x,int y,int w,int h,boolean hover){
        g.fill(x,y,x+w,y+h,EDGE);
        g.fill(x+1,y+1,x+w-1,y+h-1,LIGHT);
        g.fill(x+2,y+2,x+w-2,y+h-2,hover?SLOT:INSET);
        g.fill(x+w-2,y+2,x+w-1,y+h-1,SHADOW);
        g.fill(x+2,y+h-2,x+w-1,y+h-1,SHADOW);
    }
    private AeGuiTheme(){}
}
