package org.ae2ts.ae2ts.vector;

import java.util.Collection;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity;

/** Optional native kinetics is never resolved without Create installed. */
public final class VectorKinetics {
    public static void refresh(ServerLevel level, Collection<TimeTechInterfaceBlockEntity> hosts) {
        if(ModList.get().isLoaded("create")) org.ae2ts.ae2ts.compat.create.VectorKineticNetwork.refresh(level,hosts);
    }
    public static void unload(ServerLevel level) {
        if(ModList.get().isLoaded("create")) org.ae2ts.ae2ts.compat.create.VectorKineticNetwork.unload(level);
    }
    private VectorKinetics() {}
}
