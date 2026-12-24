package org.ae2ts.ae2ts.terminal;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public final class SpacetimeInventoryScreen extends AEBaseScreen<SpacetimeInventoryMenu> {
    private final Map<String,ItemStack> icons=new HashMap<>();
    private String lastClick="";private long lastClickTime;
    public SpacetimeInventoryScreen(SpacetimeInventoryMenu menu,Inventory inventory,Component title,ScreenStyle style){super(menu,inventory,title,style);}
    @Override protected boolean shouldAddToolbar(){return false;}
    @Override protected void init(){imageWidth=Math.min(520,width-12);imageHeight=Math.min(326,height-12);super.init();}
    private static String tr(String key){return Component.translatable("gui.ae2ts.flow."+key).getString();}
    public static String quantity(String value){return TerminalFlowDisplay.quantity(value);}
    private appeng.api.stacks.AEKey selectedKey(){return TerminalFlowDisplay.markerKey(menu.slots.getFirst().getItem());}
    private String selectedAmount(String raw){return TerminalFlowDisplay.quantity(selectedKey(),raw); }
    private String selectedExact(String raw){return TerminalFlowDisplay.exact(selectedKey(),raw); }
    private String selectedUnit(){String u=TerminalFlowDisplay.unit(selectedKey());return u.isEmpty()?"":" "+u;}
    private String directed(String raw,boolean input){return (input?"+":"-")+selectedAmount(raw)+selectedUnit();}
    private int split(){return imageWidth/2;}
    private int col(boolean input){return input?12:split()+6;}
    private int colWidth(){return split()-18;}
    private int rowHeight(){return Math.max(10,Math.min(25,(imageHeight-178)/4));}
    private boolean overviewVisible(){return !menu.focused&&!menu.storageView;}
    private int detailTop(){return menu.storageView?60:menu.focused?112:82+4*rowHeight();}
    private boolean devicesVisible(){return menu.focused&&!menu.storageView;}
    private int deviceRowHeight(){return Math.min(30,Math.max(22,(imageHeight-138)/SpacetimeInventoryMenu.PAGE_SIZE));}
    private int colour(boolean input){return TerminalFlowDisplay.directionColour(input);}
    private void text(GuiGraphics g,String text,int x,int y,int w,int colour){g.drawString(font,font.plainSubstrByWidth(text,Math.max(0,w)),x,y,colour,false);}
    private ItemStack icon(String id){return icons.computeIfAbsent(id,key->{var loc=net.minecraft.resources.ResourceLocation.tryParse(key);return new ItemStack(loc==null?net.minecraft.world.item.Items.BARRIER:net.minecraft.core.registries.BuiltInRegistries.ITEM.get(loc));});}
    private void icon(GuiGraphics g,ItemStack stack,int x,int y,float scale){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(scale,scale,1);g.renderItem(stack,0,0);g.pose().popPose();}
    public ItemStack deviceIcon(SpacetimeInventoryMenu.DisplayRow row){return icon(row.icon());}
    @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){
        g.fill(x,y,x+imageWidth,y+imageHeight,0xffd6dbe2);g.fill(x+1,y+1,x+imageWidth-1,y+28,0xff263a4b);
        g.fill(x,y,x+imageWidth,y+1,0xfff7fbff);g.fill(x,y,x+1,y+imageHeight,0xfff7fbff);
        g.fill(x,y+imageHeight-1,x+imageWidth,y+imageHeight,0xff627584);g.fill(x+imageWidth-1,y,x+imageWidth,y+imageHeight,0xff627584);
        g.fill(x+11,y+35,x+30,y+54,0xff627584);g.fill(x+12,y+36,x+29,y+53,0xfff3f6fa);
        if(!menu.storageView)for(boolean input:new boolean[]{true,false}){
            int cx=x+col(input),w=colWidth();
            g.fill(cx,y+60,cx+w,y+76,input?0xffc2dace:0xffe6cdd0);
            if(overviewVisible())for(int i=0;i<4;i++)g.fill(cx,y+78+i*rowHeight(),cx+w,y+78+(i+1)*rowHeight()-1,i%2==0?0xffe8edf2:0xffdce4ec);
            if(devicesVisible())for(int i=0;i<SpacetimeInventoryMenu.PAGE_SIZE;i++)g.fill(cx,y+112+i*deviceRowHeight(),cx+w,y+111+(i+1)*deviceRowHeight(),i%2==0?0xffe8edf2:0xffdce4ec);
        }
        if(menu.storageView)for(int i=0;i<SpacetimeInventoryMenu.STORAGE_PAGE_SIZE;i++){int cx=x+col(i<3);g.fill(cx,y+detailTop()+24+(i%3)*14,cx+colWidth(),y+detailTop()+37+(i%3)*14,i%2==0?0xffe8edf2:0xffdce4ec);}
    }
    @Override public void drawFG(GuiGraphics g,int x,int y,int mx,int my){
        text(g,title.getString(),12,10,imageWidth-50,0xfff2f8ff);g.drawString(font,"×",imageWidth-22,9,0xffe7f0f7,false);
        var stack=menu.slots.getFirst().getItem();
        var monitored=TerminalFlowDisplay.markerKey(stack);
        text(g,tr("monitor_item")+": "+(stack.isEmpty()?tr("choose_item"):monitored!=null?monitored.getDisplayName().getString():stack.getHoverName().getString()),36,36,imageWidth-120,0xff243a4a);
        text(g,tr(menu.online?"online":"offline"),imageWidth-70,36,58,menu.online?0xff24803e:0xffbf4242);
        text(g,tr(menu.storageView?"storage_device":menu.focused?"selected_hint":"overview_hint"),36,48,devicesVisible()?split()-42:imageWidth-48,0xff677b89);
        if(devicesVisible()){
            String net=TerminalFlowDisplay.signedNet(selectedKey(),menu.inputRate,menu.outputRate);
            String unit=TerminalFlowDisplay.unit(TerminalFlowDisplay.markerKey(stack));
            text(g,tr("throughput")+" "+net+(unit.isEmpty()?"":" "+unit)+"/s",split()+6,48,colWidth(),TerminalFlowDisplay.netColour(net,false));
        }
        if(!menu.storageView)for(boolean input:new boolean[]{true,false}){if(overviewVisible())overview(g,input);else selected(g,input);}
        int top=detailTop();
        if(menu.storageView)storage(g,top);else if(devicesVisible())for(boolean input:new boolean[]{true,false})details(g,input,112);
        String toggle=tr(menu.storageView?"direction_sources":"associated_storage");int tw=font.width(toggle)+12;
        g.fill(imageWidth-tw-12,imageHeight-19,imageWidth-12,imageHeight-5,0xffbecdd8);
        g.drawString(font,toggle,imageWidth-tw-6,imageHeight-16,0xff286b86,false);
        if(menu.focused||menu.storageView){g.fill(12,imageHeight-19,82,imageHeight-5,0xffbecdd8);text(g,tr("all_items"),18,imageHeight-16,64,0xff286b86);}
        else text(g,tr("recent_window"),12,imageHeight-16,imageWidth-tw-36,0xff637786);
    }
    private void selected(GuiGraphics g,boolean input){
        int x=col(input),w=colWidth();text(g,tr(input?"input":"output"),x+4,64,w-62,colour(input));
        int page=input?menu.inputPage:menu.outputPage,pages=input?menu.inputPages:menu.outputPages;
        g.drawString(font,"‹ "+(page+1)+"/"+pages+" ›",x+w-55,64,0xff3e687e,false);
        text(g,tr("total")+" "+directed(input?menu.inputTotal:menu.outputTotal,input),x+4,84,w-8,colour(input));
        text(g,directed(input?menu.inputRate:menu.outputRate,input)+"/s",x+4,98,w-8,colour(input));
    }
    private void overview(GuiGraphics g,boolean input){
        int x=col(input),w=colWidth();text(g,tr(input?"input":"output"),x+4,64,w-60,colour(input));
        int page=input?menu.activityInputPage:menu.activityOutputPage,pages=input?menu.activityInputPages:menu.activityOutputPages;
        g.drawString(font,"‹ "+(page+1)+"/"+pages+" ›",x+w-55,64,0xff3e687e,false);
        var rows=menu.activityRows().stream().filter(r->r.input()==input).toList();String lastMod="";
        for(int i=0;i<rows.size();i++){
            var row=rows.get(i);int y=79+i*rowHeight();
            icon(g,icon(row.icon()),x+3,y+1,rowHeight()<20?.65f:1f);int tx=x+(rowHeight()<20?17:23);
            text(g,row.name(),tx,y+1,w-(tx-x)-58,0xff2d4352);
            text(g,(input?"+":"-")+quantity(row.rate())+"/s",x+w-56,y+1,54,colour(input));
            if(rowHeight()>=20){text(g,row.mod().equals(lastMod)?"":row.mod(),tx,y+12,w-(tx-x)-72,0xff748493);text(g,quantity(row.stock())+" "+tr("stock"),x+w-70,y+12,68,0xff748493);}
            lastMod=row.mod();
        }
        if(rows.isEmpty())text(g,tr("no_changes"),x+6,85,w-12,0xff748493);
    }
    private void details(GuiGraphics g,boolean input,int top){
        int x=col(input),w=colWidth();
        var rows=menu.displayRows().stream().filter(r->r.input()==input).toList();
        for(int i=0;i<rows.size();i++){
            var row=rows.get(i);int y=top+2+i*deviceRowHeight();icon(g,deviceIcon(row),x+3,y+2,1f);
            text(g,Component.translatable(row.name()).getString(),x+24,y,w-105,0xff344d5d);
            text(g,directed(row.total(),input),x+24,y+13,w-105,colour(input));
            text(g,(input?"+":"-")+selectedAmount(row.rate())+selectedUnit()+"/s",x+w-74,y+6,58,colour(input));
            g.drawString(font,"⌖",x+w-12,y+6,row.locatable()?0xff286b86:0xff9ca8ae,false);
        }
        if(rows.isEmpty())text(g,tr("empty"),x+5,top+7,w-10,0xff748493);
    }
    private void storage(GuiGraphics g,int top){
        text(g,tr("storage_device"),16,top+10,imageWidth-100,0xff344d5d);g.drawString(font,"‹ "+(menu.storagePage+1)+"/"+menu.storagePages+" ›",imageWidth-72,top+10,0xff3e687e,false);
        var rows=menu.associatedRows();
        for(int i=0;i<rows.size();i++){
            var row=rows.get(i);int x=col(i<3),y=top+26+(i%3)*14;icon(g,icon(row.icon()),x+2,y,.65f);if(!row.disk().isEmpty())icon(g,icon(row.disk()),x+14,y,.65f);
            text(g,Component.translatable(row.name()).getString()+(row.slot()<0?"":" #"+(row.slot()+1)),x+28,y+1,colWidth()-84,0xff344d5d);
            text(g,selectedAmount(row.amount())+selectedUnit(),x+colWidth()-54,y+1,52,0xff286b86);
        }
        if(rows.isEmpty())text(g,tr(menu.online?"storage_empty":"offline"),16,top+30,imageWidth-32,0xff748493);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        int x=(int)mx-leftPos,y=(int)my-topPos;
        if(button==0&&x>=imageWidth-28&&x<imageWidth&&y>=0&&y<28){onClose();return true;}
        if(button==0&&(menu.focused||menu.storageView)&&x>=12&&x<82&&y>=imageHeight-21&&y<imageHeight-3){menu.showOverview();return true;}
        if(button==0&&y>=imageHeight-21&&y<imageHeight-3&&x>=imageWidth-font.width(tr(menu.storageView?"direction_sources":"associated_storage"))-30){menu.setStorageView(!menu.storageView);return true;}
        for(boolean input:new boolean[]{true,false}){
            int cx=col(input),w=colWidth();if(x<cx||x>=cx+w)continue;
            if(overviewVisible()&&button==0&&y>=60&&y<76&&x>=cx+w-58){menu.setPage((input?"ain:":"aout:")+(x<cx+w-28?-1:1));return true;}
            if(overviewVisible()&&button==0&&y>=78&&y<78+4*rowHeight()){
                var rows=menu.activityRows().stream().filter(r->r.input()==input).toList();int index=(y-78)/rowHeight();
                if(index<rows.size()){String token=rows.get(index).token();long now=net.minecraft.Util.getMillis();if(token.equals(lastClick)&&now-lastClickTime<=300){menu.selectActivity(token);lastClick="";}else{lastClick=token;lastClickTime=now;}}
                return true;
            }
            if(devicesVisible()&&button==0&&y>=60&&y<76&&x>=cx+w-58){menu.setPage((input?"in:":"out:")+(x<cx+w-28?-1:1));return true;}
            if(devicesVisible()&&button==0&&y>=112&&y<112+deviceRowHeight()*SpacetimeInventoryMenu.PAGE_SIZE){int index=(y-112)/deviceRowHeight();var rows=menu.displayRows().stream().filter(r->r.input()==input).toList();if(index<rows.size()&&rows.get(index).locatable())menu.locate(rows.get(index));return true;}
        }
        if(menu.storageView&&button==0){
            if(y>=detailTop()+6&&y<detailTop()+22&&x>=imageWidth-75){menu.storagePage(x<imageWidth-42?-1:1);return true;}
            if(y>=detailTop()+24&&y<detailTop()+66&&x>=12&&x<imageWidth-12){int index=(x<split()?0:3)+(y-detailTop()-24)/14;var rows=menu.associatedRows();if(index<rows.size()&&rows.get(index).locatable())menu.locateStorage(rows.get(index).token());return true;}
        }
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){
        if(dy==0)return false;int x=(int)mx-leftPos,y=(int)my-topPos;if(x<12||x>=imageWidth-12)return super.mouseScrolled(mx,my,dx,dy);boolean input=x<split();
        if(overviewVisible()&&y>=60&&y<detailTop()){menu.setPage((input?"ain:":"aout:")+(dy>0?-1:1));return true;}
        if(y>=60&&y<imageHeight-22){if(menu.storageView)menu.storagePage(dy>0?-1:1);else if(devicesVisible())menu.setPage((input?"in:":"out:")+(dy>0?-1:1));else return super.mouseScrolled(mx,my,dx,dy);return true;}
        return super.mouseScrolled(mx,my,dx,dy);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);int x=mx-leftPos,y=my-topPos;
        if(devicesVisible()&&x>=split()+6&&x<imageWidth-12&&y>=46&&y<58){
            var exact=new java.math.BigInteger(menu.inputRate).subtract(new java.math.BigInteger(menu.outputRate));
            String unit=TerminalFlowDisplay.unit(TerminalFlowDisplay.markerKey(menu.slots.getFirst().getItem()));
            g.renderComponentTooltip(font,List.of(Component.literal(tr("throughput")+": "+(exact.signum()>0?"+":"")+selectedExact(exact.toString())+(unit.isEmpty()?"":" "+unit)+"/s"),Component.translatable("gui.ae2ts.flow.net_hint")),mx,my);return;
        }
        for(boolean input:new boolean[]{true,false}){
            int cx=col(input);if(x<cx||x>=cx+colWidth())continue;
            if(overviewVisible()&&y>=78&&y<78+4*rowHeight()){
                int index=(y-78)/rowHeight();var rows=menu.activityRows().stream().filter(r->r.input()==input).toList();
                if(index<rows.size()){var r=rows.get(index);g.renderComponentTooltip(font,List.of(Component.literal(r.name()),Component.literal(r.mod()),Component.literal(tr("stock")+": "+r.stock()),Component.literal(tr("total")+": "+r.total()),Component.literal((input?"+":"-")+r.rate()+"/s"),Component.translatable("gui.ae2ts.flow.double_monitor")),mx,my);}return;
            }
            if(devicesVisible()&&y>=112&&y<112+deviceRowHeight()*SpacetimeInventoryMenu.PAGE_SIZE){int index=(y-112)/deviceRowHeight();var rows=menu.displayRows().stream().filter(r->r.input()==input).toList();if(index<rows.size()){var r=rows.get(index);g.renderComponentTooltip(font,List.of(Component.translatable(r.name()),Component.literal(r.location()),Component.literal(tr("total")+": "+selectedExact(r.total())+selectedUnit()),Component.literal((input?"+":"-")+selectedExact(r.rate())+selectedUnit()+"/s"),Component.translatable("gui.ae2ts.flow."+(r.locatable()?"locate":"locate_unavailable"))),mx,my);}return;}
        }
        if(menu.storageView&&y>=detailTop()+24&&y<detailTop()+66&&x>=12&&x<imageWidth-12){int index=(x<split()?0:3)+(y-detailTop()-24)/14;var rows=menu.associatedRows();if(index<rows.size()){var r=rows.get(index);g.renderComponentTooltip(font,List.of(Component.translatable(r.name()),Component.literal(r.location()),Component.literal(selectedExact(r.amount())+selectedUnit()),Component.translatable("gui.ae2ts.flow."+(r.locatable()?"locate":"locate_unavailable"))),mx,my);}}
    }
}
