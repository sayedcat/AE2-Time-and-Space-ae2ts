package org.ae2ts.ae2ts.crafting.amount;

import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.api.stacks.AEKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

public final class PlanningPatternClient {
    public static final int WIDTH=520,HEIGHT=490;
    private static final Map<CraftConfirmScreen,State> STATES=new WeakHashMap<>();
    private static final class State {AEKey key;int revision;int selected=-1;PlanningPatterns.View view;final Map<Integer,AEKey> icons=new HashMap<>();}
    public record Layout(int x,int y,float scale) {
        public double localX(double x){return (x-this.x)/scale;}
        public double localY(double y){return (y-this.y)/scale;}
        public Rect2i bounds(){return new Rect2i(x,y,(int)Math.ceil(WIDTH*scale),(int)Math.ceil(HEIGHT*scale));}
    }
    private PlanningPatternClient() {}
    public static void receiveCreateResult(PlanningPatternNetwork.CreateResult result){
        if(Minecraft.getInstance().screen instanceof CycleGraphScreen graph&&graph.getMenu().containerId==result.menu())graph.creationResult(result.key(),result.message());
    }
    public static boolean open(CraftConfirmScreen screen){
        if(!TimePlanningMenu.active(screen.getMenu())){STATES.remove(screen);return false;}
        var s=STATES.get(screen);return s!=null&&s.key!=null;
    }
    public static Layout layout(CraftConfirmScreen screen) {
        float scale=Math.min(1f,Math.min((screen.width-48)/(float)WIDTH,(screen.height-16)/(float)HEIGHT));
        int x=Math.max(4,(screen.width-(int)(WIDTH*scale))/2);
        int y=Math.max(4,(screen.height-(int)(HEIGHT*scale))/2);
        return new Layout(x,y,scale);
    }
    public static void receive(PlanningPatternNetwork.Response response) {
        var current=Minecraft.getInstance().screen;
        CraftConfirmScreen screen=current instanceof CraftConfirmScreen confirm?confirm:current instanceof CycleGraphScreen graph?graph.getParent():null;
        if(screen==null||screen.getMenu().containerId!=response.menu())return;
        if(!TimePlanningMenu.active(screen.getMenu())){STATES.remove(screen);return;}
        var state=STATES.get(screen);if(state==null||state.revision!=response.view().revision()||!Objects.equals(state.key,response.view().key()))return;
        state.view=response.view();((PlanningPatternMenu)screen.getMenu()).ae2ts$patternView(response.view());
        state.icons.clear();
        for(var entries:List.of(response.view().outputs(),response.view().inputs()))for(var entry:entries){
            var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(entry.stack(),Minecraft.getInstance().level);
            if(pattern!=null&&!pattern.getOutputs().isEmpty())state.icons.put(entry.handle(),pattern.getPrimaryOutput().what());
        }
    }
    public static PlanningPatterns.View view(CraftConfirmScreen screen){var s=STATES.get(screen);return s==null?null:s.view;}
    public static void select(CraftConfirmScreen screen,AEKey key) {
        if(!TimePlanningMenu.active(screen.getMenu())){STATES.remove(screen);return;}
        var state=STATES.computeIfAbsent(screen,k->new State());state.key=key;state.revision++;state.view=null;state.selected=-1;
        PacketDistributor.sendToServer(new PlanningPatternNetwork.Request(screen.getMenu().containerId,state.revision,0,key,0,false));
        screen.resize(Minecraft.getInstance(),screen.width,screen.height);
    }
    private static void send(CraftConfirmScreen screen,int action,int value,boolean input) {
        if(!open(screen))return;
        var state=STATES.get(screen);PacketDistributor.sendToServer(new PlanningPatternNetwork.Request(screen.getMenu().containerId,state.revision,action,null,value,input));
    }
    public static void page(CraftConfirmScreen screen,int direction){
        var v=view(screen);if(v==null)return;
        for(boolean input:new boolean[]{false,true}){
            int current=input?v.inputPage():v.outputPage(),count=input?v.inputCount():v.outputCount();
            int next=Math.clamp(current+direction,0,Math.max(0,(count-1)/PlanningPatterns.PAGE_SIZE));
            if(next!=current)send(screen,1,next,input);
        }
    }
    public static boolean click(CraftConfirmScreen screen,double mx,double my,int button) {
        return click(screen,mx,my,button,net.minecraft.client.gui.screens.Screen.hasShiftDown());
    }
    public static boolean click(CraftConfirmScreen screen,double mx,double my,int button,boolean shift) {
        if(!open(screen))return false;var l=layout(screen);double x=l.localX(mx),y=l.localY(my);
        if(x<0||x>=WIDTH||y<0||y>=HEIGHT)return false;
        if(button!=0&&button!=1)return true;
        if(button==0&&x>=WIDTH-44&&x<WIDTH-14&&y>=14&&y<38){select(screen,null);return true;}
        if(button==0&&x>=64&&x<154&&y>=82&&y<108){
            var keys=screen.getMenu().getPlan()==null?List.<AEKey>of():screen.getMenu().getPlan().getEntries().stream().map(e->e.getWhat()).toList();
            if(!keys.isEmpty())select(screen,keys.get((keys.indexOf(STATES.get(screen).key)+1)%keys.size()));return true;
        }
        var v=STATES.get(screen).view;if(v==null)return true;
        for(int section=0;section<2;section++) {
            boolean input=section==1;int top=input?310:152;
            var entries=input?v.inputs():v.outputs();
            if(y>=top&&y<top+96&&x>=12&&x<508) {
                int col=(int)(x-12)/124,row=(int)(y-top)/48,index=row*4+col;
                if(button==0&&col<4&&index<entries.size()){
                    if(shift)send(screen,2,entries.get(index).handle(),true);
                    else STATES.get(screen).selected=entries.get(index).handle();
                }
            }
            if(button==0&&y>=top+102&&y<top+122) {
                int page=input?v.inputPage():v.outputPage(),count=input?v.inputCount():v.outputCount();
                if(x>=416&&x<436&&page>0)send(screen,1,page-1,input);
                if(x>=488&&x<508&&(page+1)*PlanningPatterns.PAGE_SIZE<count)send(screen,1,page+1,input);
            }
        }
        return true;
    }
    public static boolean scroll(CraftConfirmScreen screen,double mx,double my,double delta) {
        if(!open(screen))return false;var l=layout(screen);double x=l.localX(mx),y=l.localY(my);
        if(x<0||x>=WIDTH||y<0||y>=HEIGHT)return false;
        var v=STATES.get(screen).view;if(v!=null){boolean input=y>=280;int page=input?v.inputPage():v.outputPage(),count=input?v.inputCount():v.outputCount();
            send(screen,1,Math.clamp(page+(delta>0?-1:1),0,Math.max(0,(count-1)/PlanningPatterns.PAGE_SIZE)),input);}
        return true;
    }
    public static void render(CraftConfirmScreen screen,GuiGraphics g,int mx,int my) {
        if(!open(screen))return;var state=STATES.get(screen);var l=layout(screen);var font=Minecraft.getInstance().font;
        g.fill(0,0,screen.width,screen.height,0x88081018);
        g.pose().pushPose();g.pose().translate(l.x,l.y,400);g.pose().scale(l.scale,l.scale,1);
        TimePlanningSkin.panel(g,0,0,WIDTH,HEIGHT);
        g.fill(0,50,WIDTH,51,TimePlanningSkin.LINE);
        TimePlanningSkin.label(g,Component.literal("▤"),16,18,TimePlanningSkin.INK,1.1f,14);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.patterns"),34,14,TimePlanningSkin.INK,1.35f,280);
        TimePlanningSkin.label(g,Component.literal("CHRONOLOGY / ").append(Component.translatable("gui.ae2ts.chronology.subtitle")),34,32,TimePlanningSkin.MUTED,.85f,280);
        TimePlanningSkin.button(g,WIDTH-44,14,30,24,false);TimePlanningSkin.center(g,Component.literal("×"),WIDTH-44,21,30,TimePlanningSkin.INK,1);
        TimePlanningSkin.dial(g,16,68,40);TimePlanningSkin.item(g,state.key,24,76,24);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.current"),64,69,TimePlanningSkin.MUTED,.85f,140);
        TimePlanningSkin.button(g,64,82,90,26,false);TimePlanningSkin.label(g,state.key.getDisplayName(),74,90,TimePlanningSkin.INK,.9f,63);TimePlanningSkin.label(g,Component.literal("⌄"),142,89,TimePlanningSkin.INK,.8f,8);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.online"),WIDTH-142,85,TimePlanningSkin.MUTED,.85f,126);
        var v=state.view;
        text(g,"gui.ae2ts.patterns.produces",12,124);text(g,"gui.ae2ts.patterns.uses",12,282);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.produces"),12,138,TimePlanningSkin.MUTED,.85f,250);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.uses"),12,296,TimePlanningSkin.MUTED,.85f,250);
        PlanningPatterns.Entry selected=null;
        for(int section=0;section<2;section++) {
            boolean input=section==1;int top=input?310:152;
            var entries=v==null?List.<PlanningPatterns.Entry>of():input?v.inputs():v.outputs();
            for(int i=0;i<8;i++){
                int x=12+(i%4)*124,y=top+(i/4)*48;
                TimePlanningSkin.cell(g,x,y,124,48,false,i<entries.size()&&state.selected==entries.get(i).handle());
                if(i<entries.size()){
                    var entry=entries.get(i);var icon=state.icons.get(entry.handle());
                    if(state.selected==entry.handle())selected=entry;
                    if(icon!=null){TimePlanningSkin.item(g,icon,x+94,y+13,22);
                        int tw=Math.min(80,Math.round(font.width(icon.getDisplayName())*.85f));TimePlanningSkin.label(g,icon.getDisplayName(),x+86-tw,y+20,TimePlanningSkin.INK,.85f,80);}
                    else g.renderItem(entry.stack(),x+96,y+16);
                }
            }
            int page=v==null?0:input?v.inputPage():v.outputPage(),count=v==null?0:input?v.inputCount():v.outputCount();
            int py=top+102;TimePlanningSkin.button(g,416,py,20,20,false);TimePlanningSkin.button(g,488,py,20,20,false);
            g.drawString(font,"‹",423,py+5,page>0?TimePlanningSkin.INK:0xff9db0c0,false);g.drawString(font,"›",495,py+5,(page+1)*8<count?TimePlanningSkin.INK:0xff9db0c0,false);
            String pages=(page+1)+" / "+Math.max(1,(count+7)/8);TimePlanningSkin.center(g,Component.literal(pages),439,py+6,46,TimePlanningSkin.MUTED,.85f);
            TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.pattern_count",count),WIDTH-80,top-28,TimePlanningSkin.INK,.95f,68);
        }
        g.fill(1,443,WIDTH-1,HEIGHT-1,TimePlanningSkin.PANEL);g.fill(0,443,WIDTH,444,TimePlanningSkin.LINE);
        if(selected!=null)TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.patterns.source",selected.provider()),12,454,TimePlanningSkin.MUTED,.85f,496);
        else if(v==null||v.scanning()||v.changed())TimePlanningSkin.label(g,Component.translatable(v==null||v.scanning()?"gui.ae2ts.patterns.reading":"gui.ae2ts.patterns.updated"),12,454,TimePlanningSkin.MUTED,.85f,496);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.patterns.shift"),12,474,TimePlanningSkin.MUTED,.85f,496);
        g.pose().popPose();
        var carried=screen.getMenu().getCarried();
        if(!carried.isEmpty()) {g.pose().pushPose();g.pose().translate(0,0,500);g.renderItem(carried,mx-8,my-8);g.renderItemDecorations(font,carried,mx-8,my-8);g.pose().popPose();}
    }
    private static void text(GuiGraphics g,String key,int x,int y){g.drawString(Minecraft.getInstance().font,Component.translatable(key),x,y,TimePlanningSkin.INK,false);}
}
