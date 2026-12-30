package org.ae2ts.ae2ts.crafting.amount;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.GenericStack;
import appeng.client.gui.StackWithBounds;
import appeng.client.gui.me.crafting.CraftConfirmScreen;
import appeng.core.localization.GuiText;
import appeng.menu.me.crafting.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class ChronologyView {
    private CraftingPlanSummary last;
    private appeng.api.stacks.AEKey selected;
    public void select(appeng.api.stacks.AEKey key){selected=key;}
    private List<CraftingPlanSummaryEntry> entries=List.of();
    public List<CraftingPlanSummaryEntry> entries(CraftingPlanSummary plan){
        if(plan!=last){last=plan;var copy=new ArrayList<CraftingPlanSummaryEntry>();if(plan!=null)copy.addAll(plan.getEntries());
            copy.sort(Comparator.comparing((CraftingPlanSummaryEntry e)->!missing(e)));entries=List.copyOf(copy);if(!entries.isEmpty()&&entries.stream().noneMatch(e->e.getWhat().equals(selected)))selected=entries.getFirst().getWhat();}
        return entries;
    }
    public static boolean missing(CraftingPlanSummaryEntry e){return e instanceof ExactPlanSummary.Entry x?x.missing.signum()>0&&!x.infiniteCompletion:e.getMissingAmount()>0;}
    public static List<Component> lines(CraftingPlanSummaryEntry e){
        return lines(e,false);
    }
    public static List<Component> lines(CraftingPlanSummaryEntry e,boolean compact){
        var lines=new ArrayList<Component>();
        if(e instanceof ExactPlanSummary.Entry x){
            if(x.memoryCrafting)lines.add(Component.translatable("gui.ae2ts.chronology.memory_crafting"));
            if(x.missing.signum()>0)lines.add(GuiText.Missing.text(compact?PlanningDisplay.quantity(x.missing):x.missing.display()).append(x.infiniteCompletion?Component.translatable("gui.ae2ts.order.infinite_completion"):Component.empty()));
            if(x.stored.signum()>0)lines.add(GuiText.FromStorage.text(compact?PlanningDisplay.quantity(x.stored):x.stored.display()));
            if(x.crafting.signum()>0)lines.add(GuiText.ToCraft.text(compact?PlanningDisplay.quantity(x.crafting):x.crafting.display()));
        }else{
            if(e.getMissingAmount()>0)lines.add(GuiText.Missing.text(e.getMissingAmount()));
            if(e.getStoredAmount()>0)lines.add(GuiText.FromStorage.text(e.getStoredAmount()));
            if(e.getCraftAmount()>0)lines.add(GuiText.ToCraft.text(e.getCraftAmount()));
        }
        return lines;
    }
    public CraftingPlanSummaryEntry at(CraftConfirmScreen s,double mx,double my,int scroll){var l=new ChronologyLayout(s.getXSize(),s.getYSize());int i=l.index(mx-s.getGuiLeft(),my-s.getGuiTop(),scroll);var rows=entries(s.getMenu().getPlan());return i>=0&&i<rows.size()?rows.get(i):null;}
    public StackWithBounds hovered(CraftConfirmScreen s,double mx,double my,int scroll){var e=at(s,mx,my,scroll);if(e==null)return null;var l=new ChronologyLayout(s.getXSize(),s.getYSize());int col=(int)(mx-s.getGuiLeft()-l.gridX())/l.cellWidth(),row=(int)(my-s.getGuiTop()-l.gridY())/l.cellHeight();return new StackWithBounds(new GenericStack(e.getWhat(),0),new Rect2i(s.getGuiLeft()+l.gridX()+col*l.cellWidth(),s.getGuiTop()+l.gridY()+row*l.cellHeight(),l.cellWidth(),l.cellHeight()));}
    public void background(GuiGraphics g,int x,int y,ChronologyLayout l){
        TimePlanningSkin.panel(g,x,y,l.width(),l.height());
        g.fill(x+1,y+l.footerY(),x+l.width()-1,y+l.height()-1,TimePlanningSkin.PANEL);
        g.fill(x,y+38,x+l.width(),y+39,TimePlanningSkin.LINE);
        g.fill(x,y+l.footerY(),x+l.width(),y+l.footerY()+1,TimePlanningSkin.LINE);
    }
    public void render(CraftConfirmScreen s,GuiGraphics g,int mx,int my,int scroll){
        var l=new ChronologyLayout(s.getXSize(),s.getYSize());var mc=Minecraft.getInstance();var font=mc.font;var plan=s.getMenu().getPlan();var rows=entries(plan);
        int status=((TimePlanningMenu)s.getMenu()).ae2ts$planningState();
        var pending=Component.translatable(PlanningDisplay.phaseKey(status));
        TimePlanningSkin.dial(g,12,11,18);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.title"),36,9,TimePlanningSkin.INK,.95f,110);
        TimePlanningSkin.label(g,Component.literal("CHRONOLOGY / ").append(Component.translatable("gui.ae2ts.chronology.subtitle")),36,23,TimePlanningSkin.MUTED,.75f,145);
        var motto=Component.translatable("gui.ae2ts.chronology.ready");
        if(l.width()>=310){TimePlanningSkin.center(g,motto,150,16,l.width()-(l.width()>=420?216:162),TimePlanningSkin.MUTED,.75f);if(l.width()>=420)TimePlanningSkin.label(g,Component.literal("PLAN · 001"),l.width()-60,16,TimePlanningSkin.MUTED,.65f,52);}
        else TimePlanningSkin.center(g,motto,8,43,l.width()-16,TimePlanningSkin.MUTED,.7f);
        int hero=45;
        var exact=plan instanceof ExactPlanSummary e?e:null;var target=exact==null?null:exact.target();
        int dial=l.height()<300?30:64,tx=12+dial+14;
        TimePlanningSkin.dial(g,12,hero,dial);
        if(target!=null)TimePlanningSkin.item(g,target,12+dial/2-11,hero+dial/2-11,22);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.target"),tx,hero+5,TimePlanningSkin.MUTED,.85f,l.width()-tx-90);
        var targetName=target==null?pending:target.getDisplayName().copy();
        if(exact!=null)targetName=targetName.copy().append("  ×"+exact.expression());
        TimePlanningSkin.label(g,targetName,tx,hero+23,TimePlanningSkin.INK,1.35f,l.width()-tx-90);
        TimePlanningSkin.label(g,plan==null?Component.translatable("gui.ae2ts.chronology.pending"):Component.translatable(!plan.isSimulation()?"gui.ae2ts.chronology.available":"gui.ae2ts.chronology.missing"),tx,hero+47,plan==null?TimePlanningSkin.MUTED:!plan.isSimulation()?0xff127b9b:TimePlanningSkin.WARNING,.8f,l.width()-tx-90);
        String bytes=exact==null?"—":PlanningDisplay.quantity(exact.exactBytes())+" B";
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.bytes"),l.width()-66,hero+15,TimePlanningSkin.MUTED,.85f,54);
        TimePlanningSkin.center(g,Component.literal(bytes),l.width()-94,hero+30,82,TimePlanningSkin.INK,1.2f);
        long missingCount=rows.stream().filter(ChronologyView::missing).count();
        if(l.height()>=240)TimePlanningSkin.label(g,plan==null?Component.translatable("gui.ae2ts.chronology.material_pending"):Component.translatable(missingCount>0?"gui.ae2ts.chronology.material_missing":"gui.ae2ts.chronology.material_ready",rows.size(),missingCount),l.width()-145,l.gridY()-16,TimePlanningSkin.MUTED,.8f,133);
        for(int row=0;row<l.rows();row++)for(int col=0;col<3;col++){
            int x=l.gridX()+col*l.cellWidth(),y=l.gridY()+row*l.cellHeight(),i=(row+scroll)*3+col;var e=i<rows.size()?rows.get(i):null;
            TimePlanningSkin.cell(g,x,y,l.cellWidth(),l.cellHeight(),e!=null&&missing(e),false);
            if(e==null)continue;
            int size=Math.min(23,l.cellHeight()-4),itemX=x+l.cellWidth()-size-10;TimePlanningSkin.item(g,e.getWhat(),itemX,y+(l.cellHeight()-size)/2,size);
            var lines=lines(e,true);
            int step=Math.min(10,(l.cellHeight()-2)/Math.max(1,lines.size()));
            float scale=Math.min(.95f,step/10f);
            int ty=y+(l.cellHeight()-lines.size()*step)/2;
            for(var line:lines){int textWidth=itemX-x-8;TimePlanningSkin.center(g,line,x+3,ty,textWidth,TimePlanningSkin.INK,scale);ty+=step;}
        }
        Component state=plan==null?pending:
                Component.translatable(plan.isSimulation()?"gui.ae2ts.chronology.missing":"gui.ae2ts.chronology.available");
        if(exact!=null&&!exact.isSimulation()&&!exact.instantCompletion()){
            if(s.getMenu().hasNoCPU())state=GuiText.NoCraftingCPUs.text();
            else if(s.getMenu().getCpuAvailableBytes()>0&&!InfiniteOrderSupport.fits(s.getMenu().getCpuAvailableBytes(),exact.exactBytes()))state=Component.translatable("gui.ae2ts.order.capacity_short");
        }
        var selectedRow=rows.stream().filter(e->e.getWhat().equals(selected)).findFirst().orElse(null);
        if(selectedRow!=null&&l.height()>=300){
            int detailY=l.gridBottom()+8;
            TimePlanningSkin.label(g,selectedRow.getWhat().getDisplayName(),12,detailY,TimePlanningSkin.INK,.9f,110);
            int dx=12+Math.min(110,(int)Math.ceil(font.width(selectedRow.getWhat().getDisplayName())*.9f))+12;
            for(var line:lines(selectedRow)){
                int available=Math.min(100,l.width()-dx-12);
                if(available<12)break;
                TimePlanningSkin.label(g,line,dx,detailY,TimePlanningSkin.MUTED,.9f,available);
                dx+=Math.min(available,(int)Math.ceil(font.width(line)*.9f))+12;
            }
        }
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.cpu"),12,l.height()-59,TimePlanningSkin.MUTED,.9f,46);
        if(exact!=null&&l.width()>=350)TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.required",exact.exactBytes().display()),Math.min(142,l.width()-100)+70,l.height()-59,TimePlanningSkin.MUTED,.85f,l.width()-Math.min(142,l.width()-100)-82);
        if(l.width()>=350)TimePlanningSkin.label(g,state,61,l.height()-22,plan!=null&&plan.isSimulation()?TimePlanningSkin.WARNING:TimePlanningSkin.MUTED,.8f,l.width()-(exact!=null&&exact.cycles().cyclic()?225:165));
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.chronology.network_stock"),12,l.footerY()-12,TimePlanningSkin.MUTED,.75f,l.width()-24);
        if(PlanningPatternClient.open(s))return;
        var hovered=at(s,mx,my,scroll);
        if(hovered!=null){var tooltip=new ArrayList<Component>(AEKeyRendering.getTooltip(hovered.getWhat()));tooltip.addAll(lines(hovered));if(missing(hovered))tooltip.add(Component.translatable("gui.ae2ts.chronology.missing_network"));s.drawTooltipWithHeader(g,mx-s.getGuiLeft(),my-s.getGuiTop(),tooltip);}
        else if(exact!=null&&mx>=s.getGuiLeft()+l.width()-80&&mx<s.getGuiLeft()+l.width()&&my>=s.getGuiTop()+hero&&my<s.getGuiTop()+hero+35)s.drawTooltipWithHeader(g,mx-s.getGuiLeft(),my-s.getGuiTop(),List.of(Component.translatable("gui.ae2ts.order.requested",exact.expression()),Component.translatable("gui.ae2ts.order.required_bytes",exact.exactBytes().display())));
    }
}
