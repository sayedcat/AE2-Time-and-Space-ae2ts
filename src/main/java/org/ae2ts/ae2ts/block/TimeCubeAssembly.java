package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class TimeCubeAssembly {
    public static final int RADIUS = 3;

    public static Block enclosureBlock(int x, int y, int z) {
        return switch (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)))) {
            case 2 -> TimeUnitRegistration.ENTROPY_REDUCTION.block().get();
            case 3 -> FieldFoundationRegistration.FIELD_SHELL.get();
            default -> null;
        };
    }

    public static boolean enclosureComplete(Level level, BlockPos port) {
        var center = TimeCoreAssembly.center(port);
        for (int x = -RADIUS; x <= RADIUS; x++) for (int y = -RADIUS; y <= RADIUS; y++) for (int z = -RADIUS; z <= RADIUS; z++) {
            var required = enclosureBlock(x, y, z);
            if (required == null) continue;
            var pos = center.offset(x, y, z);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)
                    || !level.getBlockState(pos).is(required)) return false;
        }
        return true;
    }

    public static boolean complete(Level level, BlockPos port) {
        int core=TimeCoreAssembly.recognized(level, port), instant=0;
        if (core < 0 || !enclosureComplete(level, port)) return false;
        var center = TimeCoreAssembly.center(port);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (distance == 0) continue;
            var pos = center.offset(x, y, z);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return false;
            var state = level.getBlockState(pos);
            if (distance == 1) {
                if (!state.is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get())) return false;
            } else if (state.is(AeUnitRegistration.INSTANT_EXECUTION.block().get())) {
                if (core < 2 || ++instant > 4) return false;
            } else if (!state.is(TimeUnitRegistration.MEMORY.block().get())
                    && !state.is(TimeUnitRegistration.PARALLEL.block().get())) return false;
        }
        return true;
    }

    /** Only the twenty configurable edge/corner cells count, never faces or nearby blocks. */
    public static int instantUnits(Level level, BlockPos port) {
        int count=0;
        for (var pos:TimeCubeUnitControl.cells(port))
            if (level.hasChunkAt(pos)&&level.getBlockState(pos).is(AeUnitRegistration.INSTANT_EXECUTION.block().get()))count++;
        return count;
    }

    public static Block referenceBlock(int x, int y, int z) {
        var enclosure = enclosureBlock(x, y, z);
        if (enclosure != null) return enclosure;
        int distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
        if (distance == 0) return TimeCoreRegistration.STABILITY.block().get();
        if (distance == 1) return TimeUnitRegistration.ENTROPY_REDUCTION.block().get();
        return switch (Math.floorMod(x + y + z, 3)) {
            case 0 -> TimeUnitRegistration.MEMORY.block().get();
            case 1 -> TimeUnitRegistration.MEMORY.block().get();
            default -> TimeUnitRegistration.PARALLEL.block().get();
        };
    }

    private TimeCubeAssembly() { }
}
