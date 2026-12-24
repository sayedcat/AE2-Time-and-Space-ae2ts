package org.ae2ts.ae2ts.crafting.amount;

public final class InfiniteOrderSupport {
    private InfiniteOrderSupport() {}
    public static boolean unlimited(long bytes) { return bytes == Long.MAX_VALUE; }
    public static boolean fits(long bytes,ExactCount required) {
        return unlimited(bytes) || required.compareTo(ExactCount.of(Math.max(0,bytes))) <= 0;
    }
}
