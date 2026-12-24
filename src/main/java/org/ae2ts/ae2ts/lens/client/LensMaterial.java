package org.ae2ts.ae2ts.lens.client;

import com.mojang.blaze3d.vertex.*;
import java.io.IOException;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class LensMaterial extends RenderType {
    private static ShaderInstance shader;
    public static final RenderType BEAM=create("ae2ts_lens_beam",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,true,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    @SubscribeEvent public static void shaders(RegisterShadersEvent e)throws IOException{
        e.registerShader(new ShaderInstance(e.getResourceProvider(),ResourceLocation.parse("ae2ts:lens_beam"),DefaultVertexFormat.POSITION_COLOR),s->shader=s);
    }
    private LensMaterial(){super("unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,false,()->{},()->{});}
}
