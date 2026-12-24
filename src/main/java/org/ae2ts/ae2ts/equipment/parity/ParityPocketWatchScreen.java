package org.ae2ts.ae2ts.equipment.parity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.*;

public final class ParityPocketWatchScreen extends Screen {
    private int left,top,panelWidth,panelHeight,areaPage,refreshTicks;
    private final WatchButton[] toggles=new WatchButton[3],presets=new WatchButton[7];
    private ParityWatchNetwork.Update state;
    private net.minecraft.resources.ResourceLocation dimension;
    private boolean pending,local;
    private CompoundTag areaState=new CompoundTag();
    public ParityPocketWatchScreen(){super(Component.translatable("item.ae2ts.parity_pocket_watch"));}
    public static void open(){Minecraft.getInstance().setScreen(new ParityPocketWatchScreen());}
    private Component text(String key){return Component.translatable("gui.ae2ts.parity_watch."+key);}
    private WatchButton button(int x,int y,int w,Component label,Button.OnPress press){return addRenderableWidget(new WatchButton(left+x,top+y,w,22,label,press));}
    @Override protected void init(){
        panelWidth=Math.min(520,width-12);panelHeight=Math.min(326,height-12);
        left=(width-panelWidth)/2;top=(height-panelHeight)/2;
        rebuild();
        if(minecraft.level!=null){dimension=minecraft.level.dimension().location();request();}
    }
    private void rebuild(){
        clearWidgets();java.util.Arrays.fill(toggles,null);java.util.Arrays.fill(presets,null);
        button(panelWidth-28,3,26,Component.literal("×"),b->onClose());
        button(panelWidth-128,3,96,text(local?"world_page":"local_page"),b->{local=!local;rebuild();});
        if(local)buildLocal();else buildWorld();
        updateButtons();
    }
    private void buildWorld(){
        String[] keys={"daylight","entities","weather"};
        for(int i=0;i<3;i++){final int control=i;toggles[i]=button(12,42+i*30,Math.min(220,panelWidth-24),text(keys[i]),b->{if(state!=null)send(control,(control==0?state.daylight():control==1?state.entities():state.weather())?0:1);});}
        String[] labels={"4-","2-","↶","2x","4x","8x","16x"};int w=Math.min(42,(panelWidth-32)/7);
        for(int i=0;i<labels.length;i++){final int value=i;presets[i]=button(12+i*(w+1),153,w,Component.literal(labels[i]),b->send(3,value));}
    }
    private void buildLocal(){
        int mode=areaState.getInt("Mode");
        var modeButton=button(12,36,panelWidth-24,text(mode==0?"target_mode":"area_mode"),b->send(5,1-mode));
        modeButton.setTooltip(Tooltip.create(text(mode==0?"target_hint":"area_hint")));
        int w=Math.min(64,(panelWidth-32)/5);
        for(int i=0;i<5;i++){final int choice=i;var b=button(12+i*(w+2),76,w,Component.literal(ParityWatchAreas.RANDOM_RATES[i]+"×"),v->send(4,choice));b.selected=areaState.getInt("RandomPreset")==i;}
        var list=areaState.getList("Areas",Tag.TAG_COMPOUND);
        int rows=Math.max(1,(panelHeight-146)/48);int pages=Math.max(1,(list.size()+rows-1)/rows);areaPage=Math.clamp(areaPage,0,pages-1);
        for(int row=0;row<rows;row++){
            int index=areaPage*rows+row;if(index>=list.size())break;
            var a=ParityWatchAreas.Area.read(list.getCompound(index));int y=113+row*48;
            var name=button(12,y,panelWidth-62,Component.translatable("gui.ae2ts.parity_watch."+(a.target()?"target_name":"area_name"),a.id()),v->{});name.active=false;
            name.setTooltip(Tooltip.create(Component.literal(a.dimension()+" "+a.min().toShortString()+" → "+a.max().toShortString())));
            button(panelWidth-44,y,30,Component.literal("×"),v->send(7,a.id()));
            button(12,y+23,panelWidth-24,Component.translatable("gui.ae2ts.parity_watch."+(a.target()?"target_rate":"area_rate"),a.rate()),v->send(6,a.id()));
        }
        if(pages>1){button(panelWidth-92,panelHeight-27,36,Component.literal("<"),v->{areaPage--;rebuild();});button(panelWidth-50,panelHeight-27,36,Component.literal(">"),v->{areaPage++;rebuild();});}
    }
    public void receiveAreas(CompoundTag tag){if(!areaState.equals(tag)){areaState=tag;if(local)rebuild();}}
    public void receive(ParityWatchNetwork.Update update){if(dimension!=null&&!dimension.equals(update.dimension()))return;state=update;pending=false;updateButtons();}
    private void updateButtons(){
        for(var child:children())if(child instanceof WatchButton button)button.active=button.getY()<top+30||state!=null&&!pending;
        for(int i=0;i<presets.length;i++)if(presets[i]!=null)presets[i].selected=state!=null&&state.preset()==i;
        if(state!=null&&!local){boolean[] values={state.daylight(),state.entities(),state.weather()};String[] keys={"daylight","entities","weather"};for(int i=0;i<3;i++)if(toggles[i]!=null)toggles[i].setMessage(text(keys[i]).copy().append(": ").append(text(values[i]?"running":"paused")));}
    }
    private void request(){net.neoforged.neoforge.network.PacketDistributor.sendToServer(new ParityWatchNetwork.Request(dimension,-1,0,0));}
    private void send(int control,int value){if(state==null||pending)return;pending=true;updateButtons();net.neoforged.neoforge.network.PacketDistributor.sendToServer(new ParityWatchNetwork.Request(dimension,control,value,state.revision()));}
    @Override public void tick(){super.tick();if(minecraft.player==null||minecraft.level==null||!minecraft.level.dimension().location().equals(dimension)||!minecraft.player.getMainHandItem().is(Item.ModItem.PARITY_POCKET_WATCH.get())&&!minecraft.player.getOffhandItem().is(Item.ModItem.PARITY_POCKET_WATCH.get())){onClose();return;}if(++refreshTicks>=20){refreshTicks=0;request();}}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int mouseX,int mouseY,float partial){
        super.renderBackground(g,mouseX,mouseY,partial);g.fill(left,top,left+panelWidth,top+panelHeight,0xffd6dbe2);g.fill(left+1,top+1,left+panelWidth-1,top+28,0xff263a4b);
        g.drawString(font,title,left+12,top+10,0xfff2f8ff,false);
        if(local){g.drawString(font,text("random_rate"),left+12,top+63,0xff243a4a,false);if(areaState.getList("Areas",Tag.TAG_COMPOUND).isEmpty())g.drawWordWrap(font,text("area_hint"),left+12,top+116,panelWidth-24,0xff243a4a);}
        else g.drawString(font,text("game_tick_rate"),left+12,top+137,0xff243a4a,false);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(local&&y>=top+110){areaPage+=vertical>0?-1:1;rebuild();return true;}return super.mouseScrolled(x,y,horizontal,vertical);}
    private static final class WatchButton extends Button {
        private boolean selected;
        WatchButton(int x,int y,int w,int h,Component text,OnPress onPress){super(x,y,w,h,text,onPress,DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){int x=getX(),y=getY();g.fill(x,y,x+width,y+height,selected?0xffa8c7d3:active&&isHoveredOrFocused()?0xffcbdce7:0xffbecdd8);g.drawCenteredString(Minecraft.getInstance().font,getMessage(),x+width/2,y+(height-8)/2,0xff286b86);}
    }
}
