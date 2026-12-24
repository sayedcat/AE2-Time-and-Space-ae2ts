package org.ae2ts.ae2ts.integration.jei;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.AccessPortRegistration;
import org.ae2ts.ae2ts.block.TimeCubeAssembly;
import org.ae2ts.ae2ts.block.TimeCoreAssembly;
import org.ae2ts.ae2ts.block.FieldFoundationRegistration;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import com.mojang.math.Axis;

public final class RecursiveTimeEntropyWidget implements IRecipeWidget, IJeiGuiEventListener {
    public static final int WIDTH=360, HEIGHT=238;
    private static final int VX=8, VY=62, VW=222, VH=143, RX=238;
    private record Face(BlockPos pos, BakedQuad quad, float shade) {}
    private final List<Map.Entry<Block,Integer>> materials = new ArrayList<>(RecursiveTimeEntropyBlueprint.materials().entrySet());
    private List<Face> faces;
    private float yaw=35, pitch=18, zoom=1, panX, panY;
    private boolean rotating, showCore=false, layers;
    private int layer=0;
    private int layerCount(){return 121;}
    private float centerY(){return 0;}
    private BlockPos selected;
    private org.joml.Matrix4f inverseView;
    private long lastTime=System.nanoTime();

    @Override public ScreenPosition getPosition() { return new ScreenPosition(0,0); }
    @Override public ScreenRectangle getArea() { return new ScreenRectangle(0,0,WIDTH,HEIGHT); }
    @Override public ScreenRectangle getScreenRectangle() { return getArea(); }

    private static Component text(String key,Object... args) { return Component.translatable("jei.ae2ts.array."+key,args); }
    private static final int INK=0xFFE3EDF8, MUTED=0xFF9BAECC, CYAN=0xFFB6EDF2, VIOLET=0xFF989BE0, GOLD=0xFFE8D7A1;
    private record Control(int x,int y,int width,Component label,boolean active) {}
    private List<Control> controls() {
        return List.of(new Control(8,209,27,Component.literal("↺"),false),
                new Control(38,209,27,Component.literal(rotating?"Ⅱ":"▶"),rotating),
                new Control(68,209,42,Component.literal("121×121"),false),
                new Control(113,209,38,text("layer"),layers),
                new Control(154,209,18,Component.literal("−"),false),
                new Control(175,209,34,Component.literal(layers?"Y "+(layer-60):"Y —"),layers),
                new Control(212,209,18,Component.literal("+"),false));
    }
    private void button(GuiGraphics g,Control c) {
        g.fill(c.x,c.y,c.x+c.width,c.y+15,c.active?0xFF333B61:0xFF1A2439);
        g.fill(c.x,c.y+14,c.x+c.width,c.y+15,c.active?VIOLET:0xFF45516C);
        var font=Minecraft.getInstance().font;
        g.drawString(font,c.label,c.x+(c.width-font.width(c.label))/2,c.y+3,c.active?CYAN:MUTED,false);
    }
    @Override public void drawWidget(GuiGraphics g,double mx,double my) {
        var mc=Minecraft.getInstance(); var font=mc.font;
        g.fill(0,0,WIDTH,HEIGHT,0xFF111827);
        g.fill(0,0,3,24,VIOLET);
        g.drawString(font,"AE2TS / ",10,6,VIOLET,false);
        g.drawString(font,text("title"),59,6,INK,false);
        g.drawString(font,"121 × 121 × 16",WIDTH-font.width("121 × "+layerCount()+" × 121")-8,7,MUTED,false);
        g.fill(8,22,WIDTH-8,23,0xFF39445E);
        g.fill(8,28,WIDTH-8,56,0xFF202C40);
        g.fill(8,28,10,56,CYAN);
        g.renderItem(new ItemStack(AccessPortRegistration.TIME_CUBE.block().get()),15,33);
        g.drawString(font,text("main_core"),37,31,CYAN,false);
        g.drawString(font,new ItemStack(AccessPortRegistration.TIME_CUBE.block().get()).getHoverName(),37,43,INK,false);
        g.fill(VX,VY,VX+VW,VY+VH,0xFF0B1120);
        // Quiet crystalline corner marks instead of a vanilla framed panel.
        for(int x: new int[]{VX,VX+VW-9}) {
            g.fill(x,VY,x+9,VY+1,VIOLET);g.fill(x,VY+VH-1,x+9,VY+VH,VIOLET);
        }
        g.fill(VX,VY,VX+1,VY+8,VIOLET);g.fill(VX+VW-1,VY,VX+VW,VY+8,VIOLET);
        g.fill(RX,79,WIDTH-8,224,0xFF192235);
        drawStructure(g);
        g.fill(VX,191,VX+VW,205,0xFF0B1120);
        g.drawString(font,Component.translatable("jei.ae2ts.array.new_extent"),8,194,CYAN,false);
        g.drawString(font,text("materials"),RX+4,65,CYAN,false);
        g.fill(RX,76,WIDTH-8,77,0xFF45516C);
        drawMaterials(g,mx,my);
        for(var control:controls())button(g,control);
        g.drawString(font,text("controls"),8,229,MUTED,false);
    }

    private List<Map.Entry<Block,Integer>> materialRows() {
        List<Map.Entry<Block,Integer>> rows=new ArrayList<>();
        rows.add(Map.entry(AccessPortRegistration.TIME_CUBE.block().get(),1));
        rows.addAll(materials);return rows;
    }
    private void drawMaterials(GuiGraphics g,double mx,double my) {
        var font=Minecraft.getInstance().font;int y=80;
        for(var row:materialRows()) {
            var stack=new ItemStack(row.getKey());
            boolean main=row.getKey()==AccessPortRegistration.TIME_CUBE.block().get();
            boolean hit=mx>=RX && mx<WIDTH-8 && my>=y && my<y+17;
            g.fill(RX+2,y,WIDTH-10,y+16,hit?0xFF35415F:main?0xFF273D50:0xFF202B41);
            g.renderItem(stack,RX+4,y+1);
            g.drawString(font,font.plainSubstrByWidth(stack.getHoverName().getString(),86),RX+23,y+1,main?CYAN:INK,false);
            g.drawString(font,main?text("main_count"):Component.literal("× "+row.getValue()),RX+23,y+10,main?GOLD:MUTED,false);
            y+=17;
        }
        
    }
    private void prepareFaces() {
        if(faces!=null)return;
        faces=new ArrayList<>();
        Map<BlockPos,Block> cells=new HashMap<>();
        for(var cell:RecursiveTimeEntropyBlueprint.cells(AccessPortRegistration.TIME_CUBE.block().get().defaultBlockState())) if(!layers||cell.offset().getY()==layer-60) cells.put(cell.offset(),cell.block());
        if(!layers||layer==60)cells.put(BlockPos.ZERO,AccessPortRegistration.TIME_CUBE.block().get());
        var mc=Minecraft.getInstance();
        for(var entry:cells.entrySet()) {
            var pos=entry.getKey();var state=entry.getValue().defaultBlockState();
            var model=mc.getBlockRenderer().getBlockModel(state);
            for(Direction direction:Direction.values()) {
                if(cells.containsKey(pos.relative(direction)))continue;
                float shade=direction==Direction.UP?1:direction==Direction.DOWN?.65f:direction.getAxis()==Direction.Axis.X?.88f:.76f;
                for(var quad:model.getQuads(state,direction,RandomSource.create(42),ModelData.EMPTY,RenderType.solid()))
                    faces.add(new Face(pos,quad,shade));
            }
            for(var quad:model.getQuads(state,null,RandomSource.create(42),ModelData.EMPTY,RenderType.solid())) faces.add(new Face(pos,quad,1));
        }
    }
    private void drawStructure(GuiGraphics g) {
        prepareFaces();
        long now=System.nanoTime();
        if(rotating)yaw+=(now-lastTime)/1e9f*12;
        lastTime=now;
        g.flush();
        // GuiGraphics scissor coordinates are absolute, unlike the translated pose
        // used by JEI layouts. Transform both corners to avoid clipping the base.
        var clipMin=g.pose().last().pose().transformPosition(new org.joml.Vector3f(VX+1,VY+1,0));
        var clipMax=g.pose().last().pose().transformPosition(new org.joml.Vector3f(VX+VW-1,VY+VH-1,0));
        g.enableScissor(Mth.floor(clipMin.x),Mth.floor(clipMin.y),Mth.ceil(clipMax.x),Mth.ceil(clipMax.y));
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
        com.mojang.blaze3d.platform.Lighting.setupForFlatItems();
        float fogStart=com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart();
        float fogEnd=com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(1000000);
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(1000001);
        var poses=g.pose();poses.pushPose();
        poses.translate(VX+VW*.5+panX,VY+VH*.5+panY,250);
        float scale=.72f*zoom;
        poses.scale(scale,-scale,scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));
        poses.mulPose(Axis.YP.rotationDegrees(yaw));
        poses.translate(0,layers?-(layer-60):-centerY(),0);
        var portMarker=poses.last().pose().transformPosition(new org.joml.Vector3f(.5f,.5f,.5f));

        // Input delivered by JEI is relative to the widget; remove the outer
        // layout translation before inverting the model-view matrix for picking.
        inverseView=new org.joml.Matrix4f().translation((float)(VX+VW*.5+panX),(float)(VY+VH*.5+panY),250)
                .scale(scale,-scale,scale).rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(yaw))
                .translate(0,layers?-(layer-60):-centerY(),0).invert();
        var type=RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
        for(var face:faces) {
            poses.pushPose();poses.translate(face.pos.getX(),face.pos.getY(),face.pos.getZ());
            var consumer=g.bufferSource().getBuffer(type);
            boolean highlight=face.pos.equals(selected);
            consumer.putBulkData(poses.last(),face.quad,highlight?.55f:face.shade,highlight?1:face.shade,highlight?.85f:face.shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
        g.bufferSource().endBatch();
        // The upper cube is a reference overlay. The time access port is the main controller.

        poses.popPose();
        g.bufferSource().endBatch();
        com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(fogStart);
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(fogEnd);
        // Recover widget-local coordinates after the structure pose is restored.
        g.pose().last().pose().invert(new org.joml.Matrix4f()).transformPosition(portMarker);
        if((!layers||layer==60)&&portMarker.x>VX+3&&portMarker.x<VX+VW-3&&portMarker.y>VY+3&&portMarker.y<VY+VH-15) {
            g.pose().pushPose();g.pose().translate(0,0,500);
            int px=(int)portMarker.x,py=(int)portMarker.y;
            g.renderOutline(px-3,py-3,7,7,CYAN);
            int lx=Math.min(px+10,VX+VW-55),ly=Math.max(VY+17,py-12);
            g.fill(Math.min(px+3,lx),py,Math.max(px+4,lx),py+1,CYAN);
            g.fill(lx,Math.min(py,ly),lx+1,Math.max(py,ly)+1,CYAN);
            g.fill(lx+1,ly-6,lx+37,ly+7,0xEE17283C);
            g.drawString(Minecraft.getInstance().font,text("main_core"),lx+3,ly-4,CYAN,false);
            g.flush();g.pose().popPose();
        }
        g.disableScissor();
        if(layers)g.drawString(Minecraft.getInstance().font,"Y "+(layer+1)+" / "+layerCount(),VX+6,VY+6,0xFFE5EEF4,false);
        if(selected!=null){
            var block=RecursiveTimeEntropyBlueprint.cells().stream().filter(c->c.offset().equals(selected)).map(RecursiveTimeEntropyBlueprint.Cell::block)
                    .findFirst().orElseGet(()->Math.abs(selected.getX())<=3&&Math.abs(selected.getY()-TimeCoreAssembly.CENTER_Y)<=3&&Math.abs(selected.getZ())<=3
                            ?TimeCubeAssembly.referenceBlock(selected.getX(),selected.getY()-TimeCoreAssembly.CENTER_Y,selected.getZ())
                            :AccessPortRegistration.TIME_CUBE.block().get());
            var label=new ItemStack(block).getHoverName().getString()+" ("+selected.toShortString()+")";
            g.drawString(Minecraft.getInstance().font,Minecraft.getInstance().font.plainSubstrByWidth(label,VW-12),VX+6,VY+VH-13,0xFFE5EEF4,false);
        }
    }
    @Override public void getTooltip(ITooltipBuilder tooltip,double mx,double my) {
        if(mx>=RX&&mx<WIDTH-8&&my>=80&&my<216) {
            int index=(int)(my-80)/17;
            if(index<0||index>=materialRows().size())return;
            var row=materialRows().get(index);
            tooltip.add(new ItemStack(row.getKey()).getHoverName());
            tooltip.add(index==0?text("main_core"):Component.literal("× "+row.getValue()));
        }
        
        if(mx>=235&&my>=28&&my<56)tooltip.add(text("distance"));
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(button!=0)return false;
        var buttons=controls();
        for(int i=0;i<buttons.size();i++) {
            var c=buttons.get(i);
            if(x<c.x||x>=c.x+c.width||y<c.y||y>=c.y+15)continue;
            switch(i) {
                case 0 -> {yaw=35;pitch=18;zoom=1;panX=panY=0;selected=null;}
                case 1 -> rotating=!rotating;
                case 2 -> {return true;}
                case 3 -> {layers=!layers;faces=null;}
                case 4 -> {layers=true;layer=Math.max(0,layer-1);faces=null;}
                case 6 -> {layers=true;layer=Math.min(layerCount()-1,layer+1);faces=null;}
                default -> {return false;}
            }
            return true;
        }
        if(x>=VX&&x<VX+VW&&y>=VY&&y<VY+VH){pick(x,y);return true;}
        return false;
    }
    private void pick(double x,double y){
        if(inverseView==null)return;
        var start=inverseView.transformPosition(new org.joml.Vector3f((float)x,(float)y,1000));
        var end=inverseView.transformPosition(new org.joml.Vector3f((float)x,(float)y,-1000));
        var a=new net.minecraft.world.phys.Vec3(start.x,start.y,start.z);
        var b=new net.minecraft.world.phys.Vec3(end.x,end.y,end.z);
        double nearest=Double.MAX_VALUE;selected=null;
        for(var pos:faces.stream().map(Face::pos).distinct().toList()){
            var hit=new net.minecraft.world.phys.AABB(pos).clip(a,b);
            if(hit.isPresent()&&hit.get().distanceToSqr(a)<nearest){nearest=hit.get().distanceToSqr(a);selected=pos;}
        }
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if(x<VX||x>=VX+VW||y<VY||y>=VY+VH)return false;
        if(button==2||(button==0&&Screen.hasShiftDown())){panX+=dx;panY+=dy;}
        else if(button==0){yaw+=dx*.7f;pitch=Mth.clamp(pitch+(float)dy*.7f,-80,80);}
        else return false;
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical) {
        if(x<VX||x>=VX+VW||y<VY||y>=VY+VH)return false;
        zoom=Mth.clamp(zoom*(float)Math.pow(1.12,vertical),.35f,4);return true;
    }
}
