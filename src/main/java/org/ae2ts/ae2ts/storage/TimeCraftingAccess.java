package org.ae2ts.ae2ts.storage;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import org.ae2ts.ae2ts.substance.TimeKey;
import java.util.function.LongSupplier;

/** Authorizes only the exact source of a CPU settlement, on its calling thread. */
public final class TimeCraftingAccess {
    private static final ThreadLocal<IActionSource> SOURCE = new ThreadLocal<>();

    public static boolean permits(IActionSource source) {
        return source != null && SOURCE.get() == source;
    }

    /** Scope one real storage operation; preserve acceptance counts and nested callers. */
    public static long call(AEKey key, IActionSource source, LongSupplier action) {
        if (key != TimeKey.INSTANCE) return action.getAsLong();
        var previous = SOURCE.get();
        try {
            if (source == null) SOURCE.remove();
            else SOURCE.set(source);
            return action.getAsLong();
        } finally {
            if (previous == null) SOURCE.remove();
            else SOURCE.set(previous);
        }
    }

    private TimeCraftingAccess() {}
}
