package org.ae2ts.ae2ts.hollow;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.ae2ts.ae2ts.hollow.HollowStructure.Cell;
import org.ae2ts.ae2ts.hollow.HollowStructure.Link;
import org.joml.Vector3f;

/** Immutable controller-relative geometry shared by placement, formation, JEI and rendering. */
public final class HollowBlueprint {
    // Load only after block registration, and publish complete snapshots to both game threads.
    private static final class Open {
        static final HollowBlueprint INSTANCE = readOpen();
    }

    private static final class Legacy {
        static final HollowBlueprint INSTANCE = readLegacy();
    }

    public static HollowBlueprint open() { return Open.INSTANCE; }
    public static HollowBlueprint legacy() { return Legacy.INSTANCE; }

    private final int radius, height, minDepth, centerY;
    private final Block[] blocks;
    // Half-width of the required empty chamber on each layer. A negative value leaves only real members.
    private final int[] clearance;
    private final List<Cell> cells;
    private final Map<Block, Integer> materials;
    private final List<List<Cell>> pieces;
    private final List<Link> links;

    private HollowBlueprint(int radius, int height, int minDepth, int centerY, List<Cell> cells,
                            List<List<Cell>> pieces, List<Link> links) {
        this.radius = radius;
        this.height = height;
        this.minDepth = minDepth;
        this.centerY = centerY;
        this.cells = List.copyOf(cells);
        this.pieces = List.copyOf(pieces);
        this.links = List.copyOf(links);
        this.blocks = new Block[width() * width() * height];
        var counts = new LinkedHashMap<Block, Integer>();
        for (var cell : cells) {
            if (!contains(cell.x(), cell.y(), cell.depth(), 0)) {
                throw new IllegalStateException("Outside dimension cube bounds: " + cell);
            }
            int i = index(cell.x(), cell.y(), cell.depth());
            if (blocks[i] != null) throw new IllegalStateException("Duplicate dimension cube cell: " + cell);
            blocks[i] = cell.block();
            counts.merge(cell.block(), 1, Integer::sum);
        }
        this.materials = Map.copyOf(counts);
        clearance = new int[height];
        if (minDepth == 0) {
            // The legacy cube is a closed 49 x 49 frame with a full floor.
            java.util.Arrays.fill(clearance, radius);
        } else {
            // The open layout's feet reach past the controller on all four sides. Their bounding
            // square is for loading and placement only. Leave the cutouts in the solid base free.
            int baseHeight = 0;
            while (baseHeight < height && blocks[index(0, baseHeight, centerDepth())] != null) baseHeight++;
            int bodyRadius = height - 1 - centerY;
            int bodyBottom = centerY - bodyRadius;
            java.util.Arrays.fill(clearance, 0, baseHeight, -1);
            // Below the floating body, the chamber starts one block inside the controller plane.
            java.util.Arrays.fill(clearance, baseHeight, bodyBottom, centerDepth() - 1);
            java.util.Arrays.fill(clearance, bodyBottom, height, bodyRadius);
        }
    }

    public int radius() { return radius; }
    public int width() { return radius * 2 + 1; }
    public int height() { return height; }
    public int minDepth() { return minDepth; }
    public int maxDepth() { return minDepth + width() - 1; }
    public int centerY() { return centerY; }
    public int centerDepth() { return minDepth + radius; }
    public List<Cell> cells() { return cells; }
    public Map<Block, Integer> materials() { return materials; }
    public List<List<Cell>> pieces() { return pieces; }
    public List<Link> links() { return links; }

    private int index(int x, int y, int depth) {
        return ((y * width() + depth - minDepth) * width()) + x + radius;
    }

    public Block expected(int x, int y, int depth) {
        if (!contains(x, y, depth, 0)) return Blocks.AIR;
        var block = blocks[index(x, y, depth)];
        return block == null ? Blocks.AIR : block;
    }

    private boolean contains(int x, int y, int depth, int margin) {
        return Math.abs(x) <= radius + margin && y >= -margin && y < height + margin
                && depth >= minDepth - margin && depth <= maxDepth() + margin;
    }

    public boolean contains(BlockPos origin, Direction facing, BlockPos pos, int margin) {
        int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ();
        var side = facing.getCounterClockWise();
        return contains(dx * side.getStepX() + dz * side.getStepZ(), pos.getY() - origin.getY(),
                -dx * facing.getStepX() - dz * facing.getStepZ(), margin);
    }

    /** Exactly the union of physical cells and the air checked by obstruction(). */
    boolean affectsFormation(BlockPos origin, Direction facing, BlockPos pos) {
        int dx = pos.getX() - origin.getX(), dz = pos.getZ() - origin.getZ();
        var side = facing.getCounterClockWise();
        int x = dx * side.getStepX() + dz * side.getStepZ();
        int y = pos.getY() - origin.getY();
        int depth = -dx * facing.getStepX() - dz * facing.getStepZ();
        if (!contains(x, y, depth, 0)) return false;
        return blocks[index(x, y, depth)] != null
                || Math.max(Math.abs(x), Math.abs(depth - centerDepth())) <= clearance[y];
    }

    public BlockPos minCorner(BlockPos origin, Direction facing) {
        return origin.relative(facing.getCounterClockWise(), -radius).relative(facing.getOpposite(), minDepth);
    }

    public BlockPos maxCorner(BlockPos origin, Direction facing) {
        return origin.relative(facing.getCounterClockWise(), radius).relative(facing.getOpposite(), maxDepth()).above(height - 1);
    }

    public boolean loaded(Level level, BlockPos origin, Direction facing) {
        if (level.isOutsideBuildHeight(origin) || level.isOutsideBuildHeight(origin.getY() + height - 1)) return false;
        var a = minCorner(origin, facing);
        var b = maxCorner(origin, facing);
        for (int x = Math.min(a.getX(), b.getX()) >> 4; x <= (Math.max(a.getX(), b.getX()) >> 4); x++) {
            for (int z = Math.min(a.getZ(), b.getZ()) >> 4; z <= (Math.max(a.getZ(), b.getZ()) >> 4); z++) {
                if (!level.hasChunk(x, z)) return false;
            }
        }
        return true;
    }

    /** Called only on a loaded volume, on a dirty formation or explicit build. No allocation per voxel. */
    public BlockPos obstruction(Level level, BlockPos origin, Direction facing) {
        var side = facing.getCounterClockWise();
        int sx = side.getStepX(), sz = side.getStepZ();
        var pos = new BlockPos.MutableBlockPos();
        for (int y = 0; y < height; y++) {
            int r = clearance[y];
            if (r < 0) continue;
            for (int d = centerDepth() - r; d <= centerDepth() + r; d++) {
                int x0 = origin.getX() - d * facing.getStepX();
                int z0 = origin.getZ() - d * facing.getStepZ();
                int i = index(-r, y, d);
                for (int x = -r; x <= r; x++, i++) {
                    if (blocks[i] != null) continue;
                    pos.set(x0 + x * sx, origin.getY() + y, z0 + x * sz);
                    if (!level.getBlockState(pos).isAir()) return pos.immutable();
                }
            }
        }
        return null;
    }

    private static JsonObject read(String name) {
        try (var stream = HollowBlueprint.class.getResourceAsStream("/ae2ts/blueprints/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream, name),
                    StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + name, e);
        }
    }

    private static Block block(String name) {
        var id = ResourceLocation.parse(name);
        if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException("Unknown hollow block " + id);
        return BuiltInRegistries.BLOCK.get(id);
    }

    private static HollowBlueprint readOpen() {
        var json = read("hollow_dimension_open");
        var palette = new ArrayList<Block>();
        for (var item : json.getAsJsonArray("palette")) palette.add(block(item.getAsString()));
        var all = new ArrayList<Cell>(36784);
        var parts = new HashMap<String, List<Cell>>();
        for (var entry : json.getAsJsonObject("parts").entrySet()) {
            var cells = new ArrayList<Cell>();
            for (var raw : entry.getValue().getAsJsonArray()) {
                var row = raw.getAsJsonArray();
                int x = row.get(0).getAsInt(), y = row.get(1).getAsInt(), depth = row.get(2).getAsInt();
                int count = row.get(3).getAsInt();
                var material = palette.get(row.get(4).getAsInt());
                for (int dx = 0; dx < count; dx++) cells.add(new Cell(x + dx, y, depth, material));
            }
            all.addAll(cells);
            parts.put(entry.getKey(), List.copyOf(cells));
        }
        // Piece order is independent of the order of JSON keys. Each face has its own pivot normal.
        var pieces = new ArrayList<List<Cell>>();
        pieces.add(parts.get("core"));
        for (int layer = 1; layer <= 6; layer++) {
            for (String face : List.of("right", "left", "top", "bottom", "back", "front")) {
                pieces.add(parts.get(face + "_" + layer));
            }
        }
        pieces.add(parts.get("lower_outer"));
        pieces.add(parts.get("lower_inner"));
        if (all.size() != 36784 || parts.size() != 40 || !parts.containsKey("static")) {
            throw new IllegalStateException("Invalid open dimension cube");
        }
        var size = json.getAsJsonArray("size");
        var min = json.getAsJsonArray("min");
        var center = json.getAsJsonArray("center");
        return new HollowBlueprint(size.get(0).getAsInt() / 2, size.get(1).getAsInt(), min.get(2).getAsInt(),
                center.get(1).getAsInt(), all, pieces, List.of());
    }

    private static Vector3f vector(JsonArray a) {
        return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
    }

    private static HollowBlueprint readLegacy() {
        var json = read("hollow_dimension");
        var all = new ArrayList<Cell>();
        for (var raw : json.getAsJsonArray("blocks")) {
            var row = raw.getAsJsonArray();
            all.add(new Cell(row.get(0).getAsInt(), row.get(1).getAsInt(), row.get(2).getAsInt(),
                    block(row.get(3).getAsString())));
        }
        if (all.size() != 4080) throw new IllegalStateException("Invalid legacy dimension cube");
        var pieces = new ArrayList<List<Cell>>();
        pieces.add(all.stream().filter(c -> {
            int r = Math.max(Math.abs(c.x()), Math.abs(c.depth() - 24));
            return c.y() == 24 && r > 2 && r < 21;
        }).toList());
        var moving = all.subList(3198, 4080);
        var dome = org.ae2ts.ae2ts.block.DomeAssemblyUnitRegistration.BLOCK.get();
        pieces.add(moving.stream().filter(c -> c.block() == dome).toList());
        var byPos = new HashMap<BlockPos, Cell>();
        for (var c : moving) byPos.put(new BlockPos(c.x(), c.y(), c.depth()), c);
        var links = new ArrayList<Link>();
        for (var raw : json.getAsJsonArray("links")) {
            var link = raw.getAsJsonObject();
            var group = new ArrayList<Cell>();
            for (var item : link.getAsJsonArray("cells")) {
                var p = item.getAsJsonArray();
                group.add(byPos.get(new BlockPos(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt())));
            }
            var cells = List.copyOf(group);
            pieces.add(cells);
            links.add(new Link(vector(link.getAsJsonArray("start")), vector(link.getAsJsonArray("end")), cells));
        }
        if (links.size() != 24) throw new IllegalStateException("Invalid legacy links");
        return new HollowBlueprint(24, 49, 0, 24, all, pieces, links);
    }
}
