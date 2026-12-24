package org.ae2ts.ae2ts.provider;

import java.util.function.BooleanSupplier;

public final class RemoteAssemblerOutput {
    private static final ThreadLocal<Boolean> REMOTE = ThreadLocal.withInitial(() -> false);

    private RemoteAssemblerOutput() {}

    public static boolean isRemoteDispatch() { return REMOTE.get(); }

    public static boolean dispatch(BooleanSupplier push) {
        boolean previous = REMOTE.get();
        REMOTE.set(true);
        try { return push.getAsBoolean(); }
        finally {
            if (previous) REMOTE.set(true);
            else REMOTE.remove();
        }
    }
}
