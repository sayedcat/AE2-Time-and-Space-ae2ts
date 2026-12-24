package org.ae2ts.ae2ts.guide;

import guideme.compiler.PageCompiler;
import guideme.compiler.tags.BlockTagCompiler;
import guideme.compiler.tags.MdxAttrs;
import guideme.document.block.LytBlockContainer;
import guideme.document.interaction.*;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.scene.LytItemImage;
import guideme.scene.*;
import guideme.scene.level.GuidebookLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import java.util.*;

public final class GuideItemCompiler extends BlockTagCompiler {
    public static final class Image extends LytItemImage implements InteractiveElement {
        @Override public Optional<GuideTooltip> getTooltip(float x,float y){return Optional.of(new TextTooltip(getItem().getHoverName()));}
    }
    @Override public Set<String> getTagNames(){return Set.of("AE2TSItem");}
    @Override protected void compile(PageCompiler compiler,LytBlockContainer parent,MdxJsxElementFields el){
        if(MdxAttrs.getBoolean(compiler,parent,el,"optional",false)){
            var id=net.minecraft.resources.ResourceLocation.tryParse(MdxAttrs.getString(compiler,parent,el,"id",""));
            if(id==null||!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id))return;
        }
        var item=MdxAttrs.getRequiredItem(compiler,parent,el,"id");if(item==null)return;
        if(MdxAttrs.getBoolean(compiler,parent,el,"compact",false)){
            var image=new Image();image.setItem(item.getDefaultInstance());image.setScale(2);parent.append(image);return;
        }
        if(item instanceof BlockItem block){
            var level=new GuidebookLevel();level.setBlockAndUpdate(BlockPos.ZERO,block.getBlock().defaultBlockState());
            var camera=new CameraSettings();camera.setZoom(4);camera.setPerspectivePreset(PerspectivePreset.ISOMETRIC_NORTH_EAST);
            var scene=new GuidebookScene(level,camera);scene.centerScene();
            var image=new LytGuidebookScene(compiler.getExtensions());image.setScene(scene);image.setInteractive(false);parent.append(image);return;
        }
        var image=new Image();image.setItem(item.getDefaultInstance());image.setScale(4);parent.append(image);
    }
}
