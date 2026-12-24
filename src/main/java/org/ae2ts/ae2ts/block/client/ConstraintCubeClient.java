package org.ae2ts.ae2ts.block.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.ConstraintCubeConnections;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ConstraintCubeClient {
    @SubscribeEvent
    public static void loaders(ModelEvent.RegisterGeometryLoaders event) {
        IGeometryLoader<Geometry> loader = (json, context) -> new Geometry();
        event.register(ResourceLocation.fromNamespaceAndPath(Ae2ts.MOD_ID, "constraint_connected"), loader);
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                Function<Material, TextureAtlasSprite> sprites, ModelState state, ItemOverrides overrides) {
            var bakery = new FaceBakery();
            var base = new SimpleBakedModel.Builder(context.useAmbientOcclusion(), context.useBlockLight(),
                    context.isGui3d(), context.getTransforms(), overrides).particle(sprites.apply(context.getMaterial("all")));
            Map<Integer, List<List<BakedQuad>>> variants = new HashMap<>();
            for (int mask = 0; mask < 256; mask++) {
                if (!context.hasMaterial("connected_" + mask)) continue;
                var sprite = sprites.apply(context.getMaterial("connected_" + mask));
                List<List<BakedQuad>> faces = new ArrayList<>();
                for (Direction face : Direction.values()) {
                    var quad = bakery.bakeQuad(new Vector3f(0, 0, 0), new Vector3f(16, 16, 16),
                            new BlockElementFace(face, -1, "", new BlockFaceUV(new float[]{0, 0, 16, 16}, 0)),
                            sprite, face, state, null, true);
                    faces.add(List.of(quad));
                    if (mask == 0) base.addCulledFace(face, quad);
                }
                variants.put(mask, List.copyOf(faces));
            }
            var hint=context.getRenderTypeHint();
            var renderTypes=hint==null?net.neoforged.neoforge.client.RenderTypeGroup.EMPTY:context.getRenderType(hint);
            return new ConnectedModel(base.build(renderTypes), Map.copyOf(variants));
        }
    }

    public static final class ConnectedModel extends BakedModelWrapper<BakedModel> {
        private static final ModelProperty<Long> CONNECTIONS = new ModelProperty<>();
        private final Map<Integer, List<List<BakedQuad>>> variants;

        private ConnectedModel(BakedModel original, Map<Integer, List<List<BakedQuad>>> variants) {
            super(original);
            this.variants = variants;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            return connections(level, pos, state, data);
        }

        public ModelData connections(BlockGetter level, BlockPos pos, BlockState state, ModelData data) {
            long packed = 0;
            for (Direction face : Direction.values()) {
                packed |= (long) ConstraintCubeConnections.mask(level, pos, state, face) << (face.ordinal() * 8);
            }
            return data.derive().with(CONNECTIONS, packed).build();
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType renderType) {
            // Item models have no world neighbors and keep the complete border.
            if (side == null) return List.of();
            Long packed = data.get(CONNECTIONS);
            int mask = packed == null ? 0 : (int) (packed >>> (side.ordinal() * 8)) & 255;
            return variants.getOrDefault(mask, variants.get(0)).get(side.ordinal());
        }
    }

    private ConstraintCubeClient() {}
}
