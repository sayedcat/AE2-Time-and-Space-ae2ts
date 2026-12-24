package org.ae2ts.ae2ts.integration.jei;

import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.UnificationStructure;
import org.ae2ts.ae2ts.block.PolishedCrystalRegistration;
import com.mojang.math.Axis;

public final class UnificationStructureWidget implements IRecipeWidget,IJeiGuiEventListener {
    public static final int WIDTH=360,HEIGHT=238;
    private record Face(BlockPos pos,BakedQuad quad,float shade,boolean glass){}
    private List<Face> faces;
    private Object modelSentinel;
    private List<java.util.Map.Entry<net.minecraft.world.level.block.Block,Integer>> materials;
    private List<java.util.Map.Entry<net.minecraft.world.level.block.Block,Integer>> materialRows(){
        if(materials==null){var counts=new HashMap<>(UnificationStructure.materials());
            materials=counts.entrySet().stream().sorted(java.util.Comparator.comparing(e->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.getKey()).toString())).toList();}
        return materials;
    }
    private int layer=-1;
    private boolean cutaway=false;
    private float yaw=20,pitch=20,zoom=1;
    private static Component text(String key,Object... args){return Component.translatable("jei.ae2ts.photoelectric."+key,args);}
    @Override public ScreenPosition getPosition(){return new ScreenPosition(0,0);}
    @Override public ScreenRectangle getArea(){return new ScreenRectangle(0,0,WIDTH,HEIGHT);}
    @Override public ScreenRectangle getScreenRectangle(){return getArea();}
    @Override public void drawWidget(GuiGraphics g,double mx,double my){
        var font=Minecraft.getInstance().font;
        g.fill(0,0,WIDTH,HEIGHT,0xff111827);g.drawString(font,Component.literal("核心:离地11格"),8,8,0xffe3edf8,false);
        g.drawString(font,"49格基座 / 17格核心",252,8,0xffb6edf2,false);
        g.fill(8,23,352,24,0xff39445e);
        {
            drawModel(g);int y=32;
            for(var entry:materialRows()){
                g.renderItem(new ItemStack(entry.getKey()),235,y);
                g.drawString(font,font.plainSubstrByWidth(entry.getKey().getName().getString(),92),255,y,0xffe3edf8,false);
                g.drawString(font,"× "+entry.getValue(),255,y+10,0xff9baecc,false);y+=20;
            }
            g.flush();g.pose().pushPose();g.pose().translate(0,0,800);g.fill(8,168,228,198,0xff111827);g.drawString(font,"调度器右键核心搭建基座",8,180,0xffb6edf2,false);g.flush();g.pose().popPose();
            g.fill(8,198,228,199,0xff9baecc);
            
            
            
        }
        String[] labels={"↺",text("cutaway").getString(),"−",layer<0?text("all").getString():"Y "+layer,"+"};
        int[] xs={8,38,112,138,195},ws={24,68,20,51,20};
        for(int i=0;i<xs.length;i++){g.fill(xs[i],207,xs[i]+ws[i],223,0xff24334a);g.drawString(font,labels[i],xs[i]+(ws[i]-font.width(labels[i]))/2,211,0xffb6edf2,false);}
        g.drawString(font,text("controls"),8,228,0xff9baecc,false);
    }
    private static net.minecraft.world.level.block.state.BlockState previewState(net.minecraft.world.level.block.Block block){
        var state=block.defaultBlockState();
        return state.hasProperty(org.ae2ts.ae2ts.block.PhotoelectricIrradiationControllerBlock.FACING)
                ?state.setValue(org.ae2ts.ae2ts.block.PhotoelectricIrradiationControllerBlock.FACING,Direction.SOUTH):state;
    }
    private void prepare(){
        var currentModel=Minecraft.getInstance().getBlockRenderer().getBlockModel(org.ae2ts.ae2ts.block.UnificationSquareControllerRegistration.BLOCK.get().defaultBlockState());
        if(modelSentinel!=currentModel){modelSentinel=currentModel;faces=null;}
        if(faces!=null)return;faces=new ArrayList<>();var cells=new HashMap<BlockPos,UnificationStructure.Cell>();
        for(var cell:UnificationStructure.cells()){
            if(layer>=0&&cell.pos().getY()!=layer)continue;
            if(cutaway&&cell.core()&&(cell.pos().getX()>0||cell.pos().getZ()>0))continue;
            var p=cell.core()?cell.pos().offset(70,0,0):cell.pos();cells.put(p,cell);
        }        var view=new net.minecraft.world.level.BlockGetter(){
            @Override public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){var c=cells.get(p);return c==null?Blocks.AIR.defaultBlockState():previewState(c.block());}
            @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
            @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
            @Override public int getMinBuildHeight(){return -16;}
            @Override public int getHeight(){return 64;}
        };
        var mc=Minecraft.getInstance();var random=RandomSource.create(42);
        for(var entry:cells.entrySet()){
            var pos=entry.getKey();var cell=entry.getValue();var state=previewState(cell.block());
            var model=mc.getBlockRenderer().getBlockModel(state);boolean glass=cell.block()==PolishedCrystalRegistration.GLASS_BLOCK.get();
            var type=glass?RenderType.translucent():RenderType.solid();
            var data=model instanceof org.ae2ts.ae2ts.block.client.ConstraintCubeClient.ConnectedModel connected?connected.connections(view,pos,state,ModelData.EMPTY):ModelData.EMPTY;
            if(model instanceof org.ae2ts.ae2ts.provider.ProviderShellClient.ShellModel shell)data=shell.connections(view,pos,state,data);
            for(var direction:Direction.values()){
                var neighbor=cells.get(pos.relative(direction));
                if(neighbor!=null&&(glass||neighbor.block()!=PolishedCrystalRegistration.GLASS_BLOCK.get()))continue;
                float shade=direction==Direction.UP?1:direction==Direction.DOWN?.65f:direction.getAxis()==Direction.Axis.X?.88f:.76f;
                random.setSeed(42);for(var quad:model.getQuads(state,direction,random,data,type))faces.add(new Face(pos,quad,shade,glass));
            }
            random.setSeed(42);for(var quad:model.getQuads(state,null,random,data,type))faces.add(new Face(pos,quad,1,glass));
        }
    }
    private void drawModel(GuiGraphics g){
        prepare();g.flush();
        var min=g.pose().last().pose().transformPosition(new org.joml.Vector3f(8,28,0));
        var max=g.pose().last().pose().transformPosition(new org.joml.Vector3f(228,166,0));
        g.enableScissor(Mth.floor(min.x),Mth.floor(min.y),Mth.ceil(max.x),Mth.ceil(max.y));
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
        var poses=g.pose();poses.pushPose();poses.translate(119,96,250);float scale=2.15f*zoom;poses.scale(scale,-scale,scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));poses.mulPose(Axis.YP.rotationDegrees(yaw));poses.translate(0,-19,0);
        com.mojang.blaze3d.platform.Lighting.setupForFlatItems();
        float start=com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(),end=com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(1000000);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(1000001);
        for(boolean glass:new boolean[]{false,true}){
            var type=glass?RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS):RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
            var ordered=glass?faces.stream().filter(f->f.glass).sorted(Comparator.comparingDouble(f->depth(f,poses.last().pose()))).toList():faces;
            for(var face:ordered)if(face.glass==glass){poses.pushPose();if(face.pos.getX()>40){poses.translate(0,30,0);poses.mulPose(new org.joml.Quaternionf().setFromNormalized(new org.joml.Matrix4f().set(0.7071068f,0.5773503f,0.4082483f,0,-0.7071068f,0.5773503f,0.4082483f,0,0,0.5773503f,-0.8164966f,0,0,0,0,1)));poses.translate(face.pos.getX()-70-.5,face.pos.getY()-.5,face.pos.getZ()-.5);}else poses.translate(face.pos.getX(),face.pos.getY(),face.pos.getZ());
                g.bufferSource().getBuffer(type).putBulkData(poses.last(),face.quad,face.shade,face.shade,face.shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);poses.popPose();}
            g.bufferSource().endBatch(type);
        }
        poses.popPose();com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(start);com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(end);g.disableScissor();
    }
    private static double depth(Face face,org.joml.Matrix4f pose){
        var v=face.quad.getVertices();int stride=v.length/4;float x=0,y=0,z=0;
        for(int i=0;i<4;i++){x+=Float.intBitsToFloat(v[i*stride]);y+=Float.intBitsToFloat(v[i*stride+1]);z+=Float.intBitsToFloat(v[i*stride+2]);}
        return pose.transformPosition(new org.joml.Vector3f(face.pos.getX()+x/4,face.pos.getY()+y/4,face.pos.getZ()+z/4)).z;
    }
    @Override public void getTooltip(ITooltipBuilder tooltip,double mx,double my){
        if(mx>=235&&mx<352&&my>=32&&my<192){int index=(int)(my-32)/20;var rows=materialRows();if(index<rows.size())tooltip.add(rows.get(index).getKey().getName());}
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0||y<207||y>=223)return false;
        if(x>=8&&x<32){yaw=20;pitch=20;zoom=1;}
        else if(x>=38&&x<106){cutaway=!cutaway;layer=-1;faces=null;}
        else if(x>=112&&x<132){layer=layer<=0?38:layer-1;faces=null;}
        else if(x>=138&&x<189){layer=-1;faces=null;}
        else if(x>=195&&x<215){layer=layer>=38?0:layer+1;faces=null;}
        else return false;return true;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(button!=0||x<8||x>=228||y<28||y>=204)return false;yaw+=dx*.7f;pitch=Mth.clamp(pitch+(float)dy*.7f,-80,80);return true;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(x<8||x>=228||y<28||y>=204)return false;zoom=Mth.clamp(zoom*(float)Math.pow(1.12,vertical),.5f,2);return true;}
}

