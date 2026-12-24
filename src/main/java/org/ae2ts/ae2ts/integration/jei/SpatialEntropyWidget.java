package org.ae2ts.ae2ts.integration.jei;

import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.spatial.*;
import com.mojang.math.Axis;

public final class SpatialEntropyWidget implements IRecipeWidget,IJeiGuiEventListener {
    public static final int WIDTH=360,HEIGHT=238;
    private static final int VX=8,VY=62,VW=222,VH=143,RX=238;
    private static final int INK=0xffe3edf8,MUTED=0xff9baecc,CYAN=0xffb6edf2,GOLD=0xffe8d7a1;
    private record Face(BlockPos pos,BakedQuad quad,float shade){}
    private final List<Map.Entry<Block,Integer>> materials=new ArrayList<>(SpatialStructure.materials().entrySet());
    private List<Face> faces;
    private boolean core,layers,rotating;
    private int layer;
    private float yaw=35,pitch=18,zoom=1,panX,panY;
    private long lastTime=System.nanoTime();
    private static Component text(String key,Object... args){return Component.translatable("jei.ae2ts.spatial."+key,args);}
    @Override public ScreenPosition getPosition(){return new ScreenPosition(0,0);}
    @Override public ScreenRectangle getArea(){return new ScreenRectangle(0,0,WIDTH,HEIGHT);}
    @Override public ScreenRectangle getScreenRectangle(){return getArea();}
    private record Control(int x,int w,Component label,boolean active){}
    private List<Control> controls(){return List.of(
        new Control(8,24,Component.literal("↺"),false),new Control(35,24,Component.literal(rotating?"Ⅱ":"▶"),rotating),
        new Control(62,44,text("core"),core),new Control(109,38,text("layer"),layers),
        new Control(150,18,Component.literal("−"),false),new Control(171,36,Component.literal(layers?"Y "+layer:"Y —"),layers),
        new Control(210,20,Component.literal("+"),false));}
    @Override public void drawWidget(GuiGraphics g,double mx,double my){
        var mc=Minecraft.getInstance();var font=mc.font;
        g.fill(0,0,WIDTH,HEIGHT,0xff111827);g.fill(0,0,3,24,0xff989be0);
        g.drawString(font,Component.translatable("gui.ae2ts.spatial.title"),10,7,INK,false);
        String size="95 × 69 × 95";
        g.drawString(font,size,WIDTH-8-font.width(size),7,MUTED,false);
        g.fill(8,22,WIDTH-8,23,0xff39445e);g.fill(8,28,WIDTH-8,56,0xff202c40);
        g.renderItem(new ItemStack(AccessPortRegistration.SPATIAL_GEOMETRY.item().get()),13,34);
        g.drawString(font,text("main_core"),34,31,CYAN,false);
        g.drawString(font,AccessPortRegistration.SPATIAL_GEOMETRY.block().get().getName(),34,43,INK,false);
        {
            g.fill(VX,VY,VX+VW,VY+VH,0xff0b1120);drawStructure(g);
            g.fill(VX,191,VX+VW,205,0xff0b1120);
            g.drawString(font,text("height_line",SpatialStructure.referenceGroundHeight()),8,194,CYAN,false);
            g.drawString(font,text("materials"),RX,65,CYAN,false);
            int y=80;
            for(var entry:materialRows()){
                g.fill(RX,y,WIDTH-8,y+19,0xff202b41);g.renderItem(new ItemStack(entry.getKey()),RX+3,y+1);
                g.drawString(font,font.plainSubstrByWidth(entry.getKey().getName().getString(),88),RX+22,y+1,INK,false);
                g.drawString(font,"× "+entry.getValue(),RX+22,y+10,MUTED,false);y+=20;
            }
            if(core){g.drawString(font,text("example"),VX+5,VY+5,GOLD,false);g.drawString(font,text("example_note"),VX+5,VY+18,MUTED,false);}
            g.drawString(font,text("modules_separate"),RX,200,MUTED,false);
        }
        for(var c:controls()){
            g.fill(c.x,209,c.x+c.w,224,c.active?0xff333b61:0xff1a2439);
            g.drawString(font,c.label,c.x+(c.w-font.width(c.label))/2,212,c.active?CYAN:MUTED,false);
        }
        g.drawString(font,text("controls"),8,229,MUTED,false);
    }
    private List<Map.Entry<Block,Integer>> materialRows(){var rows=new ArrayList<Map.Entry<Block,Integer>>();rows.add(Map.entry(AccessPortRegistration.SPATIAL_GEOMETRY.block().get(),1));rows.addAll(materials);rows.add(Map.entry(AeUnitRegistration.SPACETIME_PATTERN.block().get(),68));return rows;}
    private void prepareFaces(){
        if(faces!=null)return;
        faces=new ArrayList<>();var cells=new HashMap<BlockPos,Block>();
        if(!core)for(var cell:SpatialStructure.cells())if(!layers||cell.offset().getY()==layer)cells.put(cell.offset(),cell.block());
        for(var offset:SpatialStructure.patternOffsets())if(!layers||offset.getY()==layer)cells.put(offset,AeUnitRegistration.SPACETIME_PATTERN.block().get());
        if(core)for(var cell:SpatialStructure.optionalCells())if(!layers||cell.offset().getY()==layer)cells.put(cell.offset(),cell.block());
        if(!layers||layer==0)cells.put(BlockPos.ZERO,AccessPortRegistration.SPATIAL_GEOMETRY.block().get());
        net.minecraft.world.level.BlockGetter neighborhood=new net.minecraft.world.level.BlockGetter(){
            public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){return cells.getOrDefault(p,net.minecraft.world.level.block.Blocks.AIR).defaultBlockState();}
            public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
            public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
            public int getMinBuildHeight(){return -47;}
            public int getHeight(){return 95;}
        };
        var mc=Minecraft.getInstance();var random=RandomSource.create(42);
        for(var entry:cells.entrySet()){
            var pos=entry.getKey();var state=entry.getValue().defaultBlockState();var model=mc.getBlockRenderer().getBlockModel(state);
            var data=model instanceof org.ae2ts.ae2ts.block.client.ConstraintCubeClient.ConnectedModel connected?connected.connections(neighborhood,pos,state,ModelData.EMPTY):ModelData.EMPTY;
            for(var direction:Direction.values()){
                if(cells.containsKey(pos.relative(direction)))continue;
                float shade=direction==Direction.UP?1:direction==Direction.DOWN?.65f:direction.getAxis()==Direction.Axis.X?.88f:.76f;
                random.setSeed(42);for(var quad:model.getQuads(state,direction,random,data,RenderType.solid()))faces.add(new Face(pos,quad,shade));
            }
            random.setSeed(42);for(var quad:model.getQuads(state,null,random,data,RenderType.solid()))faces.add(new Face(pos,quad,1));
        }
    }
    private void drawStructure(GuiGraphics g){
        prepareFaces();long now=System.nanoTime();if(rotating)yaw+=(now-lastTime)/1e9f*12;lastTime=now;
        g.flush();var clipMin=g.pose().last().pose().transformPosition(new org.joml.Vector3f(VX+1,VY+1,0));
        var clipMax=g.pose().last().pose().transformPosition(new org.joml.Vector3f(VX+VW-1,VY+VH-1,0));
        g.enableScissor(Mth.floor(clipMin.x),Mth.floor(clipMin.y),Mth.ceil(clipMax.x),Mth.ceil(clipMax.y));
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();com.mojang.blaze3d.platform.Lighting.setupForFlatItems();
        float fogStart=com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(),fogEnd=com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(1000000);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(1000001);
        var poses=g.pose();poses.pushPose();poses.translate(VX+VW*.5+panX,VY+VH*.5+panY,250);
        float scale=(core?12:85f/SpatialStructure.SIZE)*zoom;poses.scale(scale,-scale,scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));poses.mulPose(Axis.YP.rotationDegrees(yaw));poses.translate(core?-.5:0,layers?-layer-.5:core?-.5:0,core?-.5:0);
        var marker=poses.last().pose().transformPosition(new org.joml.Vector3f(.5f,.5f,.5f));
        var type=RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
        for(var face:faces){poses.pushPose();poses.translate(face.pos.getX(),face.pos.getY(),face.pos.getZ());
            g.bufferSource().getBuffer(type).putBulkData(poses.last(),face.quad,face.shade,face.shade,face.shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);poses.popPose();}
        g.bufferSource().endBatch();poses.popPose();com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(fogStart);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd);
        g.pose().last().pose().invert(new org.joml.Matrix4f()).transformPosition(marker);
        if((!layers||layer==0)&&marker.x>VX&&marker.x<VX+VW-40&&marker.y>VY+16&&marker.y<VY+VH-12){
            g.pose().pushPose();g.pose().translate(0,0,500);g.renderOutline((int)marker.x-3,(int)marker.y-3,7,7,CYAN);
            g.drawString(Minecraft.getInstance().font,text("main_core"),(int)marker.x+8,(int)marker.y-4,CYAN,false);g.flush();g.pose().popPose();
        }
        g.disableScissor();
        if(layers)g.drawString(Minecraft.getInstance().font,"Y = "+layer,VX+5,VY+18,CYAN,false);
    }
    @Override public void getTooltip(ITooltipBuilder tooltip,double mx,double my){
        if(mx>=RX&&mx<WIDTH-8&&my>=80&&my<200){int index=(int)(my-80)/20;var rows=materialRows();if(index<rows.size()){var row=rows.get(index);tooltip.add(row.getKey().getName());tooltip.add(Component.literal("× "+row.getValue()));}}
        if(mx>=62&&mx<106&&my>=209&&my<224)tooltip.add(text("example_detail"));
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0)return false;
        var buttons=controls();
        for(int i=0;i<buttons.size();i++){var c=buttons.get(i);if(x<c.x||x>=c.x+c.w||y<209||y>=224)continue;
            switch(i){
                case 0->{yaw=35;pitch=18;zoom=1;panX=panY=0;}
                case 1->{rotating=!rotating;lastTime=System.nanoTime();}
                case 2->{core=!core;layer=0;layers=false;zoom=1;panX=panY=0;faces=null;}
                case 3->{layers=!layers;faces=null;}
                case 4->{layers=true;layer=Math.max(core?-3:SpatialStructure.MIN_OFFSET,layer-1);faces=null;}
                case 6->{layers=true;layer=Math.min(core?3:SpatialStructure.MAX_OFFSET,layer+1);faces=null;}
                default->{return false;}
            }return true;
        }return false;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(x<VX||x>=VX+VW||y<VY||y>=VY+VH)return false;
        if(button==2||(button==0&&Screen.hasShiftDown())){panX+=dx;panY+=dy;}
        else if(button==0){yaw+=dx*.7f;pitch=Mth.clamp(pitch+(float)dy*.7f,-80,80);}else return false;return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(x<VX||x>=VX+VW||y<VY||y>=VY+VH)return false;zoom=Mth.clamp(zoom*(float)Math.pow(1.12,vertical),.35f,4);return true;
    }
}



