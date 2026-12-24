package org.ae2ts.ae2ts;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.block.client.TimeCubeAnimationRenderer;
import org.ae2ts.ae2ts.block.client.TimePolyhedronAnimation;

/** Actual production mesh/material preview without changing or creating a player world. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TimePolyhedronSubcycleClient {
    private static boolean started;
    private static boolean symmetric;
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event){
        var mc=Minecraft.getInstance();
        if(started||!Boolean.getBoolean("ae2ts.polyhedronSubcyclePreview")||mc.getOverlay()!=null||mc.screen==null)return;
        started=true;
        try{
            String materialDir=System.getProperty("ae2ts.polyhedronMaterialDir");
            if(materialDir!=null){
                symmetric=Files.exists(Path.of(materialDir,"symmetric-preview.txt"));
                for(String name:new String[]{"time_polyhedron_surface","time_polyhedron_edge"}){
                    try(var input=Files.newInputStream(Path.of(materialDir,name+".png"))){
                        var image=com.mojang.blaze3d.platform.NativeImage.read(input);
                        mc.getTextureManager().register(net.minecraft.resources.ResourceLocation.parse("ae2ts:textures/entity/"+name+".png"),
                                new net.minecraft.client.renderer.texture.DynamicTexture(image));
                    }
                }
            }
            TimePolyhedronGeometryCheck.main(new String[0]);
            Files.createDirectories(Path.of("frames"));
            mc.setScreen(new Preview());
        }catch(Throwable e){e.printStackTrace();result("FAILED: "+e);mc.stop();}
    }
    private static void result(String text){
        try{Files.writeString(Path.of("subcycle-client-result.txt"),text);}
        catch(java.io.IOException e){throw new RuntimeException(e);}
    }
    private static final class Preview extends Screen {
        int tick;
        Preview(){super(Component.literal("Polyhedron subcycles"));}
        @Override public void render(GuiGraphics g,int mx,int my,float partial){
            try{
                g.fill(0,0,width,height,0xff172638);
                g.drawCenteredString(font,"RECURSIVE TIME ENTROPY ARRAY",width/2,12,0xe5edf3);
                g.drawCenteredString(font,"SUB-ANIMATION DIRECTLY EVOLVES INTO THE NEXT SHAPE",width/2,26,0x9ab9cb);
                // Actual meshes: held source and its integrated evolution into the next shape.
                double local=Math.min(tick,119)*10.0/119;
                String[] names={"TETRA","CUBE","OCTA","DODECA"};
                for(int shape=0;shape<4;shape++)for(int row=0;row<(symmetric?3:2);row++){
                    int x=width*(2*shape+1)/8,y=symmetric?(int)(height*(row==0?.27:row==1?.59:.84)):(row==0?height/3:height*3/4);
                    var frame=TimePolyhedronAnimation.sampleCached(6+shape*12+(symmetric?(row==1?7:0):(row==0?0:2+local)));
                    var pose=g.pose();pose.pushPose();pose.translate(x,y,150);
                    float scale=Math.min(width/150f,height/72f)*(symmetric&&row==2?.3f:1);pose.scale(scale,-scale,scale);
                    var rotation=new org.joml.Quaternionf().rotateX(.34f).rotateY(.52f).rotateZ(.07f);
                    pose.mulPose(rotation);
                    if(symmetric)TimePolyhedronSymmetricMaterialPreview.render(frame,rotation,pose,minecraft.renderBuffers().bufferSource());
                    else TimeCubeAnimationRenderer.renderPolyhedron(frame,rotation,pose,minecraft.renderBuffers().bufferSource());
                    g.flush();pose.popPose();
                    if(!symmetric)g.drawCenteredString(font,names[shape],x,y+height/7,0xcadce6);
                }
                g.drawCenteredString(font,"PRODUCTION GEOMETRY AND MATERIAL / 72s ROUND TRIP",width/2,height-13,0x9ab9cb);
                g.flush();
                try(var image=net.minecraft.client.Screenshot.takeScreenshot(minecraft.getMainRenderTarget())){
                    image.writeToFile(Path.of("frames",String.format("%03d.png",tick)));
                    if(tick==60)image.writeToFile(Path.of("subcycle-overview.png"));
                }
                if(++tick==(symmetric?61:120)){result("PASSED: production face geometry rendered; symmetric contour material="+symmetric+"; material="+System.getProperty("ae2ts.polyhedronMaterialDir","production")+"; integrated 72-second evolution");minecraft.stop();}
            }catch(Throwable e){e.printStackTrace();result("FAILED: "+e);minecraft.stop();}
        }
    }
}
