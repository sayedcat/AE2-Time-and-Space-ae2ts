package org.ae2ts.ae2ts.hollow;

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

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class HollowMaterial extends RenderType {
    private static ShaderInstance shader;
    public static final RenderType TYPE=create("ae2ts_hollow_structure",DefaultVertexFormat.BLOCK,
            VertexFormat.Mode.QUADS,1536,false,true,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS,false,false))
                    .setTransparencyState(NO_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false));
    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.parse("ae2ts:hollow_structure"),DefaultVertexFormat.BLOCK),loaded->shader=loaded);
    }
    private HollowMaterial(){super("ae2ts_hollow_unused",DefaultVertexFormat.BLOCK,VertexFormat.Mode.QUADS,1536,false,true,()->{},()->{});}
}
