package org.ae2ts.ae2ts.compat.java25;

import net.minecraft.util.RandomSource;

public interface SharedRandomGuard {
    boolean JAVA_25 = Runtime.version().feature() == 25;
    void ae2ts$guardSharedRandom();

    static void protect(RandomSource source) {
        if (JAVA_25 && source instanceof SharedRandomGuard guard) guard.ae2ts$guardSharedRandom();
    }
}
