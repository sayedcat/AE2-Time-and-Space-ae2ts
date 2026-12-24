package org.ae2ts.ae2ts.neural;

import appeng.api.client.AEKeyRendering;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.ae2ts.ae2ts.crafting.amount.TimePlanningSkin;
import java.util.*;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class SympatheticScreen extends AbstractContainerScreen<SympatheticMenu> {
    private final StorageGraphLayout layout=new StorageGraphLayout();
    private StorageGraph displayed=StorageGraph.EMPTY;
    private double panX,panY,zoom=1;
    private int hover=-1,dragged=-1;
    private boolean panning;
    public SympatheticScreen(SympatheticMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @SubscribeEvent public static void screens(RegisterMenuScreensEvent event){event.register(SympatheticRegistration.MENU.get(),SympatheticScreen::new);}
    @Override protected void init(){imageWidth=width;imageHeight=height;super.init();leftPos=topPos=0;}
    @Override public boolean isPauseScreen(){return false;}
    private int sx(double x){return (int)Math.round(width/2.0+panX+x*zoom);}
    private int sy(double y){return (int)Math.round((height+44)/2.0+panY+y*zoom);}
    private static void line(com.mojang.blaze3d.vertex.BufferBuilder buffer,org.joml.Matrix4f matrix,int x,int y,int xx,int yy,int color){
        double distance=Math.hypot(xx-x,yy-y);if(distance<.001)return;
        float nx=(float)(-(yy-y)/distance*.5),ny=(float)((xx-x)/distance*.5);
        buffer.addVertex(matrix,x+nx,y+ny,0).setColor(color);buffer.addVertex(matrix,xx+nx,yy+ny,0).setColor(color);buffer.addVertex(matrix,xx-nx,yy-ny,0).setColor(color);
        buffer.addVertex(matrix,x+nx,y+ny,0).setColor(color);buffer.addVertex(matrix,xx-nx,yy-ny,0).setColor(color);buffer.addVertex(matrix,x-nx,y-ny,0).setColor(color);
    }
    private void fit(){
        if(displayed.nodes().isEmpty()){panX=panY=0;zoom=1;return;}
        double minX=Double.POSITIVE_INFINITY,minY=minX,maxX=Double.NEGATIVE_INFINITY,maxY=maxX;
        for(int i=0;i<displayed.nodes().size();i++){var at=layout.position(i);minX=Math.min(minX,at[0]);maxX=Math.max(maxX,at[0]);minY=Math.min(minY,at[1]);maxY=Math.max(maxY,at[1]);}
        zoom=Math.clamp(Math.min((width-100)/Math.max(1,maxX-minX+120),(height-135)/Math.max(1,maxY-minY+90)),.04,1.5);
        panX=-(minX+maxX)/2*zoom;panY=-(minY+maxY)/2*zoom;
    }
    private boolean inCanvas(double x,double y){return x>=0&&x<width&&y>=52&&y<height-24;}
    private int hit(double x,double y){
        if(!inCanvas(x,y))return -1;
        for(int i=displayed.nodes().size()-1;i>=0;i--){var at=layout.position(i);double half=(displayed.nodes().get(i).storage()?27:20)*zoom;
            half=Math.max(9,half);if(Math.abs(x-sx(at[0]))<=half&&Math.abs(y-sy(at[1]))<=half)return i;
        }return -1;
    }
    private void button(GuiGraphics g,int x,String label,int mx,int my){TimePlanningSkin.button(g,x,12,46,24,mx>=x&&mx<x+46&&my>=12&&my<36);TimePlanningSkin.center(g,Component.translatable("gui.ae2ts.sympathetic."+label),x+3,20,40,TimePlanningSkin.INK,.85f);}
    private static void clickSound(){net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1));}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        if(menu.graph()!=displayed){boolean first=displayed.nodes().isEmpty();displayed=menu.graph();layout.update(displayed);dragged=-1;if(first)fit();}
        g.fill(0,0,width,height,TimePlanningSkin.BG);hover=hit(mx,my);
        int spacing=Math.max(14,(int)(32*zoom));for(int x=Math.floorMod((int)panX,spacing);x<width;x+=spacing)for(int y=52+Math.floorMod((int)panY,spacing);y<height-24;y+=spacing)g.fill(x,y,x+1,y+1,0xffd1e2ed);
        g.enableScissor(0,52,width,height-24);
        g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionColorShader);
        var lines=com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES,com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR);
        int drawn=0;
        for(var edge:displayed.links()){
            var a=layout.position(edge.storage());var b=layout.position(edge.resource());int x=sx(a[0]),y=sy(a[1]),xx=sx(b[0]),yy=sy(b[1]);
            if(Math.max(x,xx)<0||Math.min(x,xx)>width||Math.max(y,yy)<52||Math.min(y,yy)>height-24)continue;
            if(x==xx&&y==yy)continue;
            line(lines,g.pose().last().pose(),x,y,xx,yy,hover==edge.storage()||hover==edge.resource()?0xff358bae:0xffafc9d9);drawn++;
        }
        if(drawn>0)com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(lines.buildOrThrow());else lines.build();
        com.mojang.blaze3d.systems.RenderSystem.enableCull();com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        for(int i=0;i<displayed.nodes().size();i++){
            var node=displayed.nodes().get(i);var at=layout.position(i);int x=sx(at[0]),y=sy(at[1]);int half=Math.max(9,(int)((node.storage()?27:20)*zoom));
            if(x+half<0||x-half>width||y+half<52||y-half>height-24)continue;
            g.fill(x-half,y-half,x+half,y+half,hover==i?0xff3e9abd:node.storage()?0xff6b9db8:TimePlanningSkin.LINE);
            g.fill(x-half+1,y-half+1,x+half-1,y+half-1,TimePlanningSkin.PANEL);
            int icon=Math.max(12,(int)((node.storage()?26:20)*Math.min(1.5,zoom)));
            TimePlanningSkin.item(g,node.icon(),x-icon/2,y-icon/2,icon);
            if(zoom>=.55)TimePlanningSkin.center(g,node.icon().getDisplayName(),x-half-22,y+half+3,half*2+44,TimePlanningSkin.INK,.7f);
        }
        g.disableScissor();g.fill(0,0,width,52,TimePlanningSkin.PANEL);g.fill(0,51,width,52,TimePlanningSkin.LINE);
        TimePlanningSkin.label(g,title,14,12,TimePlanningSkin.INK,1.2f,width-180);
        long stores=displayed.nodes().stream().filter(StorageGraph.Node::storage).count();
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.sympathetic.count",stores,displayed.nodes().size()-stores,displayed.links().size()),14,33,TimePlanningSkin.MUTED,.8f,width-180);
        button(g,width-160,"fit",mx,my);button(g,width-108,"reset",mx,my);button(g,width-56,"close",mx,my);
        g.fill(0,height-24,width,height,TimePlanningSkin.PANEL);
        TimePlanningSkin.label(g,Component.translatable("gui.ae2ts.sympathetic."+(!displayed.online()?"offline":displayed.truncated()?"limited":"help")),12,height-16,TimePlanningSkin.MUTED,.8f,width-24);
        if(displayed.nodes().isEmpty())TimePlanningSkin.center(g,Component.translatable("gui.ae2ts.sympathetic."+(displayed.online()?"empty":"waiting")),16,height/2,width-32,TimePlanningSkin.MUTED,1);
        if(hover>=0){
            var node=displayed.nodes().get(hover);var tooltip=new ArrayList<Component>();
            if(node.storage()){tooltip.add(node.icon().getDisplayName());tooltip.add(Component.literal(node.location()));}
            else{
                tooltip.addAll(AEKeyRendering.getTooltip(node.icon()));
                java.math.BigInteger total=java.math.BigInteger.ZERO;int count=0;
                for(var edge:displayed.links())if(edge.resource()==hover){total=total.add(java.math.BigInteger.valueOf(edge.amount()));count++;}
                tooltip.add(Component.translatable("gui.ae2ts.sympathetic.amount",total.toString(),count));
            }
            tooltip.add(Component.translatable("gui.ae2ts.sympathetic.drag"));g.renderTooltip(font,tooltip,Optional.empty(),mx,my);
        }
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;
        if(y>=12&&y<36){if(x>=width-56&&x<width-10){clickSound();onClose();return true;}
            if(x>=width-108&&x<width-62){clickSound();layout.reset();fit();return true;}
            if(x>=width-160&&x<width-114){clickSound();fit();return true;}}
        if(!inCanvas(x,y))return true;
        dragged=hit(x,y);panning=dragged<0;return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(button!=0)return false;
        if(dragged>=0){layout.move(dragged,dx/zoom,dy/zoom);return true;}
        if(panning){panX+=dx;panY+=dy;return true;}return false;
    }
    @Override public boolean mouseReleased(double x,double y,int button){dragged=-1;panning=false;return true;}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(!inCanvas(x,y))return false;
        double old=zoom;zoom=Math.clamp(zoom*Math.pow(1.12,dy),.04,3);
        panX=(panX-(x-width/2.0))*(zoom/old)+(x-width/2.0);
        panY=(panY-(y-(height+44)/2.0))*(zoom/old)+(y-(height+44)/2.0);return true;
    }
    @Override public void resize(Minecraft client,int width,int height){super.resize(client,width,height);fit();}
}
