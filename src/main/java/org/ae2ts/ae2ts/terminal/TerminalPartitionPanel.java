package org.ae2ts.ae2ts.terminal;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.Repo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public final class TerminalPartitionPanel extends Screen {
    public static final int W=288,H=304;
    private static final int MEMBER_COLS=14,MEMBER_COUNT=84,ZONE_COUNT=8;
    private final MEStorageScreen<?> parent;
    private final TerminalPartitions preferences;
    private final Runnable refresh;
    private EditBox name;
    private String selected,lastClicked;
    private long lastClick;
    private boolean inside;
    private int memberPage,zonePage;
    private int left,top;
    private float scale;
    private long memberRevision=-1;
    private String memberZone;
    private List<String> memberCache=List.of();
    private ItemStack ghost=ItemStack.EMPTY;
    private boolean ghostDrag;
    public boolean open;
    public TerminalPartitionPanel(MEStorageScreen<?> parent,Repo repo,Runnable refresh){super(tr("title"));this.parent=parent;this.refresh=refresh;this.preferences=((GroupedTerminalRepo)repo).ae2ts$partitions();}
    private static Component tr(String key,Object...args){return Component.translatable("gui.ae2ts.partitions."+key,args);}
    public void show(){open=true;inside=false;lastClicked=null;clearGhost();init(Minecraft.getInstance(),parent.width,parent.height);}
    @Override public void onClose(){open=false;clearGhost();TerminalPartitionClient.closed(this);refresh.run();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics graphics,int mouseX,int mouseY,float partial){}
    @Override protected void init(){
        int side=Math.min(100,width/5);
        scale=Math.max(.1f,Math.min(.95f,Math.min((width-side*2f-12)/W,(height-24f)/H)));
        left=Math.max(0,(width-Math.round(W*scale))/2);top=Math.max(0,(height-Math.round(H*scale))/2);
        if(preferences.find(selected)==null){selected=null;inside=false;}
        controls();
    }
    private void controls(){
        clearWidgets();name=null;
        button("×",W-25,8,16,b->onClose());
        if(inside){
            button(tr("back"),W-78,8,48,b->back());
            button("‹",W-65,195,24,b->memberPage=Math.max(0,memberPage-1));
            button("›",W-37,195,24,b->memberPage=Math.min(memberPages()-1,memberPage+1));
        }else{
            name=new EditBox(font,12,215,264,16,tr("name"));name.setMaxLength(48);name.setHint(tr("name"));addRenderableWidget(name);
            button("+",12,237,44,b->{var id=preferences.create(name.getValue());if(id!=null){selected=id;zonePage=(preferences.zones().size()-1)/ZONE_COUNT;name.setValue("");changed();}});
            button(tr("rename"),61,237,63,b->{preferences.rename(selected,name.getValue());changed();});
            button(tr("delete"),129,237,63,b->{preferences.remove(selected);selected=null;name.setValue("");clampPages();changed();});
            button("↑",197,237,37,b->{preferences.move(selected,-1);followSelection();changed();});
            button("↓",239,237,37,b->{preferences.move(selected,1);followSelection();changed();});
            button("‹",204,193,32,b->zonePage=Math.max(0,zonePage-1));
            button("›",244,193,32,b->zonePage=Math.min(zonePages()-1,zonePage+1));
        }
    }
    private void button(String label,int x,int y,int width,Button.OnPress press){button(Component.literal(label),x,y,width,press);}
    private void button(Component label,int x,int y,int width,Button.OnPress press){addRenderableWidget(new SilverButton(label,x,y,width,press));}
    private final class SilverButton extends Button {
        SilverButton(Component text,int x,int y,int width,OnPress press){super(x,y,width,16,text,press,DEFAULT_NARRATION);}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            int x=getX(),y=getY();g.fill(x,y,x+width,y+height,0xff7d858d);
            g.fill(x+1,y+1,x+width-1,y+height-1,active?(isHoveredOrFocused()?0xffe2e7eb:0xffc6ccd2):0xffafb4b9);
            g.fill(x+1,y+1,x+width-1,y+2,0xfff1f3f5);g.fill(x+1,y+height-2,x+width-1,y+height-1,0xff9ba3ab);
            if(isFocused())g.renderOutline(x-1,y-1,width+2,height+2,0xff527d8d);
            g.drawString(font,getMessage(),x+(width-font.width(getMessage()))/2,y+(height-font.lineHeight)/2,active?0xff343c44:0xff757b82,false);
        }
    }
    private void changed(){clampPages();refresh.run();}
    private void followSelection(){var z=preferences.find(selected);if(z!=null)zonePage=preferences.zones().indexOf(z)/ZONE_COUNT;}
    private int zonePages(){return Math.max(1,(preferences.zones().size()+ZONE_COUNT-1)/ZONE_COUNT);}
    private int memberPages(){return Math.max(1,(members().size()+MEMBER_COUNT-1)/MEMBER_COUNT);}
    private void clampPages(){zonePage=Math.clamp(zonePage,0,zonePages()-1);memberPage=Math.clamp(memberPage,0,memberPages()-1);}
    private List<String> members(){
        if(memberRevision!=preferences.revision()||!Objects.equals(memberZone,selected)){
            var zone=preferences.find(selected);memberCache=zone==null?List.of():List.copyOf(zone.items);
            memberZone=selected;memberRevision=preferences.revision();
        }
        return memberCache;
    }
    private void enter(){if(preferences.find(selected)==null)return;inside=true;memberPage=0;lastClicked=null;controls();}
    private void clearGhost(){ghost=ItemStack.EMPTY;ghostDrag=false;}
    private void back(){inside=false;lastClicked=null;clearGhost();controls();}
    public boolean inside(){return inside;}
    public Rect2i bounds(){return new Rect2i(left,top,Math.round(W*scale),Math.round(H*scale));}
    private Rect2i area(int x,int y,int w,int h){return new Rect2i(left+Math.round(x*scale),top+Math.round(y*scale),Math.round(w*scale),Math.round(h*scale));}
    public Rect2i favoriteDrop(){return area(11,41,18,18);}
    public void acceptFavorite(ItemStack stack){
        if(!inside||preferences.find(selected)==null||stack.isEmpty())return;
        preferences.favorite(stack);preferences.assign(TerminalPartitions.itemId(stack.getItem()),selected);changed();
    }
    public String selected(){return inside?selected:null;}
    public double localX(double x){return (x-left)/scale;}
    public double localY(double y){return (y-top)/scale;}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        clampPages();double x=localX(mx),y=localY(my);
        g.pose().pushPose();g.pose().translate(0,0,400);
        g.fill(left-3,top-3,left+Math.round(W*scale)+3,top+Math.round(H*scale)+3,0xb0101520);
        g.pose().translate(left,top,0);g.pose().scale(scale,scale,1);
        g.fill(0,0,W,H,0xffbec3ce);g.fill(1,1,W-1,H-1,0xffe2e5eb);g.fill(4,4,W-4,H-4,0xffc6cad5);
        var zone=preferences.find(selected);
        g.drawString(font,inside&&zone!=null?font.plainSubstrByWidth(zone.name,W-100):title.getString(),12,12,0xff343b50,false);
        if(inside){
            label(g,"favorite_once",12,29);slot(g,12,42,ItemStack.EMPTY);
            g.drawString(font,font.plainSubstrByWidth(tr("drop_once").getString(),W-54),39,46,0xff57627a,false);
            label(g,"members",12,67);
            var items=members();
            for(int i=0;i<MEMBER_COUNT;i++){
                int at=memberPage*MEMBER_COUNT+i,xx=12+i%MEMBER_COLS*18,yy=82+i/MEMBER_COLS*18;
                slot(g,xx,yy,at<items.size()?TerminalPartitions.icon(items.get(at)):ItemStack.EMPTY);
                if(at<items.size()){
                    g.pose().pushPose();g.pose().translate(0,0,210);
                    g.fill(xx+11,yy,xx+17,yy+6,0xff657488);g.fill(xx+12,yy+2,xx+16,yy+3,0xffe4edf3);
                    g.pose().popPose();
                }
            }
            g.drawString(font,(memberPage+1)+" / "+memberPages(),12,199,0xff57627a,false);
            label(g,"inventory",12,218);
            var player=Minecraft.getInstance().player;
            if(player!=null)for(int i=0;i<36;i++){int index=i<27?i+9:i-27;slot(g,61+i%9*18,230+i/9*18,player.getInventory().getItem(index));}
        }else{
            label(g,"all",12,30);
            var zones=preferences.zones();
            for(int i=0;i<ZONE_COUNT;i++){
                int at=zonePage*ZONE_COUNT+i,yy=44+i*18;
                if(at>=zones.size())break;
                var z=zones.get(at);g.fill(12,yy,276,yy+16,z.id.equals(selected)?0xffb8e2eb:0xffa7adbd);
                g.drawString(font,font.plainSubstrByWidth(z.name,210),17,yy+4,0xff343b50,false);
                var count=Integer.toString(z.items.size());g.drawString(font,count,270-font.width(count),yy+4,0xff57627a,false);
            }
            if(zones.isEmpty())label(g,"empty",12,51);
            g.drawString(font,(zonePage+1)+" / "+zonePages(),12,197,0xff57627a,false);
            label(g,"double_click",12,267);
        }
        if(!preferences.error().isEmpty())label(g,"save_error",12,H-12);
        super.render(g,(int)x,(int)y,partial);
        var held=ghost.isEmpty()?parent.getMenu().getCarried():ghost;
        if(inside&&!held.isEmpty()){
            g.pose().pushPose();g.pose().translate(0,0,500);g.renderItem(held,(int)x-8,(int)y-8);g.pose().popPose();
        }else{var hover=hovered(x,y);if(!hover.isEmpty())g.renderTooltip(font,hover,(int)x,(int)y);}
        g.pose().popPose();
    }
    private void label(GuiGraphics g,String key,int x,int y){g.drawString(font,tr(key),x,y,0xff394254,false);}
    private void slot(GuiGraphics g,int x,int y,ItemStack stack){g.fill(x-1,y-1,x+17,y+17,0xff9299ac);g.fill(x,y,x+16,y+16,0xffafb7c7);if(!stack.isEmpty())g.renderItem(stack,x,y);}
    private String memberAt(double x,double y){
        int col=(int)Math.floor((x-12)/18),row=(int)Math.floor((y-82)/18);
        if(x<12||y<82||col<0||col>=MEMBER_COLS||row<0||row>=6||x-12-col*18>=16||y-82-row*18>=16)return null;
        int at=memberPage*MEMBER_COUNT+row*MEMBER_COLS+col;var list=members();return at<list.size()?list.get(at):null;
    }
    private ItemStack hovered(double x,double y){
        if(!inside)return ItemStack.EMPTY;
        String id=memberAt(x,y);if(id!=null)return TerminalPartitions.icon(id);
        int inventory=inventoryAt(x,y);var player=Minecraft.getInstance().player;
        return inventory>=0&&player!=null?player.getInventory().getItem(inventory):ItemStack.EMPTY;
    }
    private int inventoryAt(double x,double y){
        int col=(int)Math.floor((x-61)/18),row=(int)Math.floor((y-230)/18);
        if(x<61||y<230||col<0||col>=9||row<0||row>=4||x-61-col*18>=16||y-230-row*18>=16)return -1;
        return row<3?9+row*9+col:col;
    }
    public boolean click(double mx,double my,int button){
        double x=localX(mx),y=localY(my);if(super.mouseClicked(x,y,button)){lastClicked=null;return true;}
        if(!inside){
            if(button==0&&x>=12&&x<276&&y>=44&&y<188){
                int row=(int)((y-44)/18),at=zonePage*ZONE_COUNT+row;
                if(y-44-row*18<16&&at<preferences.zones().size()){
                    var id=preferences.zones().get(at).id;long now=net.minecraft.Util.getMillis();
                    boolean twice=id.equals(lastClicked)&&now-lastClick<=250;
                    selected=id;name.setValue(preferences.find(id).name);lastClicked=id;lastClick=now;
                    if(twice)enter();
                }
            }else lastClicked=null;
            return true;
        }
        if(button!=0)return true;
        var held=ghost.isEmpty()?parent.getMenu().getCarried():ghost;
        // Keep the virtual item attached to the cursor until the placement is released.
        if(!held.isEmpty()&&collectionAt(x,y)){ghostDrag=true;return true;}
        if(!ghost.isEmpty()){clearGhost();return true;}
        String id=memberAt(x,y);
        if(id!=null){preferences.assign(id,TerminalPartitions.OTHER);changed();return true;}
        int inventory=inventoryAt(x,y);if(inventory>=0){ghost=Minecraft.getInstance().player.getInventory().getItem(inventory).copyWithCount(1);ghostDrag=false;return true;}
        return true;
    }
    private boolean collectionAt(double x,double y){return inside&&x>=11&&x<29&&y>=41&&y<59;}
    public boolean release(double x,double y,int button){
        super.mouseReleased(localX(x),localY(y),button);
        if(button==0&&inside&&ghostDrag){var held=ghost.isEmpty()?parent.getMenu().getCarried():ghost;if(collectionAt(localX(x),localY(y)))acceptFavorite(held);clearGhost();}
        return true;
    }
    public boolean drag(double x,double y,int button,double dx,double dy){
        if(button==0&&inside&&(!ghost.isEmpty()||!parent.getMenu().getCarried().isEmpty()))ghostDrag=true;
        super.mouseDragged(localX(x),localY(y),button,dx/scale,dy/scale);return true;
    }
    public boolean key(int key,int scan,int modifiers){if(key==256){if(!ghost.isEmpty())clearGhost();else if(inside)back();else onClose();return true;}super.keyPressed(key,scan,modifiers);return true;}
    public boolean character(char value,int modifiers){super.charTyped(value,modifiers);return true;}
    public boolean scroll(double mx,double my,double delta){int step=delta>0?-1:1;if(inside)memberPage=Math.clamp(memberPage+step,0,memberPages()-1);else zonePage=Math.clamp(zonePage+step,0,zonePages()-1);return true;}
}
