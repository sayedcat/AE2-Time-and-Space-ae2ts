package org.ae2ts.ae2ts.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public final class TimeCubeCapacity {
    public static final long BYTES_PER_GIB = 1L << 30;
    public static final long MEMORY_BYTES_PER_UNIT = 2 * BYTES_PER_GIB;
    public static final int PARALLEL_PER_UNIT = 256;

    public static int multiplier(int coreIndex) {
        return switch (coreIndex) {
            case 0 -> 4;  // Stability
            case 1 -> 16; // Computation
            case 2 -> 32; // Reversal
            default -> 0; // Euler uses fixed capacity rather than a module multiplier.
        };
    }

    public record Snapshot(int coreIndex, int memoryUnits, int parallelUnits, boolean entropyComplete) {
        public static final Snapshot EMPTY = new Snapshot(-1, 0, 0, false);
        public boolean euler() { return coreIndex == 3; }
        public boolean available() { return entropyComplete && (euler() || multiplier(coreIndex) > 0); }
        public long memoryBytes() {
            return !available() ? 0 : euler() ? Long.MAX_VALUE : memoryUnits * MEMORY_BYTES_PER_UNIT * multiplier(coreIndex);
        }
        public long parallelism() {
            return !available() ? 0 : euler() ? Long.MAX_VALUE : (long) parallelUnits * PARALLEL_PER_UNIT * multiplier(coreIndex);
        }
    }

    public static Snapshot inspect(Level level, BlockPos port) {
        // Capacity is available only after the complete layered cube has formed.
        // The outer shell and the six entropy cells alone are not sufficient:
        // a missing core or an invalid one of the twenty inner cells must not
        // leave stale memory/parallel values visible in the port screen while
        // the Jade status correctly reports a partial structure.
        if (!TimeCubeAssembly.complete(level, port)) return Snapshot.EMPTY;
        int coreIndex = TimeCoreAssembly.recognized(level, port);
        var center = TimeCoreAssembly.center(port);
        int memory = 0, parallel = 0;
        boolean entropyComplete = TimeCubeAssembly.enclosureComplete(level, port);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int distance = Math.abs(x) + Math.abs(y) + Math.abs(z);
            if (distance == 0) continue;
            var pos = center.offset(x, y, z);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return Snapshot.EMPTY;
            var state = level.getBlockState(pos);
            if (distance == 1) {
                entropyComplete &= state.is(TimeUnitRegistration.ENTROPY_REDUCTION.block().get());
            } else if (state.is(TimeUnitRegistration.MEMORY.block().get())) {
                memory++;
            } else if (state.is(TimeUnitRegistration.PARALLEL.block().get())) {
                parallel++;
            }
        }
        return new Snapshot(coreIndex, memory, parallel, entropyComplete);
    }

    private TimeCubeCapacity() { }
}
