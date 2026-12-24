package org.ae2ts.ae2ts.integration.jei;

import java.util.*;
import com.mojang.math.Axis;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure;

public final class TimeCollapseStructureWidget implements IRecipeWidget,IJeiGuiEventListener {
    public static final int WIDTH=360,HEIGHT=238;
    private record Face(BlockPos pos,BakedQuad quad,float shade) {}
    private List<Face> faces;
    private int layer=-4;
    private float yaw=145,pitch=22,zoom=1;
    private static Component text(String key){return Component.translatable("jei.ae2ts.collapse."+key);}
    @Override public ScreenPosition getPosition(){return new ScreenPosition(0,0);}
    @Override public ScreenRectangle getArea(){return new ScreenRectangle(0,0,WIDTH,HEIGHT);}
    @Override public ScreenRectangle getScreenRectangle(){return getArea();}
    @Override public void drawWidget(GuiGraphics g,double mx,double my){
        var font=Minecraft.getInstance().font;
        g.fill(0,0,WIDTH,HEIGHT,0xff111827);g.drawString(font,text("title"),8,8,0xffe3edf8,false);
        g.drawString(font,"7 × 7 × 7",280,8,0xffb6edf2,false);g.fill(8,23,352,24,0xff39445e);
        drawModel(g);
        g.drawString(font,text("materials"),239,29,0xffb6edf2,false);
        int y=42;
        for(var material:TimeCollapsePortalStructure.materials().entrySet()){
            int lineY=y;
            for(var line:font.split(material.getKey().getName(),90)){g.drawString(font,line,261,lineY,0xffe3edf8,false);lineY+=10;}
            y+=35;
        }
        g.drawString(font,text("activate"),262,128,0xffe3edf8,false);
        g.drawString(font,text("close"),262,165,0xffe3edf8,false);
        g.drawString(font,text("height"),8,194,0xffb6edf2,false);
        String[] labels={"↺","−",layer==-4?text("all").getString():"Y "+layer,"+"};
        int[] xs={8,86,116,180},ws={68,24,58,24};
        for(int i=0;i<xs.length;i++){
            g.fill(xs[i],207,xs[i]+ws[i],223,0xff24334a);
            g.drawString(font,labels[i],xs[i]+(ws[i]-font.width(labels[i]))/2,211,0xffb6edf2,false);
        }
        g.drawString(font,text("controls"),8,228,0xff9baecc,false);
    }
    private void prepare(){
        if(faces!=null)return;faces=new ArrayList<>();var offsets=new HashSet<BlockPos>();
        for(var pos:TimeCollapsePortalStructure.OFFSETS)if(layer==-4||pos.getY()==layer)offsets.add(pos);
        var mc=Minecraft.getInstance();var random=RandomSource.create(42);
        for(var pos:offsets){
            var state=TimeCollapsePortalStructure.expected(pos);var model=mc.getBlockRenderer().getBlockModel(state);
            for(var direction:Direction.values()){
                if(offsets.contains(pos.relative(direction)))continue;
                float shade=direction==Direction.UP?1:direction==Direction.DOWN?.65f:direction.getAxis()==Direction.Axis.X?.88f:.76f;
                random.setSeed(42);
                for(var quad:model.getQuads(state,direction,random))faces.add(new Face(pos,quad,shade));
            }
            random.setSeed(42);for(var quad:model.getQuads(state,null,random))faces.add(new Face(pos,quad,1));
        }
    }
    private void drawModel(GuiGraphics g){
        prepare();g.flush();
        var min=g.pose().last().pose().transformPosition(new org.joml.Vector3f(8,28,0));
        var max=g.pose().last().pose().transformPosition(new org.joml.Vector3f(228,191,0));
        g.enableScissor(Mth.floor(min.x),Mth.floor(min.y),Mth.ceil(max.x),Mth.ceil(max.y));
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
        var poses=g.pose();poses.pushPose();poses.translate(119,108,250);float scale=17*zoom;poses.scale(scale,-scale,scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));poses.mulPose(Axis.YP.rotationDegrees(yaw));poses.translate(-.5,-.5,-.5);
        com.mojang.blaze3d.platform.Lighting.setupForFlatItems();
        float start=com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(),end=com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(1000000);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(1000001);
        var type=RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
        for(var face:faces){poses.pushPose();poses.translate(face.pos.getX(),face.pos.getY(),face.pos.getZ());
            g.bufferSource().getBuffer(type).putBulkData(poses.last(),face.quad,face.shade,face.shade,face.shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);poses.popPose();}
        g.bufferSource().endBatch(type);poses.popPose();com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(start);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(end);g.disableScissor();
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0||y<207||y>=223)return false;
        if(x>=8&&x<76){yaw=145;pitch=22;zoom=1;layer=-4;}
        else if(x>=86&&x<110)layer=layer<=-3?3:layer-1;
        else if(x>=116&&x<174)layer=-4;
        else if(x>=180&&x<204)layer=layer>=3?-3:layer+1;
        else return false;
        faces=null;return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(button!=0||x<8||x>=228||y<28||y>=191)return false;yaw+=dx*.7f;pitch=Mth.clamp(pitch+(float)dy*.7f,-80,80);return true;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(x<8||x>=228||y<28||y>=191)return false;zoom=Mth.clamp(zoom*(float)Math.pow(1.12,vertical),.5f,2);return true;}
}
