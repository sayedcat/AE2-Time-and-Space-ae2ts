package org.ae2ts.ae2ts.yggdrasil.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class YggdrasilOriginMaterial extends RenderType {
    private static ShaderInstance shader;
    public static final RenderType TYPE=create("ae2ts_yggdrasil_origin",DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS,1536,false,false,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(()->shader)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static ShaderInstance shader(){return shader;}
    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath("ae2ts","yggdrasil_origin"),DefaultVertexFormat.POSITION_TEX_COLOR),
                loaded->{YggdrasilOriginRenderer.reset();shader=loaded;});
    }
    private YggdrasilOriginMaterial(){super("ae2ts_yggdrasil_origin_unused",DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,1536,false,false,()->{},()->{});}
}
