package org.ae2ts.ae2ts.fiber.client;

import java.util.List;
import appeng.client.render.cablebus.CableBusRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

public final class OpticalFiberTextures {
    private OpticalFiberTextures() { }
    public static TextureAtlasSprite sprite(TextureAtlasSprite old) {
        var name=old.contents().name();
        if(!name.getNamespace().equals("ae2")||!name.getPath().startsWith("part/cable/"))return old;
        return Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(ResourceLocation.fromNamespaceAndPath("ae2ts","part/optical_fiber/world/"+name.getPath().substring("part/cable/".length())));
    }
    public static void replace(CableBusRenderState state, List<BakedQuad> quads) {
        if (!(state instanceof OpticalFiberRenderState)) return;
        for(int index=0;index<quads.size();index++) {
            var quad=quads.get(index);var old=quad.getSprite();var sprite=sprite(old);
            if(sprite==old)continue;
            var vertices=quad.getVertices().clone();int stride=vertices.length/4;
            for(int v=0;v<4;v++) {
                int offset=v*stride;
                float u=(Float.intBitsToFloat(vertices[offset+4])-old.getU0())/(old.getU1()-old.getU0());
                float w=(Float.intBitsToFloat(vertices[offset+5])-old.getV0())/(old.getV1()-old.getV0());
                vertices[offset+4]=Float.floatToRawIntBits(sprite.getU0()+u*(sprite.getU1()-sprite.getU0()));
                vertices[offset+5]=Float.floatToRawIntBits(sprite.getV0()+w*(sprite.getV1()-sprite.getV0()));
            }
            quads.set(index,new BakedQuad(vertices,quad.getTintIndex(),quad.getDirection(),sprite,quad.isShade(),quad.hasAmbientOcclusion()));
        }
    }
}
