package org.ae2ts.ae2ts.spatial;

public record SpatialCapacity(boolean complete, int patterns, int assemblers, int matterUnits) {
    public SpatialCapacity(boolean complete,int patterns,int assemblers){this(complete,patterns,assemblers,0);}
    public static final SpatialCapacity EMPTY = new SpatialCapacity(false, 0, 0, 0);
    /** Retained source compatibility; the removed six-unit route is never enabled. */
    public boolean equivalent(){return false;}
    public long parallel() { return complete ? parallel(assemblers) : 0; }
    public int slots() { return complete ? patterns * 512 : 0; }
    public static long parallel(int units) {
        return 100_000_000L + Math.max(0, units) * 250_000_000L;
    }
    public static boolean face(int x, int y, int z) { return Math.abs(x)+Math.abs(y)+Math.abs(z)==1; }
}
