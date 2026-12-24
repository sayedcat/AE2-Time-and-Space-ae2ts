package org.ae2ts.ae2ts.terminal;

import appeng.api.stacks.AEKey;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.PinnedKeys;
import appeng.client.gui.widgets.ISortSource;
import java.lang.reflect.Method;
import java.time.Instant;

final class TerminalPins {
    private record Eco(Class<?> host, Method networkId, Method pinInfo) {}
    private static final Eco ECO = findEco();
    private static Eco findEco() {
        try {
            var host = Class.forName("cn.dancingsnow.neoecoae.api.me.menu.ECONetworkIdHost");
            var jobs = Class.forName("cn.dancingsnow.neoecoae.client.gui.crafting.ECONetworkPinnedJobs");
            return new Eco(host, host.getMethod("neoecoae$getNetworkId"), jobs.getMethod("getPinInfo", long.class, AEKey.class));
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            return null; // Older ECO and installations without ECO retain native pins.
        }
    }
    private final long networkId;
    TerminalPins(ISortSource sort) {
        long id = 0;
        if (ECO != null && sort instanceof MEStorageScreen<?> screen && ECO.host.isInstance(screen.getMenu())) {
            try { id = (long) ECO.networkId.invoke(screen.getMenu()); }
            catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot read ECO terminal network", error); }
        }
        networkId = id;
    }
    PinnedKeys.PinInfo info(AEKey key) {
        if (networkId > 0) {
            try {
                var info = (PinnedKeys.PinInfo) ECO.pinInfo.invoke(null, networkId, key);
                if (info != null) return info;
            } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot read ECO network pins", error); }
        }
        return PinnedKeys.getPinInfo(key);
    }
    boolean isPinned(AEKey key) { return info(key) != null; }
    Instant since(AEKey key) {
        var info = info(key);
        return info == null ? Instant.MAX : info.since;
    }
}
