package org.ae2ts.ae2ts.block;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint.Cell;

/** Moving parts in the same local coordinates as the physical shell. */
public final class TimeArrayMovement {
    public record Group(String key, BlockPos pivot, int period, List<Cell> cells) {
        public float angle(double seconds) {
            return (float) (-Math.TAU * (seconds % 120) / period);
        }
    }

    private static final class Data {
        static final List<Group> GROUPS = read();
        static final List<Cell> CELLS = GROUPS.stream().flatMap(group -> group.cells().stream()).toList();
    }

    public static List<Group> groups() { return Data.GROUPS; }
    public static List<Cell> cells() { return Data.CELLS; }

    private static BlockPos point(JsonElement raw) {
        var a = raw.getAsJsonArray();
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    private static List<Group> read() {
        var remaining = new HashMap<BlockPos, Cell>();
        for (var cell : RecursiveTimeEntropyBlueprint.cells()) remaining.put(cell.offset(), cell);
        var groups = new ArrayList<Group>();
        try (var stream = TimeArrayMovement.class.getResourceAsStream("/ae2ts/blueprints/time_array_movement.json")) {
            var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8);
            for (var raw : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("groups")) {
                var group = raw.getAsJsonObject();
                var key = group.get("key").getAsString();
                int period = group.get("period_s").getAsInt();
                if (period == 0 || 120 % period != 0) throw new IllegalStateException("Invalid period for " + key);
                var cells = new ArrayList<Cell>();
                for (var offset : group.getAsJsonArray("cells")) {
                    var pos = point(offset);
                    var cell = remaining.remove(pos);
                    if (cell == null) throw new IllegalStateException("Duplicate or missing " + key + " block " + pos);
                    cells.add(cell);
                }
                groups.add(new Group(key, point(group.get("center")), period, List.copyOf(cells)));
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load astronomical clock motion", e);
        }
        return List.copyOf(groups);
    }

    private TimeArrayMovement() {}
}
