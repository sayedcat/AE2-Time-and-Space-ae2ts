package org.ae2ts.ae2ts.lithography;

import java.util.ArrayList;
import java.util.List;

/** One real, right-to-left cut per instruction, sharing the manual/JEI stencil. */
public final class RotorProgram {
    public static final int CELL_TICKS = 10;
    private static final List<Cell> PATH = path();

    public record Cell(int row, int column, int quarterTurns) {}

    public static int size() { return PATH.size(); }
    public static Cell cell(int step) { return PATH.get(step); }

    private static List<Cell> path() {
        var first = ChipSubstratePattern.FIRST.cuts();
        var second = ChipSubstratePattern.SECOND.cuts();
        var path = new ArrayList<Cell>();
        // Interleave the two orientations. The full-width stroke can be made from
        // either end, so cut it last in the final orientation, with no dummy spins.
        stroke(path, first.getFirst(), 0);
        stroke(path, second.getFirst(), 1);
        for (int i = 1; i < first.size() - 1; i++) stroke(path, first.get(i), 0);
        for (int i = 1; i < second.size(); i++) stroke(path, second.get(i), 1);
        var full = first.getLast();
        if (full.length() != 16) throw new IllegalStateException("Expected a full-width finishing stroke");
        stroke(path, new ChipSubstratePattern.Cut(17 - full.lastRow(), 17 - full.firstRow(), 16), 2);
        int[] mask = new int[16];
        for (int n = 0; n < path.size(); n++) {
            var cell = path.get(n);
            mask[cell.row] |= 1 << cell.column;
            if (n + 1 < path.size()) orient(mask, cell, path.get(n + 1));
        }
        if (!ChipSubstratePattern.FINISHED.matches(mask)) throw new IllegalStateException("Incorrect rotor stencil");
        return List.copyOf(path);
    }

    private static void stroke(List<Cell> cells, ChipSubstratePattern.Cut cut, int turns) {
        for (int y = cut.firstRow() - 1; y < cut.lastRow(); y++)
            for (int x = 15; x >= 16 - cut.length(); x--) cells.add(new Cell(y, x, turns));
    }

    static void orient(int[] rows, Cell prev, Cell next) {
        int delta = next.quarterTurns - prev.quarterTurns;
        if (delta != 0) {
            var rotated = ChipSubstratePattern.rotate(rows, delta > 0);
            System.arraycopy(rotated, 0, rows, 0, 16);
        }
    }

    /** The row carriage and wafer move during the first part of a new stroke. */
    public record Motion(float row, float angle, float offset, float beam) {}

    public static Motion motion(int step, float ticks) {
        var current = cell(step);
        var previous = step == 0 ? current : cell(step - 1);
        int delta = current.quarterTurns - previous.quarterTurns;
        int travel = delta != 0 ? 6 : current.row != previous.row ? 3 : 0;
        float t = travel == 0 ? 1 : Math.clamp(ticks / travel, 0f, 1f);
        float ease = t * t * (3 - 2 * t);
        float offset = 90 * delta * (ease - 1);
        return new Motion(previous.row + (current.row - previous.row) * ease,
                current.quarterTurns * 90 + offset, offset,
                Math.clamp((ticks - travel) / (CELL_TICKS - travel), 0f, 1f));
    }

    private RotorProgram() {}
}
