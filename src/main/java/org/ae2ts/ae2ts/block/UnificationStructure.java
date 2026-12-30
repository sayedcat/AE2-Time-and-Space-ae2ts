package org.ae2ts.ae2ts.block;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The frame is controller-relative. Each moving mesh uses its own half-block grid. */
public final class UnificationStructure {
    public static final int MIN_Y = -10, MAX_Y = 51, RADIUS = 34, CENTER_Y = 20;
    public record Cell(BlockPos pos, Block block) {}
    public record Group(int index, List<Cell> cells) {}

    private static final class Data {
        static final List<Group> GROUPS = load();
        static final Map<Block, Integer> MATERIALS = count(GROUPS.getFirst().cells());
    }

    public static List<Cell> cells() { return Data.GROUPS.getFirst().cells(); }
    public static List<Group> movingParts() { return Data.GROUPS.subList(1, Data.GROUPS.size()); }
    public static int controllerHeight() { return 1 - MIN_Y; }
    public static Map<Block, Integer> materials() { return Data.MATERIALS; }

    private static Map<Block, Integer> count(List<Cell> cells) {
        var counts = new LinkedHashMap<Block, Integer>();
        for (var cell : cells) counts.merge(cell.block(), 1, Integer::sum);
        return Collections.unmodifiableMap(counts);
    }

    private static List<Group> load() {
        try (var stream = UnificationStructure.class.getResourceAsStream("/data/ae2ts/structure_design/spacetime_altar.json");
             var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            var palette = root.getAsJsonArray("palette");
            var blocks = new Block[palette.size()];
            var groups = new ArrayList<Group>();
            var controller = root.getAsJsonArray("controller");
            var origin = new BlockPos(controller.get(0).getAsInt(), controller.get(1).getAsInt(), controller.get(2).getAsInt());
            if (!origin.equals(new BlockPos(0, -CENTER_Y, 0))) throw new IllegalStateException("Invalid frame origin");
            for (var element : root.getAsJsonArray("groups")) {
                var group = element.getAsJsonObject();
                int index = group.get("index").getAsInt();
                boolean frame = index == 0;
                if (index != groups.size() || group.get("physical").getAsBoolean() != frame
                        || group.get("scale").getAsDouble() != (frame ? 1 : .5))
                    throw new IllegalStateException("Invalid orrery group " + index);
                var cells = new ArrayList<Cell>();
                var seen = new HashSet<BlockPos>();
                for (var entry : group.getAsJsonArray("runs")) {
                    var run = entry.getAsJsonArray();
                    int x = run.get(0).getAsInt(), y = run.get(1).getAsInt(), z = run.get(2).getAsInt();
                    int length = run.get(3).getAsInt(), material = run.get(4).getAsInt();
                    if (blocks[material] == null) {
                        var id = ResourceLocation.parse(palette.get(material).getAsString());
                        blocks[material] = BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(
                                () -> new IllegalStateException("Unknown orrery block " + id));
                    }
                    for (int i = 0; i < length; i++) {
                        var pos = new BlockPos(x + i, y, z);
                        if (frame) pos = pos.subtract(origin);
                        if (!seen.add(pos)) throw new IllegalStateException("Duplicate cell in group " + index);
                        cells.add(new Cell(pos, blocks[material]));
                    }
                }
                if (cells.size() != group.get("count").getAsInt()) throw new IllegalStateException("Incomplete group " + index);
                groups.add(new Group(index, List.copyOf(cells)));
            }
            if (groups.size() != 5 || !groups.getFirst().cells().contains(
                    new Cell(BlockPos.ZERO, UnificationSquareControllerRegistration.BLOCK.get())))
                throw new IllegalStateException("Incomplete orrery assembly");
            return List.copyOf(groups);
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot read orrery assembly", ex);
        }
    }

    public static boolean matches(Level level, BlockPos origin) {
        if (level.isOutsideBuildHeight(origin.getY() + MIN_Y) || level.isOutsideBuildHeight(origin.getY() + MAX_Y)) return false;
        var pos = new BlockPos.MutableBlockPos();
        for (var cell : cells()) {
            pos.setWithOffset(origin, cell.pos());
            if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(cell.block())) return false;
        }
        return true;
    }

    private UnificationStructure() {}
}
