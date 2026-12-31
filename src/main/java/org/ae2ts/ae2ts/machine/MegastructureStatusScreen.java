package org.ae2ts.ae2ts.machine;

import java.text.NumberFormat;
import java.util.*;
import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.GenericStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

public final class MegastructureStatusScreen extends Screen {
    private final ResourceLocation dimension;
    private final BlockPos pos;
    private MegastructureStatusNetwork.View view;
    private int left,top,panelWidth,panelHeight,visibleRows,offset,refresh;
    private Button previous,next;
    private final List<ProcessingTaskButton> controls = new ArrayList<>();
    private final List<Icon> icons=new ArrayList<>();
    private record Icon(int x,int y,GenericStack stack){}
    public MegastructureStatusScreen(ResourceLocation dimension,BlockPos pos,MegastructureStatusNetwork.View view){
        super(Component.translatable(view.hollow()?"block.ae2ts.geometric_deconstruction_dimension_cube":"block.ae2ts.spacetime_factory_nucleus"));
        this.dimension=dimension;this.pos=pos.immutable();this.view=view;offset=view.offset();
    }
    public static void receive(MegastructureStatusNetwork.Update update){
        var mc=Minecraft.getInstance();if(mc.level==null||!mc.level.dimension().location().equals(update.dimension()))return;
        if (update.open() && update.view() != null) {
            mc.setScreen(update.view().reverse() != null ? new RipperScreen(update)
                    : new MegastructureStatusScreen(update.dimension(),update.pos(),update.view()));
            return;
        }
        if (mc.screen instanceof RipperScreen screen) {
            screen.receive(update);
            return;
        }
        if(mc.screen instanceof MegastructureStatusScreen screen&&screen.pos.equals(update.pos())&&screen.dimension.equals(update.dimension())){
            if(update.view()==null || screen.view.hollow()!=update.view().hollow()
                    || update.view().reverse()!=null){screen.onClose();return;}screen.view=update.view();screen.offset=update.view().offset();screen.updateNavigation();
        }
    }
    @Override protected void init(){
        panelWidth=Math.min(520,width-12);panelHeight=Math.min(326,height-12);left=(width-panelWidth)/2;top=(height-panelHeight)/2;
        visibleRows=Math.max(1,(panelHeight-148)/50);
        addRenderableWidget(new FlatButton(left+panelWidth-28,top+1,27,27,Component.literal("×"),b->onClose(),true));
        if (view.hollow()) {
            addRenderableWidget(new FlatButton(left+panelWidth-86,top+35,74,20,
                    Component.translatable("gui.ae2ts.mega.manage"),b->request(-1),false));
        }
        previous=addRenderableWidget(new FlatButton(left+panelWidth-62,top+panelHeight-25,24,18,Component.literal("↑"),b->move(-visibleRows),false));
        next=addRenderableWidget(new FlatButton(left+panelWidth-36,top+panelHeight-25,24,18,Component.literal("↓"),b->move(visibleRows),false));
        controls.clear();
        for (int i=0; i<visibleRows; i++) {
            int x = left+panelWidth-25-ProcessingTaskButton.PAIR;
            int y = top+139+i*50;
            controls.add(addRenderableWidget(new ProcessingTaskButton(x,y,false,dimension,pos,()->view.offset())));
            controls.add(addRenderableWidget(new ProcessingTaskButton(x+ProcessingTaskButton.WIDTH+ProcessingTaskButton.GAP,
                    y,true,dimension,pos,()->view.offset())));
        }
        updateNavigation();
    }
    private void updateNavigation() {
        if (previous == null) return;
        for (int i=0; i<controls.size(); i++) {
            var button = controls.get(i);
            button.visible = i/2 < view.rows().size();
            button.bind(button.visible ? view.rows().get(i/2).control() : null);
        }
        previous.active=offset>0;
        next.active=(long)offset+visibleRows<view.totalTasks();
    }
    private void request(int first){PacketDistributor.sendToServer(new MegastructureStatusNetwork.Request(dimension,pos,first));}
    private void move(int delta){int target=(int)Math.min(Math.max(0,(long)offset+delta),Math.max(0,view.totalTasks()-visibleRows));if(target!=offset){offset=target;request(offset);}}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(x>=left&&x<left+panelWidth&&y>=top+110&&y<top+panelHeight-28){move(vertical>0?-1:vertical<0?1:0);return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override public void tick(){
        if(minecraft.player==null||minecraft.level==null||!minecraft.level.dimension().location().equals(dimension)||minecraft.player.distanceToSqr(pos.getCenter())>64
                ||!minecraft.level.hasChunkAt(pos)||!(minecraft.level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.factory.FactoryBlockEntity||minecraft.level.getBlockEntity(pos) instanceof org.ae2ts.ae2ts.hollow.HollowBlockEntity)){onClose();return;}
        if(++refresh>=10){refresh=0;request(offset);}
    }
    @Override public boolean isPauseScreen(){return false;}
    private static String number(long value){return NumberFormat.getIntegerInstance(Locale.ROOT).format(value);}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        super.renderBackground(g,mx,my,partial);g.fill(left,top,left+panelWidth,top+panelHeight,0xffd6dbe2);g.fill(left+1,top+1,left+panelWidth-1,top+28,0xff263a4b);
        g.fill(left,top,left+panelWidth,top+1,0xfff7fbff);g.fill(left,top,left+1,top+panelHeight,0xfff7fbff);g.fill(left,top+panelHeight-1,left+panelWidth,top+panelHeight,0xff627584);g.fill(left+panelWidth-1,top,left+panelWidth,top+panelHeight,0xff627584);
        g.drawString(font,title,left+12,top+10,0xfff2f8ff,false);
        var headline = Component.translatable("gui.ae2ts.max_parallel",number(MachineTier.tasks(view.hollow()?5:4)));
        g.drawString(font,font.plainSubstrByWidth(headline.getString(),panelWidth-(view.hollow()?108:24)),left+12,top+40,0xff243a4a,false);
        String percent=String.format(Locale.ROOT,"%.1f",100.0*view.matched()/Math.max(1,view.required()));
        g.drawString(font,Component.translatable("gui.ae2ts.mega.formation",percent,number(view.matched()),number(view.required())),left+12,top+58,0xff243a4a,false);
        int barWidth=panelWidth-24;g.fill(left+12,top+73,left+12+barWidth,top+78,0xffbecdd8);g.fill(left+12,top+73,left+12+(int)((long)barWidth*view.matched()/Math.max(1,view.required())),top+78,0xff568da4);
        var status=Component.translatable("gui.ae2ts.mega."+(!view.loaded()?"unloaded":view.formed()?"formed":"incomplete"));
        status.append(" · ").append(Component.translatable("gui.ae2ts.mega."+(view.online()?"online":"offline")));
        g.drawString(font,status,left+12,top+85,view.formed()?0xff286b86:0xff875c43,false);
        g.drawString(font,Component.translatable("gui.ae2ts.mega.recipes",number(view.totalTasks())),left+12,top+105,0xff243a4a,false);
        icons.clear();
        if(view.rows().isEmpty())g.drawString(font,Component.translatable("gui.ae2ts.mega.empty"),left+18,top+132,0xff677b89,false);
        for(int i=0;i<Math.min(visibleRows,view.rows().size());i++)drawRow(g,view.rows().get(i),i);
        int last=Math.min(view.totalTasks(),view.offset()+Math.min(visibleRows,view.rows().size()));
        if(view.totalTasks()>0)g.drawString(font,Component.translatable("gui.ae2ts.mega.range",number(view.offset()+1L),number(last),number(view.totalTasks())),left+12,top+panelHeight-20,0xff677b89,false);
    }
    private void drawRow(GuiGraphics g,MegastructureStatusNetwork.Row row,int index){
        int x=left+12,y=top+122+index*50,w=panelWidth-24;g.fill(x,y,x+w-7,y+46,0xffbecdd8);
        var name=row.outputs().isEmpty()?Component.literal(row.recipe().toString()):row.outputs().getFirst().what().getDisplayName();
        g.drawString(font,font.plainSubstrByWidth(number(view.offset()+index+1L)+". "+name.getString(),Math.max(50,w-170)),x+6,y+4,0xff286b86,false);
        String phase = row.control().refunding() ? "refunding" : row.control().paused() ? "paused"
                : !view.formed() ? "incomplete" : !view.online() ? "offline"
                : row.awaitingOutput() ? "returning" : row.left()>0 ? "processing" : "waiting";
        var state=Component.translatable("gui.ae2ts.mega."+phase);
        if(row.left()>0)state.append(" "+(int)(100L*Math.max(0,row.total()-row.left())/Math.max(1,row.total()))+"%");
        g.drawString(font,state,x+w-13-font.width(state),y+4,row.control().refunding()?0xff923d38:0xff486476,false);
        int end=x+w-21-ProcessingTaskButton.PAIR,arrow=x+Math.min(132,(end-x)/2-8);drawStacks(g,row.inputs(),x+6,y+18,arrow-8);
        g.drawString(font,"→",arrow,y+23,0xff286b86,false);drawStacks(g,row.outputs(),arrow+18,y+18,end);
        // Remaining counts are queued copies, excluding the already running batch.
        if(row.remaining()>0){var text=Component.translatable("gui.ae2ts.mega.queued",number(row.remaining()));g.drawString(font,font.plainSubstrByWidth(text.getString(),w-15),x+6,y+36,0xff677b89,false);}
    }
    private void drawStacks(GuiGraphics g,List<GenericStack> stacks,int x,int y,int end){
        for(int i=0;i<stacks.size();i++){
            if(x+18>end){g.drawString(font,"…",x,y+4,0xff486476,false);break;}
            var stack=stacks.get(i);AEKeyRendering.drawInGui(minecraft,g,x,y,stack.what());icons.add(new Icon(x,y,stack));
            if(stack.amount()>1){g.pose().pushPose();g.pose().translate(x+16,y+12,200);g.pose().scale(.65f,.65f,1);var count=number(stack.amount());g.drawString(font,count,-font.width(count),0,0xffffffff,true);g.pose().popPose();}x+=22;
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        for (var button : controls) if (button.visible && button.isMouseOver(mx,my)) return;
        for(var icon:icons)if(mx>=icon.x&&mx<icon.x+16&&my>=icon.y&&my<icon.y+16){var lines=new ArrayList<>(AEKeyRendering.getTooltip(icon.stack.what()));lines.add(Component.literal("× "+number(icon.stack.amount())));g.renderTooltip(font,lines,Optional.empty(),mx,my);return;}
        for(int i=0;i<Math.min(visibleRows,view.rows().size());i++){int y=top+122+i*50;if(mx>=left+12&&mx<left+panelWidth-12&&my>=y&&my<y+46){var row=view.rows().get(i);var lines=new ArrayList<Component>();lines.add(row.outputs().isEmpty()?Component.literal(row.recipe().toString()):row.outputs().getFirst().what().getDisplayName());
            for(var input:row.inputs())lines.add(Component.literal("← ").append(input.what().getDisplayName()).append(" × "+number(input.amount())));
            for(var output:row.outputs())lines.add(Component.literal("→ ").append(output.what().getDisplayName()).append(" × "+number(output.amount())));
            g.renderTooltip(font,lines,Optional.empty(),mx,my);return;}}
    }
    private static final class FlatButton extends Button {
        private final boolean close;
        FlatButton(int x,int y,int w,int h,Component text,OnPress action,boolean close){super(x,y,w,h,text,action,DEFAULT_NARRATION);this.close=close;}
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
            if(!close||isHoveredOrFocused())g.fill(getX(),getY(),getX()+width,getY()+height,close?0xff344d5d:isHoveredOrFocused()?0xffcbdce7:0xffbecdd8);
            g.drawCenteredString(Minecraft.getInstance().font,getMessage(),getX()+width/2,getY()+(height-8)/2,close?0xffe7f0f7:active?0xff286b86:0xff8295a0);
        }
    }
}
