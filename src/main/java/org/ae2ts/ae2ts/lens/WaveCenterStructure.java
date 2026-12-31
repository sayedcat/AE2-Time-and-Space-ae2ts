package org.ae2ts.ae2ts.lens;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.ae2ts.ae2ts.Ae2ts;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;
import org.ae2ts.ae2ts.block.PhotosensitivePortBlock;
import org.ae2ts.ae2ts.block.PolishedCrystalRegistration;
import org.ae2ts.ae2ts.block.SchedulerCatalog;
import org.ae2ts.ae2ts.block.SchedulerCatalog.Cell;

public final class WaveCenterStructure {
    // Bottom to top, north to south. Dots require air. The eight cut corners are outside.
    private static final String[][] LAYERS = {
        {" LLLLL ", "TBGGGBT", "SGGGGGS", "SGGGGGS", "SGGGGGS", "TBGGGBT", " LLLLL "},
        {"LLGGGLL", "L.....L", "G.....G", "G.....G", "G.....G", "B.....B", "LLGGGLL"},
        {"LGGLGGL", "G.....G", "G.....G", "G.....G", "G.....G", "G.....G", "LGGLGGL"},
        {"LGLCLGL", "G.....G", "G.....G", "W.....E", "G.....G", "G.....G", "LGLRLGL"},
        {"LGGLGGL", "G.....G", "G.....G", "G.....G", "G.....G", "G.....G", "LGGLGGL"},
        {"LLGGGLL", "L.....L", "G.....G", "G.....G", "G.....G", "L.....L", "LLGGGLL"},
        {" LLLLL ", "TBGGGBT", "SGGGGGS", "SGGUGGS", "SGGGGGS", "TBGGGBT", " LLLLL "}
    };
    private static final EnumMap<Direction,List<Cell>> CELLS = new EnumMap<>(Direction.class);
    static {
        for (Direction front : Direction.Plane.HORIZONTAL) {
            var list = new ArrayList<Cell>();
            for (int y=0; y<7; y++) for (int z=0; z<7; z++) for (int x=0; x<7; x++) {
                char symbol = LAYERS[y][z].charAt(x);
                if (symbol == ' ') continue;
                var pos = SchedulerCatalog.orient(new BlockPos(x-3,y-3,z),front);
                list.add(new Cell(pos,SchedulerCatalog.orient(state(symbol),front)));
            }
            CELLS.put(front,List.copyOf(list));
        }
    }

    private static BlockState state(char symbol) {
        return switch (symbol) {
            case '.' -> Blocks.AIR.defaultBlockState();
            case 'C' -> Ae2ts.ME_STANDARD_WAVE_FUNCTION_GENERATOR.get().defaultBlockState();
            case 'G' -> PolishedCrystalRegistration.GLASS_BLOCK.get().defaultBlockState();
            case 'L' -> PolishedCrystalRegistration.LUX_BLOCK.block().get().defaultBlockState();
            case 'S' -> PolishedCrystalRegistration.SPATIAL_BLOCK.block().get().defaultBlockState();
            case 'T' -> PolishedCrystalRegistration.TIME_BLOCK.block().get().defaultBlockState();
            case 'B' -> ConstraintCubeRegistration.TIME.get().defaultBlockState();
            case 'U' -> port(Direction.UP);
            case 'W' -> port(Direction.WEST);
            case 'E' -> port(Direction.EAST);
            case 'R' -> port(Direction.SOUTH);
            default -> throw new IllegalArgumentException("Unknown wave center cell " + symbol);
        };
    }

    private static BlockState port(Direction outward) {
        return Ae2ts.PHOTOSENSITIVE_PORT.get().defaultBlockState()
                .setValue(PhotosensitivePortBlock.FACING,outward)
                .setValue(PhotosensitivePortBlock.MODE,PhotosensitivePortBlock.Mode.PHOTOSENSITIVE);
    }

    public static List<Cell> cells(Direction front) { return CELLS.get(front); }

    public record Ports(List<BlockPos> inputs, BlockPos rear) {}

    // Existing generators have no facing property. Infer it from the actual shell.
    public static Ports find(Level level, BlockPos controller) {
        if (level.isOutsideBuildHeight(controller.above(3)) || level.isOutsideBuildHeight(controller.below(3))) return null;
        orientations: for (Direction front : Direction.Plane.HORIZONTAL) {
            var center = controller.relative(front.getOpposite(),3);
            var top = center.above(3);
            if (!level.hasChunkAt(top) || !level.getBlockState(top).equals(port(Direction.UP))) continue;
            for (var cell : cells(front)) {
                var pos = controller.offset(cell.pos());
                if (!level.hasChunkAt(pos)) continue orientations;
                var actual = level.getBlockState(pos);
                if (cell.state().isAir() ? !LensBeam.empty(actual) : !actual.equals(cell.state())) continue orientations;
            }
            return new Ports(List.of(top,center.relative(front.getClockWise(),3),
                    center.relative(front.getCounterClockWise(),3)),center.relative(front.getOpposite(),3));
        }
        return null;
    }

    private WaveCenterStructure() {}
}
