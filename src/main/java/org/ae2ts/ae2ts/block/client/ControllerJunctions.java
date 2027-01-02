package org.ae2ts.ae2ts.block.client;

import appeng.block.networking.ControllerBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.ConstraintCubeConnections;
import org.jetbrains.annotations.Nullable;

/** Only the two coplanar faces at a spacetime/other-controller boundary change. */
@EventBusSubscriber(modid = Ae2ts.MOD_ID, value = Dist.CLIENT)
public final class ControllerJunctions {
    enum Kind {
        CLOCK(null),
        ME("ae2:block/controller"),
        OVERLOAD("ae2lt:block/overload_controller/controller"),
        WIRELESS("ae2lt:block/overload_controller/wireless"),
        ADVANCED("ae2lt:block/overload_controller/advanced_wireless");

        final String texture;

        Kind(String texture) {
            this.texture = texture;
        }
    }

    private static final Map<ResourceLocation, Kind> KINDS = Map.of(
            ResourceLocation.parse("ae2ts:spacetime_controller"), Kind.CLOCK,
            ResourceLocation.parse("ae2:controller"), Kind.ME,
            ResourceLocation.parse("ae2lt:overloaded_controller"), Kind.OVERLOAD,
            ResourceLocation.parse("ae2lt:wireless_overloaded_controller"), Kind.WIRELESS,
            ResourceLocation.parse("ae2lt:advanced_wireless_overloaded_controller"), Kind.ADVANCED);
    private static final Direction[] FACES = Direction.values();
    private static final ModelProperty<int[]> EDGES = new ModelProperty<>();

    @SubscribeEvent
    public static void bake(ModelEvent.ModifyBakingResult event) {
        // Resolve sprites on this bake only. In particular, never look up AE2LT textures if absent.
        var sets = new EnumMap<Kind, ControllerJunctionFaces>(Kind.class);
        for (var entry : event.getModels().entrySet()) {
            var id = entry.getKey();
            Kind kind = KINDS.get(id.id());
            if (kind == null || !id.getVariant().startsWith("state=")) continue;
            var faces = sets.computeIfAbsent(kind, k -> new ControllerJunctionFaces(k, event.getTextureGetter()));
            entry.setValue(new Model(entry.getValue(), kind, faces));
        }
    }

    private static Kind kind(BlockState state) {
        return KINDS.get(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
    }

    static ControllerBlock.ControllerBlockState power(BlockState state) {
        return state.getOptionalValue(ControllerBlock.CONTROLLER_STATE)
                .orElse(ControllerBlock.ControllerBlockState.offline);
    }

    private static boolean covered(BlockAndTintGetter level, BlockPos pos) {
        return level.getBlockState(pos).isSolidRender(level, pos);
    }

    // A nibble for each edge in clockwise order, starting at the top of the face.
    // 0 = unconnected, 1 = ordinary clock-to-clock CTM, 2+ = a two-sided junction.
    private static int[] edges(BlockAndTintGetter level, BlockPos pos, Kind self) {
        int[] result = null;
        for (Direction toward : FACES) {
            BlockPos adjacent = pos.relative(toward);
            BlockState neighbor = level.getBlockState(adjacent);
            Kind other = kind(neighbor);
            if (other == null || (self != Kind.CLOCK && other != Kind.CLOCK)) continue;
            int code;
            if (self != Kind.CLOCK) {
                code = power(neighbor) == ControllerBlock.ControllerBlockState.online ? 3 : 2;
            } else if (other == Kind.CLOCK) {
                code = 1;
            } else {
                code = 2 + (other == Kind.ME ? 0 : 3) + power(neighbor).ordinal();
            }
            for (Direction face : FACES) {
                if (face.getAxis() == toward.getAxis() || covered(level, adjacent.relative(face))
                        || covered(level, pos.relative(face))) continue;
                Direction right = ConstraintCubeConnections.right(face);
                Direction down = ConstraintCubeConnections.down(face);
                int edge = toward == right ? 1 : toward == down ? 2 : toward == right.getOpposite() ? 3 : 0;
                int value = code;
                if (self != Kind.CLOCK) {
                    // Continue the clock's rim only where that rim actually ends.
                    Direction along = edge % 2 == 0 ? right : down;
                    if (joins(level, adjacent.relative(along.getOpposite()), face)) value += 2;
                    if (joins(level, adjacent.relative(along), face)) value += 4;
                }
                if (result == null) result = new int[6];
                result[face.ordinal()] |= value << (edge * 4);
            }
        }
        if (result != null) {
            boolean any = false;
            for (int i = 0; i < result.length; i++) {
                if ((result[i] & 0xeeee) == 0) result[i] = 0;
                else any = true;
            }
            if (!any) return null;
        }
        return result;
    }

    private static boolean joins(BlockAndTintGetter level, BlockPos pos, Direction face) {
        return kind(level.getBlockState(pos)) != null && !covered(level, pos.relative(face));
    }

    private static final class Model extends BakedModelWrapper<BakedModel> {
        private final Kind kind;
        private final ControllerJunctionFaces faces;

        Model(BakedModel model, Kind kind, ControllerJunctionFaces faces) {
            super(model);
            this.kind = kind;
            this.faces = faces;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
            var original = super.getModelData(level, pos, state, data);
            var links = edges(level, pos, kind);
            return links == null ? original : original.derive().with(EDGES, links).build();
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                ModelData data, @Nullable RenderType type) {
            int[] links = data.get(EDGES);
            if (state == null || links == null || (side != null && links[side.ordinal()] == 0)) {
                return super.getQuads(state, side, random, data, type);
            }
            if (side != null) {
                if (type != null && !getRenderTypes(state, random, data).contains(type)) return List.of();
                return faces.get(side, power(state), links[side.ordinal()]);
            }

            // AE2's lit base and emissive layer are unculled. Both must be removed
            // on replaced faces or their white rims will flicker through the seam.
            var original = super.getQuads(state, null, random, data, type);
            if (original.isEmpty()) return original;
            var kept = new ArrayList<BakedQuad>(original.size());
            for (var quad : original) {
                if (links[quad.getDirection().ordinal()] == 0) kept.add(quad);
            }
            return kept;
        }
    }

    private ControllerJunctions() {}
}
