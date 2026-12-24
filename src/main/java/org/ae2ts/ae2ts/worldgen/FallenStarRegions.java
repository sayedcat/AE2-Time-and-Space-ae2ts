package org.ae2ts.ae2ts.worldgen;

public final class FallenStarRegions {
    public static final int REGION_CHUNKS = 50;

    public static int regionCoordinate(int chunk) { return Math.floorDiv(chunk, REGION_CHUNKS); }

    private FallenStarRegions() {}
}
