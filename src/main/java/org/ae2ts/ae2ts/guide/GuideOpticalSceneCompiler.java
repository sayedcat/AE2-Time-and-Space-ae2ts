package org.ae2ts.ae2ts.guide;

import java.util.Set;
import guideme.compiler.PageCompiler;
import guideme.compiler.tags.*;
import guideme.document.block.LytBlockContainer;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.scene.*;
import guideme.scene.annotation.InWorldLineAnnotation;
import guideme.scene.level.GuidebookLevel;
import guideme.color.ConstantColor;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.lens.*;
import org.joml.Vector3f;

public final class GuideOpticalSceneCompiler extends BlockTagCompiler {
    @Override public Set<String> getTagNames(){return Set.of("AE2TSOpticalScene");}
    @Override protected void compile(PageCompiler compiler,LytBlockContainer parent,MdxJsxElementFields el){
        String kind=MdxAttrs.getString(compiler,parent,el,"kind","lenses");
        if(!Set.of("lenses","certus","lux","collapse").contains(kind)){
            parent.appendError(compiler,"Unknown optical scene: "+kind,el);return;
        }
        var image=new LytGuidebookScene(compiler.getExtensions());image.setScene(create(kind));
        image.setInteractive(true);image.setFullWidth(true);parent.append(image);
    }
    public static GuidebookScene create(String kind){
        var level=new GuidebookLevel();var camera=new CameraSettings();camera.setZoom(kind.equals("lenses")?1.6f:2.2f);
        camera.setPerspectivePreset(PerspectivePreset.ISOMETRIC_NORTH_EAST);
        if(kind.equals("lenses"))camera.setIsometricYawPitchRoll(45,25,0);
        var scene=new GuidebookScene(level,camera);
        if(kind.equals("collapse")){
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)put(level,x,0,z,FieldFoundationRegistration.FIELD_SHELL.get().defaultBlockState());
            var fiber=(appeng.api.parts.IPartItem<?>)Item.ModItem.OPTICAL_FIBER.get();
            for(int y=1;y<=3;y++){
                var host=appeng.api.parts.PartHelper.getOrPlacePartHost(level,new BlockPos(0,y,0),true,null);
                if(host==null)throw new IllegalStateException("Guide optical fiber host failed");
                var part=host.replacePart(fiber,null,null,null);
                if(part==null)throw new IllegalStateException("Guide optical fiber placement failed");
                var visual=new net.minecraft.nbt.CompoundTag();var connections=new net.minecraft.nbt.ListTag();
                connections.add(net.minecraft.nbt.StringTag.valueOf("down"));
                if(y<3)connections.add(net.minecraft.nbt.StringTag.valueOf("up"));
                visual.put("connections",connections);part.readVisualStateFromNBT(visual);
                host.markForUpdate();
            }
            beam(scene,new Vector3f(-5,1.5f,.5f),new Vector3f(.5f,1.5f,.5f));
        }else{
            int top=kind.equals("lenses")?6:4;
            for(int y=0;y<=top;y++)for(int x:new int[]{-1,1})put(level,x,y,0,ShimmeringSupportRegistration.BLOCK.get().defaultBlockState());
            int lensY=kind.equals("lenses")?5:3;
            put(level,0,lensY,0,lens(false));
            if(kind.equals("lenses")){
                put(level,0,1,0,lens(true));
                beam(scene,new Vector3f(.5f,7,.5f),new Vector3f(.5f,1.5f,.5f));
                beam(scene,new Vector3f(.5f,1.5f,.5f),new Vector3f(.5f,1.5f,5.5f));
            }else{
                put(level,0,0,0,kind.equals("certus")?appeng.core.definitions.AEBlocks.FLAWLESS_BUDDING_QUARTZ.block().defaultBlockState():org.ae2ts.ae2ts.motherrock.LuxMotherRockRegistration.SPARKLING.block().get().defaultBlockState());
                beam(scene,new Vector3f(.5f,5,.5f),new Vector3f(.5f,1,.5f));
            }
        }
        camera.setRotationCenter(scene.getWorldCenter());scene.centerScene();return scene;
    }
    private static BlockState lens(boolean tilted){return (tilted?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState()
            .setValue(GravitationalLensBlock.MOUNTED,false).setValue(GravitationalLensBlock.AXIS,Direction.Axis.X).setValue(GravitationalLensBlock.FACING,Direction.SOUTH);}
    private static void put(GuidebookLevel level,int x,int y,int z,BlockState state){level.setBlockAndUpdate(new BlockPos(x,y,z),state);}
    private static void beam(GuidebookScene scene,Vector3f from,Vector3f to){
        var axis=new Vector3f(to).sub(from).normalize();var u=new Vector3f(axis).cross(0,0,1);
        if(u.lengthSquared()<.01f)u.set(1,0,0);else u.normalize();var v=new Vector3f(axis).cross(u).normalize();
        for(int i=0;i<8;i++){
            double angle=i*Math.PI/4;var offset=new Vector3f(u).mul((float)Math.cos(angle)*.065f).fma((float)Math.sin(angle)*.065f,v);
            scene.addAnnotation(new InWorldLineAnnotation(new Vector3f(from).add(offset),new Vector3f(to).add(offset),new ConstantColor(0xfffffce9),.018f));
        }
    }
}
