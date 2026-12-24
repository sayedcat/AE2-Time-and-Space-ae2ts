package org.ae2ts.ae2ts.dimension.portal;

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

/** Unlit field colors; shader packs must not treat the black core or terrain waves as lit entities. */
@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeCollapseFieldMaterial extends RenderType {
    private static ShaderInstance shader;
    public static final RenderType CORE=type("ae2ts_time_collapse_core",false);
    public static final RenderType GLOW=type("ae2ts_time_collapse_glow",true);

    private static RenderType type(String name,boolean translucent){
        return create(name,DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,translucent,
                CompositeState.builder().setShaderState(new ShaderStateShard(()->shader))
                        .setTransparencyState(translucent?TRANSLUCENT_TRANSPARENCY:NO_TRANSPARENCY)
                        .setCullState(NO_CULL).setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(translucent?COLOR_WRITE:COLOR_DEPTH_WRITE).createCompositeState(false));
    }
    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.parse("ae2ts:time_collapse_field"),DefaultVertexFormat.POSITION_COLOR),loaded->shader=loaded);
    }
    private TimeCollapseFieldMaterial(){
        super("ae2ts_time_collapse_unused",DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,1536,false,false,()->{},()->{});
    }
}
