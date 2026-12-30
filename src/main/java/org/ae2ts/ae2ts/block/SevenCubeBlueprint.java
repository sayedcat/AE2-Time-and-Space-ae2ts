package org.ae2ts.ae2ts.block;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** Complete 7x7x7 volumes, including the air required in cutouts and between pillars. */
public final class SevenCubeBlueprint {
    public record Cell(int x, int y, int depth, Block block) {}

    public static List<Cell> read(String name, int bottom, Block controller) {
        var path = "/ae2ts/blueprints/" + name + ".json";
        try (var in = SevenCubeBlueprint.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing " + path);
            var data = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            var cells = new ArrayList<Cell>(343);
            var seen = new HashSet<BlockPos>();
            for (var entry : data.getAsJsonArray("cells")) {
                var row = entry.getAsJsonArray();
                int x = row.get(0).getAsInt(), y = row.get(1).getAsInt(), depth = row.get(2).getAsInt();
                var id = ResourceLocation.parse(row.get(3).getAsString());
                var pos = new BlockPos(x, y, depth);
                if (x < -3 || x > 3 || y < bottom || y >= bottom + 7 || depth < 0 || depth > 6
                        || !seen.add(pos) || !BuiltInRegistries.BLOCK.containsKey(id)) {
                    throw new IllegalStateException("Invalid " + name + " cell " + pos + " " + id);
                }
                var block = BuiltInRegistries.BLOCK.get(id);
                if (pos.equals(BlockPos.ZERO) != (block == controller)) {
                    throw new IllegalStateException("Misplaced " + name + " controller");
                }
                cells.add(new Cell(x, y, depth, block));
            }
            if (cells.size() != 343) throw new IllegalStateException("Incomplete " + name);
            return List.copyOf(cells);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load " + path, e);
        }
    }

    private SevenCubeBlueprint() {}
}
