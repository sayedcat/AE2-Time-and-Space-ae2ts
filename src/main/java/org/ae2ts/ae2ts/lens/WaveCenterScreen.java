package org.ae2ts.ae2ts.lens;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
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
    private static final Direction[] SIDES = {Direction.UP,Direction.DOWN,Direction.NORTH,Direction.SOUTH,
            Direction.WEST,Direction.EAST};
    private final List<Button> sides = new ArrayList<>(), limits = new ArrayList<>();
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
        sides.clear();
        limits.clear();
        for(int i=0;i<SIDES.length;i++) {
            sideButton(SIDES[i],15+134*(i%2),41+26*(i/2));
        }
        for(int c=0;c<5;c++) {
            button(c,10+46*c,143,44,23,Component.literal(Integer.toString(PrismSpectrum.frequency(c))));
        }
        button(WaveCenterMenu.OFF,240,143,44,23,tr("stop"));
        button(WaveCenterMenu.MINUS,10,187,21,18,Component.literal("-"));
        button(WaveCenterMenu.PLUS,209,187,21,18,Component.literal("+"));
        button(WaveCenterMenu.MAX,235,187,49,18,tr("auto"));
        syncMode();
    }

    private void syncMode() {
        boolean single=menu.single();
        if (single) dragging=-1;
        for (var button : sides) button.visible=button.active=single;
        for (var button : limits) button.visible=button.active=!single;
    }

    private static Component face(Direction face) { return tr("face_"+face.getSerializedName()); }

    private void sideButton(Direction side,int x,int y) {
        sides.add(addRenderableWidget(new Button(leftPos+x,topPos+y,130,23,face(side),
                b -> send(WaveCenterMenu.FACE+side.get3DDataValue()),supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                int x=getX(), y=getY(), band=menu.incidentBand(side), strength=menu.incidentStrength(side);
                boolean selected=menu.inputFace()==side;
                int accent=band<0?MUTED:tint(band);
                g.fill(x,y,x+130,y+23,selected?MINT:isHoveredOrFocused()?MUTED:0xff3d4560);
                g.fill(x+1,y+1,x+129,y+22,selected?0xff254447:isHoveredOrFocused()?0xff3c445d:0xff252c42);
                g.fill(x+5,y+8,x+12,y+15,selected?MINT:MUTED);
                if (!selected) g.fill(x+6,y+9,x+11,y+14,DARK);
                g.drawString(font,getMessage(),x+17,y+7,selected?MINT:0xffe0e6fa,false);
                Component freq=band<0?tr("none"):band==PrismSpectrum.WHITE?tr("white")
                        :Component.literal(Integer.toString(PrismSpectrum.frequency(band)));
                right(g,freq,x+80,y+7,accent);
                g.fill(x+86,y+5,x+87,y+18,0xff515d75);
                String value=Integer.toString(strength);
                if (font.width(value)>36) value=String.format(java.util.Locale.ROOT,"%.1e",(double)strength);
                right(g,Component.literal(value),x+124,y+7,strength>0?0xffffffff:MUTED);
            }
        }));
    }

    private void send(int id) {
        if(minecraft!=null && minecraft.gameMode!=null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);
    }

    private void button(int id,int x,int y,int w,int h,Component label) {
        var control=addRenderableWidget(new Button(leftPos+x,topPos+y,w,h,label,b -> {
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
                    g.fill(x,y,x+w,y+h,selected || isHoveredOrFocused()?INK:AeGuiTheme.SHADOW);
                    int background=band?0xffffffff:DARK;
                    g.fill(x+1,y+1,x+w-1,y+h-1,selected?accent:background);
                    if (selected) g.fill(x+2,y+2,x+w-2,y+h-2,background);
                    if (band) g.fill(x+5,y+4,x+w-5,y+7,accent);
                } else AeGuiTheme.button(g,x,y,w,h,isHoveredOrFocused());
                g.drawString(font,label,x+(w-font.width(label))/2,y+(band?10:(h-8)/2),
                        selected && !band ? 0xfff4f6ff : INK,false);
            }
        });
        if (id>WaveCenterMenu.OFF) limits.add(control);
    }

    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my) {
        AeGuiTheme.panel(g,leftPos,topPos,imageWidth,imageHeight);
        g.fill(leftPos+9,topPos+23,leftPos+285,topPos+121,AeGuiTheme.LIGHT);
        g.fill(leftPos+9,topPos+23,leftPos+284,topPos+120,INK);
        g.fill(leftPos+10,topPos+24,leftPos+283,topPos+119,DARK);
    }

    private void right(GuiGraphics g,Component text,int x,int y,int color) {
        g.drawString(font,text,x-font.width(text),y,color,false);
    }

    @Override protected void renderLabels(GuiGraphics g,int mx,int my) {
        var heading=menu.single()?Component.translatable("block.ae2ts.me_standard_wave_function_generator"):title;
        g.drawString(font,heading,10,9,INK,false);
        var state=tr("state_"+menu.status());
        int stateColor=menu.status()<2?0xff186450:0xff913e3e;
        right(g,state,283,9,stateColor);
        g.fill(272-font.width(state),11,278-font.width(state),16,stateColor);

        if (menu.single()) {
            g.drawString(font,tr("choose"),16,29,MINT,false);
        } else {
            g.drawString(font,tr("signal"),16,29,MUTED,false);
            for(int row=0;row<3;row++) drawChannel(g,row,54+26*row);
        }
        right(g,tr("freq"),214,29,MUTED);
        right(g,tr("strength"),276,29,MUTED);
        g.drawString(font,tr(menu.single()?"convert":"output"),10,129,INK,false);
        var band=menu.color()<0?tr("stop"):tr("color_"+menu.color());
        var value=Component.literal(Integer.toString(menu.emitted()));
        int end=Math.max(150,104+font.width(band)+font.width(value));
        g.fill(91,125,end,140,DARK);
        g.drawString(font,band,96,128,menu.color()<0?MUTED:tint(menu.color()),false);
        right(g,value,end-5,128,0xffffffff);
        if (menu.single()) {
            drawConversion(g);
            return;
        }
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

    private void drawConversion(GuiGraphics g) {
        var side=menu.inputFace();
        right(g,side==null?tr("pick"):face(side).copy().append("  →  ").append(face(side.getOpposite())),283,129,INK);
        g.fill(10,171,284,205,DARK);
        var in=tr("in").copy().append("  "+menu.total());
        var out=tr("out").copy().append("  "+menu.emitted());
        g.drawString(font,in,16,176,MUTED,false);
        right(g,out,278,176,menu.color()<0?MUTED:tint(menu.color()));
        var half=tr("half");
        g.drawString(font,half,147-font.width(half)/2,176,MINT,false);
        g.fill(16,195,127,196,0xff434c68);
        g.fill(167,195,278,196,0xff434c68);
        g.drawString(font,"→",143,190,MINT,false);
        if (side!=null) drawWave(g,16,195,menu.incidentBand(side),menu.total(),7);
        drawWave(g,167,195,menu.color(),menu.emitted(),7);
    }

    private void drawWave(GuiGraphics g,int x,int y,int band,int strength,int height) {
        if (band<0 || strength<=0) return;
        double phase=(System.nanoTime()%4_000_000_000L)*Math.PI/2_000_000_000.0;
        int last=y;
        double amplitude=height*1.0*strength/(strength+5.0);
        for(int i=0;i<=110;i++) {
            double t=i*Math.PI/55;
            double wave=band==PrismSpectrum.WHITE
                    ? (Math.sin(2*t-phase)+Math.sin(3*t-2*phase)+Math.sin(4*t-3*phase))/3
                    : Math.sin(t*PrismSpectrum.frequency(band)/200-phase);
            int py=y-(int)Math.round(wave*amplitude);
            if(i==0) last=py;
            g.fill(x+i,Math.min(py,last),x+i+1,Math.max(py,last)+1,tint(band));
            last=py;
        }
    }

    private void drawChannel(GuiGraphics g,int channel,int y) {
        g.fill(16,y-13,277,y-12,0xff353b55);
        g.drawString(font,tr("input_"+channel),16,y-4,0xffdae1f0,false);
        for(int x=48;x<=158;x+=11) g.fill(x,y-10,x+1,y+11,0xff282e46);
        for(int k=-1;k<=1;k++) g.fill(48,y+7*k,159,y+7*k+1,k==0?0xff434c68:0xff282e46);
        long total=0;
        int dominant=-1, count=0;
        for(int band=0;band<WaveCenterEntity.BANDS;band++) {
            int strength=menu.strength(channel,band);
            if(strength<=0) continue;
            total+=strength;
            dominant=band;
            count++;
            drawWave(g,48,y,band,strength,10);
        }
        var frequency=count==0?tr("none"):count>1?tr("multiple")
                :dominant==PrismSpectrum.WHITE?tr("white"):Component.literal(""+PrismSpectrum.frequency(dominant));
        right(g,frequency,214,y-4,count==1?tint(dominant):MUTED);
        right(g,Component.literal(""+total),276,y-4,total>0?0xffffffff:MUTED);
    }

    private int amount(int percent) { return (int)(((long)menu.total()*percent+50)/100); }
    private int percent(double x) { return Math.clamp(Math.round((x-leftPos-TRACK_X)*100/TRACK_WIDTH),0,100); }

    @Override public boolean mouseClicked(double x,double y,int button) {
        if(!menu.single() && button==0 && x>=leftPos+TRACK_X-4 && x<=leftPos+TRACK_X+TRACK_WIDTH+4
                && Math.abs(y-topPos-TRACK_Y)<=8) {
            dragging=percent(x);
            return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if(!menu.single() && dragging>=0 && button==0) {
            dragging=percent(x);
            return true;
        }
        return super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        if(!menu.single() && dragging>=0 && button==0) {
            send(WaveCenterMenu.SLIDER+percent(x));
            dragging=-1;
            return true;
        }
        return super.mouseReleased(x,y,button);
    }

    @Override public void render(GuiGraphics g,int x,int y,float partial) {
        syncMode();
        super.render(g,x,y,partial);
        int dx=x-leftPos,dy=y-topPos;
        if(dx<9 || dx>=285 || dragging>=0) return;
        if(menu.single()) {
            if (dy>=5 && dy<=22) {
                g.renderTooltip(font,font.split(tr(menu.status()==3?"loop":"check"),190),x,y);
            } else if (dy>=171 && dy<=205) {
                g.renderTooltip(font,font.split(tr("convert_hint"),185),x,y);
            } else {
                for (int i=0;i<sides.size();i++) if (sides.get(i).isHovered()) {
                    var side=SIDES[i];
                    var path=face(side).copy().append("  →  ").append(face(side.getOpposite()));
                    int strength=menu.incidentStrength(side);
                    g.renderComponentTooltip(font,List.of(path,Component.literal(strength+"  ÷  2  →  "+strength/2)
                            .withColor(MINT)),x,y);
                    break;
                }
            }
            return;
        }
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
