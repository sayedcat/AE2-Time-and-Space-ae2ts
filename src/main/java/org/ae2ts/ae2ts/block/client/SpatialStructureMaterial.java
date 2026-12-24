package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.ae2ts.ae2ts.Ae2ts;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpatialStructureMaterial extends RenderType {
    private static ShaderInstance shader;
    private static ShaderInstance effectsShader;
    public static final RenderType TYPE=create("ae2ts_spatial_structure",DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,1536,false,true,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS,false,false))
                    .setTransparencyState(NO_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false));
    public static final RenderType EFFECTS=create("ae2ts_spatial_effects",DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,1536,false,false,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->effectsShader))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    static ShaderInstance effectsShader(){return effectsShader;}

    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,"spatial_structure"),DefaultVertexFormat.BLOCK),
                loaded->shader=loaded);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID,"spatial_effects"),DefaultVertexFormat.POSITION_TEX_COLOR),
                loaded->effectsShader=loaded);
    }

    private SpatialStructureMaterial(){
        super("ae2ts_spatial_structure_unused",DefaultVertexFormat.BLOCK,VertexFormat.Mode.QUADS,
                1536,false,true,()->{},()->{});
    }
}
