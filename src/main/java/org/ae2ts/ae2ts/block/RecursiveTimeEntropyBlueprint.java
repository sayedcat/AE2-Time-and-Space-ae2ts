package org.ae2ts.ae2ts.block;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public final class RecursiveTimeEntropyBlueprint {
    public record Cell(BlockPos offset, Block block) {}
    private static List<Cell> cells;
    private static final Map<net.minecraft.core.Direction,List<Cell>> oriented = new java.util.EnumMap<>(net.minecraft.core.Direction.class);

    public static BlockPos orient(BlockPos p, net.minecraft.core.Direction front) {
        if(front==net.minecraft.core.Direction.UP)return new BlockPos(p.getX(),p.getY(),p.getZ());
        if(front==net.minecraft.core.Direction.DOWN)return new BlockPos(p.getX(),-p.getY(),-p.getZ());
        // South-facing blueprint coordinates are (x, -z, y). Keep the clock right-handed.
        var right=front.getCounterClockWise();
        return new BlockPos(right.getStepX()*p.getX()+front.getStepX()*p.getY(),
                -p.getZ(),right.getStepZ()*p.getX()+front.getStepZ()*p.getY());
    }
    public static BlockPos local(BlockPos p, net.minecraft.core.Direction front) {
        var x=orient(new BlockPos(1,0,0),front);var y=orient(new BlockPos(0,1,0),front);var z=orient(new BlockPos(0,0,1),front);
        return new BlockPos(p.getX()*x.getX()+p.getY()*x.getY()+p.getZ()*x.getZ(),p.getX()*y.getX()+p.getY()*y.getY()+p.getZ()*y.getZ(),p.getX()*z.getX()+p.getY()*z.getY()+p.getZ()*z.getZ());
    }
    public static synchronized List<Cell> cells(net.minecraft.world.level.block.state.BlockState port) {
        var front=port.getValue(AccessPortBlock.FACING);
        return oriented.computeIfAbsent(front,f->cells().stream().map(c->new Cell(orient(c.offset(),f),c.block())).toList());
    }

    public static synchronized List<Cell> cells() {
        if (cells != null) return cells;
        String path = "/ae2ts/blueprints/recursive_time_entropy_array.json";
        try (var input = RecursiveTimeEntropyBlueprint.class.getResourceAsStream(path)) {
            if (input == null) throw new IllegalStateException("Missing multiblock blueprint " + path);
            var data = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            List<Block> palette = new ArrayList<>();
            for (var entry : data.getAsJsonArray("palette")) {
                var id = ResourceLocation.parse(entry.getAsString());
                if (!BuiltInRegistries.BLOCK.containsKey(id)) throw new IllegalStateException("Unknown blueprint block " + id);
                palette.add(BuiltInRegistries.BLOCK.get(id));
            }
            List<Cell> result = new ArrayList<>();
            for (var entry : data.getAsJsonArray("runs")) {
                var run = entry.getAsJsonArray();
                for (int dx = 0; dx < run.get(3).getAsInt(); dx++) {
                    var offset = new BlockPos(run.get(0).getAsInt()+dx, run.get(1).getAsInt(), run.get(2).getAsInt());
                    // The shell file marks the socket with a constraint cube. The assembled
                    // reference and material list show the default, interchangeable core.
                    var block = offset.equals(REAR) ? TimeCoreRegistration.STABILITY.block().get()
                            : palette.get(run.get(4).getAsInt());
                    result.add(new Cell(offset, block));
                }
            }
            cells = List.copyOf(result);
            return cells;
        } catch (java.io.IOException error) { throw new IllegalStateException("Cannot read multiblock blueprint", error); }
    }

    static final BlockPos REAR = new BlockPos(0, -15, 0);
    public static BlockPos rear(AccessPortBlockEntity port){return port.getBlockPos().relative(port.getBlockState().getValue(AccessPortBlock.FACING).getOpposite(),15);}
    public static int core(AccessPortBlockEntity port){var level=port.getLevel();var p=rear(port);if(level==null||!level.hasChunkAt(p))return -1;for(int i=0;i<TimeCoreAssembly.CORES.size();i++)if(level.getBlockState(p).is(TimeCoreAssembly.CORES.get(i).block().get()))return i;return -1;}
    public static boolean rearOffset(BlockPos p,net.minecraft.world.level.block.state.BlockState state){return p.equals(orient(REAR,state.getValue(AccessPortBlock.FACING)));}
    public static boolean matches(net.minecraft.world.level.block.state.BlockState actual,Cell c,net.minecraft.world.level.block.state.BlockState port){return actual.is(c.block())||rearOffset(c.offset(),port)&&TimeCoreAssembly.CORES.stream().anyMatch(e->actual.is(e.block().get()));}
    public static Map<Block, Integer> materials() {
        Map<Block, Integer> result = new LinkedHashMap<>();
        cells().forEach(cell -> result.merge(cell.block(), 1, Integer::sum));
        return result;
    }
    private RecursiveTimeEntropyBlueprint() {}
}
