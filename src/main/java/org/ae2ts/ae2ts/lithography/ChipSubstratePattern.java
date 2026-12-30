package org.ae2ts.ae2ts.lithography;

import java.util.Arrays;
import java.util.List;

/** The right-to-left strokes shown by JEI also define the exact export mask. */
public final class ChipSubstratePattern {
    /** Rows are numbered from 1 at the top, as in the cutting instructions. */
    public record Cut(int firstRow, int lastRow, int length) {}

    public static final ChipSubstratePattern FIRST = new ChipSubstratePattern(new int[16],
            new Cut(1, 1, 6), new Cut(7, 7, 7), new Cut(8, 12, 1), new Cut(13, 13, 16));
    public static final ChipSubstratePattern SECOND = new ChipSubstratePattern(rotate(FIRST.rows, true),
            new Cut(4, 4, 12), new Cut(10, 10, 6));
    public static final ChipSubstratePattern FINISHED = new ChipSubstratePattern(rotate(SECOND.rows, true));

    private final int[] rows;
    private final List<Cut> cuts;

    private ChipSubstratePattern(int[] rows, Cut... cuts) {
        this.rows = rows;
        this.cuts = List.of(cuts);
        for (var cut : cuts) {
            int fromRight = 0xffff ^ (0xffff >>> cut.length());
            for (int row = cut.firstRow() - 1; row < cut.lastRow(); row++) rows[row] |= fromRight;
        }
    }

    public List<Cut> cuts() { return cuts; }
    public boolean etched(int x, int y) { return (rows[y] & (1 << x)) != 0; }
    boolean matches(int[] wafer) { return Arrays.equals(rows, wafer); }

    static int[] rotate(int[] rows, boolean clockwise) {
        int[] rotated = new int[16];
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if ((rows[y] & (1 << x)) != 0) {
                    rotated[clockwise ? x : 15 - x] |= 1 << (clockwise ? 15 - y : y);
                }
            }
        }
        return rotated;
    }
}
