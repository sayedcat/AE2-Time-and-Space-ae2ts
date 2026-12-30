package org.ae2ts.ae2ts.lens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.client.AeGuiTheme;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class WaveCenterScreen extends AbstractContainerScreen<WaveCenterMenu> {
    private static final int INK=AeGuiTheme.TEXT, DARK=0xff191d30, MINT=0xff79efca, MUTED=0xffa2acc6;
    private static final int TRACK_X=39, TRACK_WIDTH=162, TRACK_Y=196;
    private int dragging=-1;

    @SubscribeEvent public static void register(RegisterMenuScreensEvent event) {
        event.register(LensRegistration.WAVE_MENU.get(),WaveCenterScreen::new);
    }

    public WaveCenterScreen(WaveCenterMenu menu, Inventory inv, Component title) {
        super(menu,inv,title);
        imageWidth=294;
        imageHeight=214;
    }

    private static Component tr(String key) { return Component.translatable("gui.ae2ts.wave."+key); }
    private static int tint(int band) { return 0xff000000 | PrismSpectrum.COLORS[band]; }

    @Override protected void init() {
        super.init();
        dragging=-1;
        for(int c=0;c<5;c++) {
            button(c,10+46*c,143,44,23,Component.literal(Integer.toString(PrismSpectrum.frequency(c))));
        }
        button(WaveCenterMenu.OFF,240,143,44,23,tr("stop"));
        button(WaveCenterMenu.MINUS,10,187,21,18,Component.literal("-"));
        button(WaveCenterMenu.PLUS,209,187,21,18,Component.literal("+"));
        button(WaveCenterMenu.MAX,235,187,49,18,tr("auto"));
    }

    private void send(int id) {
        if(minecraft!=null && minecraft.gameMode!=null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);
    }

    private void button(int id,int x,int y,int w,int h,Component label) {
        addRenderableWidget(new Button(leftPos+x,topPos+y,w,h,label,b -> {
            boolean step = id==WaveCenterMenu.MINUS || id==WaveCenterMenu.PLUS;
            send(step && hasShiftDown() ? id+2 : id);
        },supplier->supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                boolean band = id<5;
                boolean selected = band ? menu.color()==id
                        : id==WaveCenterMenu.MAX ? menu.limit()==WaveCenterEntity.AUTO
                        : id==WaveCenterMenu.OFF && menu.color()<0;
                int x=getX(), y=getY();
                if (band || selected) {
                    int accent=band?tint(id):id==WaveCenterMenu.MAX?MINT:0xfff4bb8d;
                    g.fill(x,y,x+w,y+h,selected?INK:AeGuiTheme.SHADOW);
                    g.fill(x+1,y+1,x+w-1,y+h-1,selected?accent:isHoveredOrFocused()?0xff515875:0xff333950);
                    if (selected) g.fill(x+2,y+2,x+w-2,y+h-2,DARK);
                    if (band) g.fill(x+5,y+4,x+w-5,y+7,accent);
                } else AeGuiTheme.button(g,x,y,w,h,isHoveredOrFocused());
                g.drawString(font,label,x+(w-font.width(label))/2,y+(band?10:(h-8)/2),
                        selected || band ? 0xfff4f6ff : INK,false);
            }
        });
    }

    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my) {
        AeGuiTheme.panel(g,leftPos,topPos,imageWidth,imageHeight);
    }

    private void right(GuiGraphics g,Component text,int x,int y,int color) {
        g.drawString(font,text,x-font.width(text),y,color,false);
    }

    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        g.drawString(font,title,10,9,INK,false);
        var state=tr("state_"+menu.status());
        int stateColor=menu.status()==1?0xff186450:0xff913e3e;
        right(g,state,283,9,stateColor);
        g.fill(272-font.width(state),11,278-font.width(state),16,stateColor);

        g.fill(9,23,285,121,AeGuiTheme.LIGHT);
        g.fill(9,23,284,120,INK);
        g.fill(10,24,283,119,DARK);
        g.drawString(font,tr("signal"),16,29,MUTED,false);
        right(g,tr("freq"),214,29,MUTED);
        right(g,tr("strength"),276,29,MUTED);
        for(int row=0;row<3;row++) drawChannel(g,row,54+26*row);

        g.drawString(font,tr("output"),10,129,INK,false);
        var band=menu.color()<0?tr("stop"):tr("color_"+menu.color());
        var value=Component.literal(Integer.toString(menu.emitted()));
        int end=Math.max(150,104+font.width(band)+font.width(value));
        g.fill(91,125,end,140,DARK);
        g.drawString(font,band,96,128,menu.color()<0?MUTED:tint(menu.color()),false);
        right(g,value,end-5,128,0xffffffff);
        right(g,tr("total").copy().append("  "+menu.total()),283,129,INK);
        g.drawString(font,tr("limit"),10,174,INK,false);
        int n=dragging>=0?amount(dragging):Math.min(menu.limit(),menu.total());
        String shown=dragging<0 && menu.limit()==WaveCenterEntity.AUTO
                ? tr("auto").getString() : Integer.toString(dragging<0?menu.limit():n);
        right(g,Component.literal(shown+"   /   "+menu.total()),283,174,INK);
        int x=TRACK_X + (dragging>=0 ? dragging*TRACK_WIDTH/100 : menu.total()==0 ? 0
                : (int)Math.round((double)n*TRACK_WIDTH/menu.total()));
        g.fill(TRACK_X-2,TRACK_Y-3,TRACK_X+TRACK_WIDTH+3,TRACK_Y+3,INK);
        g.fill(TRACK_X,TRACK_Y-1,x,TRACK_Y+1,menu.color()<0?MINT:tint(menu.color()));
        g.fill(x-3,TRACK_Y-6,x+4,TRACK_Y+6,INK);
        g.fill(x-2,TRACK_Y-5,x+3,TRACK_Y+5,AeGuiTheme.LIGHT);
    }

    private void drawChannel(GuiGraphics g,int channel,int y) {
        g.fill(16,y-13,277,y-12,0xff353b55);
        g.drawString(font,tr("input_"+channel),16,y-4,0xffdae1f0,false);
        for(int x=48;x<=158;x+=11) g.fill(x,y-10,x+1,y+11,0xff282e46);
        for(int k=-1;k<=1;k++) g.fill(48,y+7*k,159,y+7*k+1,k==0?0xff434c68:0xff282e46);
        long total=0;
        int dominant=-1, count=0;
        double phase=(System.nanoTime()%4_000_000_000L)*Math.PI/2_000_000_000.0;
        for(int band=0;band<WaveCenterEntity.BANDS;band++) {
            int strength=menu.strength(channel,band);
            if(strength<=0) continue;
            total+=strength;
            dominant=band;
            count++;
            int last=y;
            double amplitude=10.0*strength/(strength+5.0);
            for(int i=0;i<=110;i++) {
                double t=i*Math.PI/55;
                double wave=band==PrismSpectrum.WHITE
                        ? (Math.sin(2*t-phase)+Math.sin(3*t-2*phase)+Math.sin(4*t-3*phase))/3
                        : Math.sin(t*PrismSpectrum.frequency(band)/200-phase);
                int py=y-(int)Math.round(wave*amplitude);
                if(i==0) last=py;
                g.fill(48+i,Math.min(py,last),49+i,Math.max(py,last)+1,tint(band));
                last=py;
            }
        }
        var frequency=count==0?tr("none"):count>1?tr("multiple")
                :dominant==PrismSpectrum.WHITE?tr("white"):Component.literal(""+PrismSpectrum.frequency(dominant));
        right(g,frequency,214,y-4,count==1?tint(dominant):MUTED);
        right(g,Component.literal(""+total),276,y-4,total>0?0xffffffff:MUTED);
    }

    private int amount(int percent) { return (int)(((long)menu.total()*percent+50)/100); }
    private int percent(double x) { return Math.clamp(Math.round((x-leftPos-TRACK_X)*100/TRACK_WIDTH),0,100); }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button==0 && x>=leftPos+TRACK_X-4 && x<=leftPos+TRACK_X+TRACK_WIDTH+4
                && Math.abs(y-topPos-TRACK_Y)<=8) {
            dragging=percent(x);
            return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if(dragging>=0 && button==0) {
            dragging=percent(x);
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        if(dragging>=0 && button==0) {
            send(WaveCenterMenu.SLIDER+percent(x));
            dragging=-1;
            return true;
        }
        return super.mouseReleased(x,y,button);
    }

    @Override public void render(GuiGraphics g,int x,int y,float partial) {
        super.render(g,x,y,partial);
        int dx=x-leftPos,dy=y-topPos;
        if(dx<9 || dx>=285 || dragging>=0) return;
        if(dx>=161 && dy>=41 && dy<119) {
            int channel=(dy-41)/26;
            List<Component> lines=new ArrayList<>();
            lines.add(tr("input_"+channel).copy().append(" · ").append(tr("details")));
            for(int band=0;band<WaveCenterEntity.BANDS;band++) {
                int n=menu.strength(channel,band);
                if(n<=0) continue;
                String name=band==PrismSpectrum.WHITE?tr("white").getString()
                        :tr("color_"+band).getString()+"  "+PrismSpectrum.frequency(band)+" ×10¹⁵ kHz";
                lines.add(Component.literal(name+"   "+n).withColor(PrismSpectrum.COLORS[band]));
            }
            if(lines.size()==1) lines.add(tr("none"));
            if(menu.strength(channel,PrismSpectrum.WHITE)>0) lines.add(tr("white_hint"));
            g.renderComponentTooltip(font,lines,x,y);
        } else if(dy>=5 && dy<=22 && menu.status()!=1) {
            g.renderTooltip(font,font.split(tr(menu.status()==2?"loop":"check"),190),x,y);
        } else if(dy>=187 && dy<=205) {
            g.renderTooltip(font,font.split(tr(dx>=235?"max_hint":"limit_hint"),180),x,y);
        }
    }
}
