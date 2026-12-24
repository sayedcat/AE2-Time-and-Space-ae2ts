package org.ae2ts.ae2ts.meinterface;

import appeng.api.stacks.AEKey;
import net.neoforged.fml.ModList;

final class InterfaceFluxSupport {
    private InterfaceFluxSupport() {}

    static AEKey key() {
        return ModList.get().isLoaded("appflux") ? Loaded.KEY : null;
    }

    static long outputLimit() {
        return ModList.get().isLoaded("appflux") ? Loaded.outputLimit() : 0;
    }

    private static final class Loaded {
        static final AEKey KEY = com.glodblock.github.appflux.common.me.key.FluxKey.of(
                com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);

        static long outputLimit() {
            return com.glodblock.github.appflux.config.AFConfig.getFluxAccessorIO();
        }
    }
}
