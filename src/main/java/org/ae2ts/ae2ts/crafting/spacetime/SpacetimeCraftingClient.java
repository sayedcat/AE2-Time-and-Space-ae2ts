package org.ae2ts.ae2ts.crafting.spacetime;

import appeng.client.render.crafting.LightBakedModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.geometry.*;
import org.ae2ts.ae2ts.Ae2ts;
import java.util.function.Function;

@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class SpacetimeCraftingClient {
    @SubscribeEvent public static void loaders(ModelEvent.RegisterGeometryLoaders event) {
        IGeometryLoader<Geometry> loader=(json,context)->new Geometry();
        event.register(ResourceLocation.parse("ae2ts:spacetime_crafting"),loader);
    }
    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        @Override public BakedModel bake(IGeometryBakingContext context,ModelBaker baker,
                Function<Material,TextureAtlasSprite> sprites,ModelState state,ItemOverrides overrides) {
            // AE2 handles connected borders, merged faces and powered emissive light itself.
            return new LightBakedModel(sprites.apply(context.getMaterial("ring_corner")),
                    sprites.apply(context.getMaterial("ring_hor")),sprites.apply(context.getMaterial("ring_ver")),
                    sprites.apply(context.getMaterial("base")),sprites.apply(context.getMaterial("light")));
        }
    }
    private SpacetimeCraftingClient() {}
}
