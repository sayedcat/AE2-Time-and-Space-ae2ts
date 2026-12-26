package org.ae2ts.ae2ts.integration.jei;

import java.util.*;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.inputs.IJeiGuiEventListener;
import mezz.jei.api.gui.widgets.IRecipeWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.*;
import net.minecraft.client.renderer.*;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Vector3f;
import com.mojang.blaze3d.vertex.*;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.util.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.hollow.HollowStructure;
import org.ae2ts.ae2ts.hollow.HollowBlueprint;
import com.mojang.math.Axis;

public final class HollowStructureWidget implements IRecipeWidget,IJeiGuiEventListener {
    public static final int WIDTH=360,HEIGHT=238;
    // Keep a single GPU snapshot across JEI page changes. Dragging and zooming only change the pose.
    private static final RenderType TYPE = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
    private static VertexBuffer mesh;
    private static Object bakedModel;
    private static int bakedLayer = -2;
    private static boolean bakedCutaway;
    private static final int ROW_HEIGHT = 19;
    private final float uiScale;

    public HollowStructureWidget() { this(1); }
    private HollowStructureWidget(float uiScale) { this.uiScale = uiScale; }
    public static HollowStructureWidget forJei() { return new HollowStructureWidget(fitScale()); }

    static float fitScale() {
        // Reserve JEI's tabs, header and page controls. Keep the font on whole screen pixels
        // when the user's GUI scale leaves too little height for the full structure panel.
        var window = Minecraft.getInstance().getWindow();
        double fit = Math.min((window.getGuiScaledWidth() - 64.0) / WIDTH,
                (window.getGuiScaledHeight() - 120.0) / HEIGHT);
        double pixels = window.getGuiScale();
        return fit >= 1 ? 1 : (float) Math.max(.5, Math.floor(fit * pixels) / pixels);
    }

    private final HollowBlueprint plan = HollowBlueprint.open();
    private final Matrix4f modelView = new Matrix4f();
    private final Vector3f light0 = new Vector3f(), light1 = new Vector3f();
    private List<java.util.Map.Entry<net.minecraft.world.level.block.Block,Integer>> materials;
    private List<java.util.Map.Entry<net.minecraft.world.level.block.Block,Integer>> materialRows(){
        if(materials==null){var counts=new HashMap<>(HollowStructure.materials());
            materials=counts.entrySet().stream().sorted(java.util.Comparator.comparing(e->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(e.getKey()).toString())).toList();}
        return materials;
    }
    private int layer=-1;
    private boolean cutaway=false;
    private float yaw=35,pitch=22,zoom=1;
    private static Component text(String key,Object... args){return Component.translatable("jei.ae2ts.hollow."+key,args);}
    @Override public ScreenPosition getPosition(){return new ScreenPosition(0,0);}
    @Override public ScreenRectangle getArea(){return new ScreenRectangle(0,0,Mth.ceil(WIDTH*uiScale),Mth.ceil(HEIGHT*uiScale));}
    @Override public ScreenRectangle getScreenRectangle(){return getArea();}
    @Override public void drawWidget(GuiGraphics g,double mx,double my){
        g.pose().pushPose();
        try {
            g.pose().scale(uiScale,uiScale,uiScale);
            drawPanel(g);
        } finally {
            g.pose().popPose();
        }
    }
    private void drawPanel(GuiGraphics g){
        var font=Minecraft.getInstance().font;
        g.fill(0,0,WIDTH,HEIGHT,0xff111827);g.drawString(font,text("title"),8,8,0xffe3edf8,false);
        g.drawString(font,plan.width()+" × "+plan.height()+" × "+plan.width(),252,8,0xffb6edf2,false);
        g.fill(8,23,352,24,0xff39445e);
        {
            drawModel(g);int y=32;
            for(var entry:materialRows()){
                g.renderItem(new ItemStack(entry.getKey()),235,y);
                g.drawString(font,font.plainSubstrByWidth(entry.getKey().getName().getString(),92),255,y,0xffe3edf8,false);
                g.drawString(font,"× "+entry.getValue(),255,y+10,0xff9baecc,false);y+=ROW_HEIGHT;
            }
            g.drawString(font,text("height_line"),8,194,0xffb6edf2,false);
        }
        String[] labels={"↺",text("cutaway").getString(),"−",layer<0?text("all").getString():"Y "+layer,"+"};
        int[] xs={8,38,112,138,195},ws={24,68,20,51,20};
        for(int i=0;i<xs.length;i++){g.fill(xs[i],207,xs[i]+ws[i],223,0xff24334a);g.drawString(font,labels[i],xs[i]+(ws[i]-font.width(labels[i]))/2,211,0xffb6edf2,false);}
        g.drawString(font,text("controls"),8,228,0xff9baecc,false);
    }
    private static net.minecraft.world.level.block.state.BlockState previewState(net.minecraft.world.level.block.Block block){
        var s=block.defaultBlockState();return s.hasProperty(org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlock.SHELL)?s.setValue(org.ae2ts.ae2ts.provider.ConjugatePatternProviderBlock.SHELL,2):s;
    }
    private void prepare(){
        var mc=Minecraft.getInstance();
        var sentinel=mc.getBlockRenderer().getBlockModel(org.ae2ts.ae2ts.block.ConstraintCubeRegistration.SPACE.get().defaultBlockState());
        if(bakedModel==sentinel && layer==bakedLayer && cutaway==bakedCutaway)return;
        var cells=new HashMap<BlockPos,HollowStructure.Cell>();
        for(var cell:HollowStructure.cells()){
            if(cell.block()==Blocks.AIR||(layer>=0&&cell.y()!=layer))continue;
            if(layer<0&&cutaway&&cell.depth()<plan.centerDepth()&&cell.y()>12)continue;
            cells.put(new BlockPos(-cell.x(),cell.y(),cell.depth()),cell);
        }
        var view=new net.minecraft.world.level.BlockGetter(){
            @Override public net.minecraft.world.level.block.state.BlockState getBlockState(BlockPos p){var c=cells.get(p);return c==null?Blocks.AIR.defaultBlockState():previewState(c.block());}
            @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
            @Override public net.minecraft.world.level.block.entity.BlockEntity getBlockEntity(BlockPos p){return null;}
            @Override public int getMinBuildHeight(){return 0;}
            @Override public int getHeight(){return plan.height();}
        };
        var random=RandomSource.create(42);
        var pose=new PoseStack();
        var faces=Direction.values();
        try(var memory=new ByteBufferBuilder(262144)){
            var buffer=new BufferBuilder(memory,TYPE.mode(),TYPE.format());
            for(var entry:cells.entrySet()){
                var pos=entry.getKey();
                var state=previewState(entry.getValue().block());
                var model=mc.getBlockRenderer().getBlockModel(state);
                var data=model instanceof org.ae2ts.ae2ts.block.client.ConstraintCubeClient.ConnectedModel connected
                        ?connected.connections(view,pos,state,ModelData.EMPTY):ModelData.EMPTY;
                if(model instanceof org.ae2ts.ae2ts.provider.ProviderShellClient.ShellModel shell)
                    data=shell.connections(view,pos,state,data);
                pose.pushPose();
                pose.translate(pos.getX(),pos.getY(),pos.getZ());
                for(int i=0;i<=faces.length;i++){
                    var face=i==faces.length?null:faces[i];
                    if(face!=null&&cells.containsKey(pos.relative(face)))continue;
                    float shade=face==null||face==Direction.UP?1:face==Direction.DOWN?.65f:
                            face.getAxis()==Direction.Axis.X?.88f:.76f;
                    random.setSeed(42);
                    for(var quad:model.getQuads(state,face,random,data,RenderType.solid())){
                        buffer.putBulkData(pose.last(),quad,shade,shade,shade,1,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
                    }
                }
                pose.popPose();
            }
            var data=buffer.build();
            if(mesh!=null)mesh.close();
            mesh=null;
            if(data!=null){
                mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);
                try{mesh.bind();mesh.upload(data);}finally{VertexBuffer.unbind();}
            }
            bakedModel=sentinel;
            bakedLayer=layer;
            bakedCutaway=cutaway;
        }
    }
    private void drawModel(GuiGraphics g){
        g.flush();
        prepare();
        if(mesh==null)return;
        var min=g.pose().last().pose().transformPosition(new org.joml.Vector3f(8,28,0));
        var max=g.pose().last().pose().transformPosition(new org.joml.Vector3f(228,192,0));
        g.enableScissor(Mth.floor(min.x),Mth.floor(min.y),Mth.ceil(max.x),Mth.ceil(max.y));
        RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,Minecraft.ON_OSX);
        var poses=g.pose();
        poses.pushPose();
        poses.translate(118,107,250);
        float scale=1.5f*zoom;
        poses.scale(scale,-scale,scale);
        poses.mulPose(Axis.XP.rotationDegrees(pitch));
        poses.mulPose(Axis.YP.rotationDegrees(180+yaw));
        poses.translate(-.5,layer>=0?-layer-.5:-plan.height()*.5,-plan.centerDepth()-.5);
        float start=RenderSystem.getShaderFogStart(),end=RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(1000000);
        RenderSystem.setShaderFogEnd(1000001);
        TYPE.setupRenderState();
        try{
            var shader=RenderSystem.getShader();
            Lighting.setupForFlatItems();
            // The cached normals stay in model space. Move the normal transform to the two
            // GUI lights instead, preserving the original per-vertex lighting while dragging.
            if(shader.LIGHT0_DIRECTION!=null && shader.LIGHT1_DIRECTION!=null){
                RenderSystem.setupShaderLights(shader);
                var normal=poses.last().normal();
                normal.transformTranspose(light0.set(0,shader.LIGHT0_DIRECTION.getFloatBuffer())).normalize();
                normal.transformTranspose(light1.set(0,shader.LIGHT1_DIRECTION.getFloatBuffer())).normalize();
                RenderSystem.setShaderLights(light0,light1);
            }
            mesh.bind();
            modelView.set(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
            mesh.drawWithShader(modelView,RenderSystem.getProjectionMatrix(),shader);
        }finally{
            VertexBuffer.unbind();
            TYPE.clearRenderState();
            Lighting.setupFor3DItems();
            poses.popPose();
            RenderSystem.setShaderFogStart(start);
            RenderSystem.setShaderFogEnd(end);
            g.disableScissor();
        }
    }
    @Override public void getTooltip(ITooltipBuilder tooltip,double mx,double my){
        mx/=uiScale;
        my/=uiScale;
        if(mx>=235&&mx<352&&my>=32&&my<32+materialRows().size()*ROW_HEIGHT){int index=(int)(my-32)/ROW_HEIGHT;var rows=materialRows();if(index<rows.size())tooltip.add(rows.get(index).getKey().getName());}
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        x/=uiScale;
        y/=uiScale;
        if(button!=0||y<207||y>=223)return false;
        if(x>=8&&x<32){yaw=35;pitch=22;zoom=1;cutaway=false;layer=-1;}
        else if(x>=38&&x<106){cutaway=!cutaway;layer=-1;}
        else if(x>=112&&x<132){layer=layer<=0?plan.height()-1:layer-1;}
        else if(x>=138&&x<189){layer=-1;cutaway=false;}
        else if(x>=195&&x<215){layer=layer>=plan.height()-1?0:layer+1;}
        else return false;return true;
    }
    private boolean overModel(double x,double y){
        return x>=8*uiScale && x<228*uiScale && y>=28*uiScale && y<192*uiScale;
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(button!=0||!overModel(x,y))return false;
        yaw+=dx*.7f/uiScale;
        pitch=Mth.clamp(pitch+(float)dy*.7f/uiScale,-80,80);
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(!overModel(x,y))return false;
        zoom=Mth.clamp(zoom*(float)Math.pow(1.12,vertical),.5f,2);
        return true;
    }
}
