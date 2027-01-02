package org.ae2ts.ae2ts.request;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.ae2ts.ae2ts.client.AeGuiTheme;
import org.ae2ts.ae2ts.mixin.SlotPositionAccessor;
import org.ae2ts.ae2ts.terminal.TerminalFlowDisplay;

public final class NetworkRequestScreen extends AEBaseScreen<NetworkRequestMenu> {
    private static final int VISIBLE=6, LIST_Y=42, PITCH=18;
    private final EditBox[] amounts=new EditBox[64];
    private final Button[] operations=new Button[64],toggles=new Button[64];
    private final String[] syncedTargets=new String[64];
    private final boolean[] dirty=new boolean[64],wasFocused=new boolean[64];
    private final int[] pending=new int[64];
    private boolean syncing;
    private final Button[] allow=new Button[6],delete=new Button[6];
    private final int[] offset={0,0};
    private Button cacheButton;
    private int dragging=-1,requestedCache=-1;
    public NetworkRequestScreen(NetworkRequestMenu menu,Inventory inv,Component title,ScreenStyle style){super(menu,inv,title,style);}
    private static Component tr(String key,Object... args){return Component.translatable("gui.ae2ts.request."+key,args);}
    @Override protected void init(){
        super.init();
        cacheButton=addRenderableWidget(new SilverButton(leftPos+266,topPos+5,46,16,tr("cache_button"),b->menu.view((menu.cacheView?"0":"1")+":0")));
        for(int i=0;i<64;i++){
            final int index=i;
            amounts[i]=new EditBox(font,0,0,59,14,tr("quantity"));amounts[i].setMaxLength(19);amounts[i].setFilter(s->s.isEmpty()||s.matches("[0-9]{1,19}"));
            amounts[i].setValue(menu.target(i));addRenderableWidget(amounts[i]);
            amounts[i].setResponder(value->{if(!syncing){dirty[index]=true;pending[index]=8;}});
            operations[i]=addRenderableWidget(new SilverButton(0,0,24,16,Component.empty(),b->send(index,(menu.rule(index).ordinal()+1)%3)));
            toggles[i]=addRenderableWidget(new SilverButton(0,0,28,16,Component.empty(),b->{send(index,menu.rule(index).ordinal());menu.toggle(index);}));
        }
        for(int i=0;i<6;i++){
            final int row=i;
            allow[i]=addRenderableWidget(new SilverButton(leftPos+246,topPos+LIST_Y+i*PITCH,24,16,Component.literal("√"),b->menu.cacheAction("allow:"+menu.cacheToken(row)),0xff24803e));
            delete[i]=addRenderableWidget(new SilverButton(leftPos+278,topPos+LIST_Y+i*PITCH,24,16,Component.literal("×"),b->menu.cacheAction("delete:"+menu.cacheToken(row)),0xffbf4242));
        }
        layout();
    }
    private void send(int index,int rule){try{menu.configure(index+":"+rule+":"+Long.parseLong(amounts[index].getValue()));}catch(NumberFormatException ignored){}}
    @Override public void containerTick(){
        super.containerTick();
        for(int i=0;i<64;i++)if(pending[i]>0&&--pending[i]==0)send(i,menu.rule(i).ordinal());
    }
    @Override protected void updateBeforeRender(){super.updateBeforeRender();layout();}
    private void layout(){
        if(cacheButton==null)return;
        cacheButton.setMessage(tr(menu.cacheView?"back":"cache_button"));
        if(requestedCache==menu.cacheOffset)requestedCache=-1;
        for(int i=0;i<64;i++){
            int side=i%2,row=i/2-offset[side],x=leftPos+10+side*154,y=topPos+LIST_Y+row*PITCH;
            boolean visible=!menu.cacheView&&row>=0&&row<VISIBLE;
            amounts[i].visible=visible;operations[i].visible=visible;toggles[i].visible=visible;
            if(!visible)amounts[i].setFocused(false);
            amounts[i].setPosition(x+20,y+1);operations[i].setPosition(x+82,y);toggles[i].setPosition(x+108,y);
            operations[i].setMessage(Component.literal(menu.rule(i).symbol));
            toggles[i].setMessage(Component.literal(menu.enabled(i)?"√":"×"));
            ((SilverButton)toggles[i]).text=menu.enabled(i)?0xff24803e:0xffbf4242;
            if(wasFocused[i]&&!amounts[i].isFocused()&&dirty[i]){send(i,menu.rule(i).ordinal());pending[i]=0;}
            wasFocused[i]=amounts[i].isFocused();
            var value=menu.target(i);
            if(dirty[i]&&value.equals(amounts[i].getValue()))dirty[i]=false;
            if(!dirty[i]&&!java.util.Objects.equals(syncedTargets[i],value)&&!amounts[i].isFocused()){
                syncing=true;amounts[i].setValue(value);syncing=false;syncedTargets[i]=value;
            }
            position(menu.slots.get(i),visible,x-leftPos,y-topPos);
        }
        for(int i=0;i<6;i++){
            boolean visible=menu.cacheView&&!menu.cacheAmount(i).isEmpty();allow[i].visible=visible;delete[i].visible=visible;
            allow[i].active=menu.online;
            position(menu.slots.get(64+i),visible,12,LIST_Y+i*PITCH);
        }
    }
    private static void position(Slot slot,boolean visible,int x,int y){
        ((AppEngSlot)slot).setActive(visible);var p=(SlotPositionAccessor)slot;p.ae2ts$setX(visible?x:-10000);p.ae2ts$setY(visible?y:-10000);
    }
    @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){
        super.drawBG(g,x,y,mx,my,partial);
        if(!menu.cacheView){
            g.fill(x+159,y+25,x+160,y+153,0xff9ca7ad);
            for(int side=0;side<2;side++){g.fill(x+8+side*154,y+25,x+150+side*154,y+39,0xffb1c3c9);bar(g,x+149+side*154,y+42,108,offset[side],26);}
        }else{g.fill(x+8,y+25,x+312,y+39,0xffb1c3c9);bar(g,x+307,y+42,108,menu.cacheOffset,Math.max(0,menu.cacheSize-6));}
        for(var slot:menu.slots){if(!slot.isActive()||slot.container instanceof Inventory)continue;
            g.fill(x+slot.x-1,y+slot.y-1,x+slot.x+17,y+slot.y+17,0xff777d83);
            g.fill(x+slot.x,y+slot.y,x+slot.x+17,y+slot.y+17,0xffeeeeee);
            g.fill(x+slot.x,y+slot.y,x+slot.x+16,y+slot.y+16,0xffa3a7aa);
        }
        AeGuiTheme.inventory(g,menu,x,y);
    }
    private void bar(GuiGraphics g,int x,int y,int height,int value,int max){
        g.fill(x,y,x+5,y+height,0xff939aa1);int thumb=max==0?height:Math.max(12,height*6/(max+6));int top=y+(max==0?0:(height-thumb)*value/max);
        g.fill(x+1,top,x+4,top+thumb,0xffe3e7eb);
    }
    @Override public void drawFG(GuiGraphics g,int x,int y,int mx,int my){
        g.drawString(font,title,8,7,0xff343b43,false);
        if(!menu.cacheView){
            g.drawString(font,tr("input"),12,28,0xff286b72,false);g.drawString(font,tr("output"),166,28,0xff286b72,false);
            for(int side=0;side<2;side++)g.drawString(font,Component.literal((offset[side]+1)+"–"+(offset[side]+6)+" / 32"),side==0?96:250,154,0xff59636a,false);
        }else{
            g.drawString(font,tr("cache_button"),12,28,0xff286b72,false);g.drawString(font,tr("cached_quantity"),80,28,0xff59636a,false);
            for(int i=0;i<6;i++)if(!menu.cacheAmount(i).isEmpty()){
                g.drawString(font,cacheQuantity(i,false),80,LIST_Y+4+i*PITCH,0xff343c44,false);
            }
            if(menu.cacheSize==0)g.drawString(font,tr("empty"),12,60,0xff777b80,false);
        }
        g.drawString(font,tr(menu.online?"online":"offline"),10,166,menu.online?0xff337d88:0xff777b80,false);
        g.drawString(font,tr("cache",TerminalFlowDisplay.quantity(menu.cached),menu.clearSeconds),10,178,0xff59636a,false);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        if(menu.cacheView&&mx>=leftPos+75&&mx<leftPos+240){
            int row=(my-topPos-LIST_Y)/PITCH;
            if(my>=topPos+LIST_Y&&row>=0&&row<6&&!menu.cacheAmount(row).isEmpty()){
                g.renderTooltip(font,Component.literal(cacheQuantity(row,true)),mx,my);
            }
        }
    }
    private String cacheQuantity(int row,boolean full){
        String amount=full?menu.cacheAmount(row):TerminalFlowDisplay.quantity(menu.cacheAmount(row));
        var resource=appeng.api.stacks.GenericStack.fromItemStack(menu.slots.get(64+row).getItem());
        if(resource==null)return amount;
        String unit=resource.what() instanceof appeng.api.stacks.AEFluidKey?"mB":resource.what().getUnitSymbol();
        return amount+(unit==null||unit.isBlank()?"":" "+unit);
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(dy!=0&&y>=topPos+42&&y<topPos+151&&x>=leftPos+8&&x<leftPos+314){scroll(menu.cacheView?2:(x<leftPos+160?0:1),(dy>0?-1:1)*(int)Math.min(32,Math.ceil(Math.abs(dy))));return true;}
        return super.mouseScrolled(x,y,dx,dy);
    }
    private void scroll(int side,int step){
        if(side==2){int current=requestedCache<0?menu.cacheOffset:requestedCache;requestedCache=Math.clamp(current+step,0,Math.max(0,menu.cacheSize-6));menu.view("1:"+requestedCache);}
        else{offset[side]=Math.clamp(offset[side]+step,0,26);layout();}
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button==0&&y>=topPos+42&&y<topPos+150){
            int side=menu.cacheView?(x>=leftPos+306&&x<leftPos+314?2:-1):x>=leftPos+148&&x<leftPos+156?0:x>=leftPos+302&&x<leftPos+310?1:-1;
            if(side>=0){dragging=side;dragBar(y);return true;}
        }return super.mouseClicked(x,y,button);
    }
    private void dragBar(double y){int max=dragging==2?Math.max(0,menu.cacheSize-6):26;int target=Math.clamp((int)Math.round((y-topPos-48)/96*max),0,max);int current=dragging==2?(requestedCache<0?menu.cacheOffset:requestedCache):offset[dragging];scroll(dragging,target-current);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging>=0){dragBar(y);return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){if(dragging>=0){dragging=-1;return true;}return super.mouseReleased(x,y,button);}
    private final class SilverButton extends Button {
        private int text;
        SilverButton(int x,int y,int w,int h,Component label,OnPress press){this(x,y,w,h,label,press,0xff343c44);}
        SilverButton(int x,int y,int w,int h,Component label,OnPress press,int text){super(x,y,w,h,label,press,DEFAULT_NARRATION);this.text=text;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY();g.fill(x,y,x+width,y+height,0xff7d858d);
            g.fill(x+1,y+1,x+width-1,y+height-1,active?(isHoveredOrFocused()?0xffe2e7eb:0xffc6ccd2):0xffafb4b9);
            g.fill(x+1,y+1,x+width-1,y+2,0xfff1f3f5);g.fill(x+1,y+height-2,x+width-1,y+height-1,0xff9ba3ab);
            if(isFocused())g.renderOutline(x-1,y-1,width+2,height+2,0xff527d8d);
            g.drawString(font,getMessage(),x+(width-font.width(getMessage()))/2,y+(height-font.lineHeight)/2,active?text:0xff757b82,false);
        }
    }
}
