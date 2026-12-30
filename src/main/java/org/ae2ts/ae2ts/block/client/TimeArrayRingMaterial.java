package org.ae2ts.ae2ts.block.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeArrayRingMaterial extends RenderType {
    private static ShaderInstance shader;
    private static ShaderInstance glow;
    private static ShaderInstance limb;
    // The dark lunar face must mask the corona behind it, but only inside the disc.
    public static final RenderType LUNAR_LIMB = create("ae2ts_time_array_limb", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 256, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> limb))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    public static final RenderType EFFECTS = create("ae2ts_time_array_glow", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 262144, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> glow))
                    .setTransparencyState(LIGHTNING_TRANSPARENCY).setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    public static final RenderType TYPE=create("ae2ts_time_array_rings",DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS,1536,false,false,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(()->shader))
                    .setTextureState(new TextureStateShard(TextureAtlas.LOCATION_BLOCKS,false,false))
                    .setTransparencyState(NO_TRANSPARENCY).setWriteMaskState(COLOR_DEPTH_WRITE).createCompositeState(false));
    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws java.io.IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.parse("ae2ts:time_array_rings"),DefaultVertexFormat.NEW_ENTITY),s->shader=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.parse("ae2ts:time_array_glow"),DefaultVertexFormat.POSITION_TEX_COLOR),s->glow=s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),ResourceLocation.parse("ae2ts:time_array_limb"),DefaultVertexFormat.POSITION_TEX_COLOR),s->limb=s);
    }
    private TimeArrayRingMaterial(){super("unused_time_array_rings",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,1536,false,false,()->{},()->{});}
}
