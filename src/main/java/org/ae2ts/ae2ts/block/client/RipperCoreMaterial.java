package org.ae2ts.ae2ts.block.client;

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

@EventBusSubscriber(modid = "ae2ts", value = Dist.CLIENT)
public final class RipperCoreMaterial extends RenderType {
    private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
    private static ShaderInstance shader;
    // Only the sphere writes depth. Behind it, both the frame and the far side of each orbit disappear.
    static final RenderType SPHERE = layer("ae2ts_ripper_sphere", true);
    static final RenderType LIGHT = layer("ae2ts_ripper_light", false);

    private static RenderType layer(String name, boolean solid) {
        return create(name, FORMAT, VertexFormat.Mode.QUADS, solid ? 256 : 131072, false, false,
                CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader))
                        .setTransparencyState(solid ? NO_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL)
                        .setWriteMaskState(solid ? COLOR_DEPTH_WRITE : COLOR_WRITE).createCompositeState(false));
    }

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.parse("ae2ts:ripper_core"), FORMAT), loaded -> shader = loaded);
    }

    private RipperCoreMaterial() {
        super("ae2ts_ripper", FORMAT, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
    }
}
