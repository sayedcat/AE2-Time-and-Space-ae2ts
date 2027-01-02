package org.ae2ts.ae2ts.block.client;

import appeng.block.networking.ControllerBlock.ControllerBlockState;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.QuadTransformers;
import org.ae2ts.ae2ts.block.ConstraintCubeConnections;
import org.ae2ts.ae2ts.block.client.ControllerJunctions.Kind;
import org.joml.Vector3f;

/** Builds disjoint rectangles in the same 16x16 coordinate system as the V1 artwork. */
final class ControllerJunctionFaces {
    private static final String ART = "ae2ts:block/controller_junction/";
    private static final String CLOCK = "ae2ts:block/spacetime_controller_connected/";
    private final Kind kind;
    private final TextureAtlasSprite[] clocks = new TextureAtlasSprite[32];
    private final TextureAtlasSprite[] trims = new TextureAtlasSprite[2];
    private final TextureAtlasSprite[] wires = new TextureAtlasSprite[6];
    private final TextureAtlasSprite[] base = new TextureAtlasSprite[3];
    private final TextureAtlasSprite[] lights = new TextureAtlasSprite[3];
    private final ConcurrentHashMap<Face, List<BakedQuad>> cache = new ConcurrentHashMap<>();

    ControllerJunctionFaces(Kind kind, Function<Material, TextureAtlasSprite> sprites) {
        this.kind = kind;
        Function<String, TextureAtlasSprite> sprite = path ->
                sprites.apply(new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.parse(path)));
        trims[0] = sprite.apply(ART + "trim_offline");
        trims[1] = sprite.apply(ART + "trim");
        for (ControllerBlockState state : ControllerBlockState.values()) {
            String suffix = switch (state) {
                case online -> "";
                case offline -> "_offline";
                case conflicted -> "_conflict";
            };
            int index = state.ordinal();
            wires[index] = sprite.apply(ART + "me" + suffix);
            wires[3 + index] = sprite.apply(ART + "overload" + suffix);
            if (kind != Kind.CLOCK) {
                base[index] = sprite.apply(kind.texture + (state == ControllerBlockState.offline ? "" : "_powered"));
                if (state != ControllerBlockState.offline) {
                    lights[index] = sprite.apply(kind.texture + (state == ControllerBlockState.online ? "_lights" : "_conflict"));
                }
            }
        }
        if (kind == Kind.CLOCK) {
            for (int i = 0; i < 16; i++) {
                clocks[i] = sprite.apply(CLOCK + i + "_offline");
                clocks[16 + i] = sprite.apply(CLOCK + i);
            }
        }
    }

    private record Face(Direction side, ControllerBlockState power, int edges) {
        int edge(int n) {
            return edges >> (4 * (n & 3)) & 15;
        }

        int inset(int n) {
            return edge(n) >= 2 ? 3 : 0;
        }
    }

    List<BakedQuad> get(Direction side, ControllerBlockState power, int edges) {
        return cache.computeIfAbsent(new Face(side, power, edges), this::build);
    }

    private List<BakedQuad> build(Face f) {
        var out = new Surface(f.side);
        boolean clock = kind == Kind.CLOCK;
        int lit = f.power == ControllerBlockState.online ? 1 : 0;
        int mask = 0;
        for (int i = 0; i < 4; i++) {
            if (f.edge(i) != 0) mask |= 1 << i;
        }
        TextureAtlasSprite body = clock ? clocks[16 * lit + mask] : base[f.power.ordinal()];
        TextureAtlasSprite lamp = lights[f.power.ordinal()];
        out.nativeRegion(f.inset(3), f.inset(0), 16 - f.inset(1), 16 - f.inset(2), body, lamp);

        for (int i = 0; i < 4; i++) {
            int link = f.edge(i);
            if (link < 2) continue;
            int first = f.edge((i & 1) == 0 ? 3 : 0);
            int last = f.edge((i & 1) == 0 ? 1 : 2);
            int closed = clock ? (first != 0 ? 1 : 0) | (last != 0 ? 2 : 0) : (link - 2) >> 1;
            var trim = trims[clock ? lit : link & 1];
            int wire = clock ? link - 2 : (kind == Kind.ME ? 0 : 3) + f.power.ordinal();
            // The two native lamp colors swap at opposite ends of a controller.
            int bank = ((i < 2) == clock) ? 0 : 8;
            if (clock) {
                out.strip(i, 3, 3, 7, wires[wire], bank + 3, bank, 3, false);
                out.strip(i, 3, 7, 9, trim, closed * 4 + 3, closed * 4, wire >= 3 ? 9 : 7, false);
                out.strip(i, 3, 9, 13, wires[wire], bank + 3, bank, 9, false);
            } else {
                out.strip(i, 2, 3, 13, wires[wire], bank + 3, bank + 5, 3, false);
                if (lamp != null) out.strip(i, 2, 3, 13, wires[wire], bank + 5, bank + 7, 3, true);
                // The innermost pixel column belongs to the original lightning/glyph.
                switch (i) {
                    case 0 -> out.nativeRegion(3, 2, 13, 3, body, lamp);
                    case 1 -> out.nativeRegion(13, 3, 14, 13, body, lamp);
                    case 2 -> out.nativeRegion(3, 13, 13, 14, body, lamp);
                    case 3 -> out.nativeRegion(2, 3, 3, 13, body, lamp);
                }
            }
            out.cap(i, false, first, clock, (closed & 1) != 0, trim);
            out.cap(i, true, last, clock, (closed & 2) != 0, trim);
        }
        return List.copyOf(out.quads);
    }

    private static final class Surface {
        final Direction face;
        final Direction right;
        final Direction down;
        final FaceBakery bakery = new FaceBakery();
        final List<BakedQuad> quads = new ArrayList<>();

        Surface(Direction face) {
            this.face = face;
            right = ConstraintCubeConnections.right(face);
            down = ConstraintCubeConnections.down(face);
        }

        void nativeRegion(int x, int y, int x1, int y1, TextureAtlasSprite body, TextureAtlasSprite lamp) {
            rect(x, y, x1, y1, body, x, y, x1, y1, false, false);
            if (lamp != null) rect(x, y, x1, y1, lamp, x, y, x1, y1, false, true);
        }

        void cap(int edge, boolean end, int perpendicular, boolean clock, boolean closed, TextureAtlasSprite trim) {
            if (perpendicular != 0) {
                // Two strips share this corner. Paint it once, even for a four-way join.
                if (perpendicular >= 2 && (edge & 1) != 0) return;
                boolean right = (edge & 1) == 0 ? end : edge == 1;
                boolean bottom = (edge & 1) == 0 ? edge == 2 : end;
                int x = right ? 13 : 0;
                int y = bottom ? 13 : 0;
                rect(x, y, x + 3, y + 3, trim, right ? 3 : 0, bottom ? 6 : 3,
                        right ? 0 : 3, bottom ? 3 : 6, false, false);
            } else {
                int u = closed ? 8 : 0;
                strip(edge, 3, end ? 13 : 0, end ? 16 : 3, trim, u + 3, u + (clock ? 0 : 6), end ? 13 : 0, false);
            }
        }

        // Depth starts at the outside of the block. Span runs left-to-right or top-to-bottom.
        void strip(int edge, int inner, int start, int end, TextureAtlasSprite sprite,
                int u, int u1, int v, boolean glow) {
            int v1 = v + end - start;
            switch (edge) {
                case 0 -> rect(start, 0, end, inner, sprite, u, v, u1, v1, true, glow);
                case 1 -> rect(16 - inner, start, 16, end, sprite, u1, v, u, v1, false, glow);
                case 2 -> rect(start, 16 - inner, end, 16, sprite, u1, v, u, v1, true, glow);
                case 3 -> rect(0, start, inner, end, sprite, u, v, u1, v1, false, glow);
            }
        }

        Vector3f point(int x, int y) {
            return new Vector3f(8, 8, 8).fma(8, face.step()).fma(x - 8, right.step()).fma(y - 8, down.step());
        }

        void rect(int x, int y, int x1, int y1, TextureAtlasSprite sprite,
                int u, int v, int u1, int v1, boolean transpose, boolean glow) {
            var a = point(x, y);
            var b = point(x1, y1);
            var uv = transpose ? new BlockFaceUV(new float[]{u, v1, u1, v}, 90)
                    : new BlockFaceUV(new float[]{u, v, u1, v1}, 0);
            // Native controller lamps opt out of directional shading as well as world light.
            var quad = bakery.bakeQuad(new Vector3f(a).min(b), a.max(b),
                    new BlockElementFace(face, -1, "", uv), sprite, face, BlockModelRotation.X0_Y0, null, !glow);
            if (glow) QuadTransformers.applyingLightmap(15, 15).processInPlace(quad);
            quads.add(quad);
        }
    }
}
