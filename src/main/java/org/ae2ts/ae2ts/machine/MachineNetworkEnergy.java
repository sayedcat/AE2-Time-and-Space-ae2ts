package org.ae2ts.ae2ts.machine;

import appeng.api.config.*;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import net.neoforged.fml.ModList;

public final class MachineNetworkEnergy {
    private static final class Flux {
        static final AEKey KEY=com.glodblock.github.appflux.common.me.key.FluxKey.of(com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
    }
    public static double extractFE(IGrid grid,IActionSource source,double requested){
        if(grid==null||!Double.isFinite(requested)||requested<=0)return 0;
        long flux=0;
        if(ModList.get().isLoaded("appflux")){
            // FE resources are integral. Fractional recipe debts stay exact and use AE.
            long whole=requested>=Long.MAX_VALUE?Long.MAX_VALUE:(long)Math.floor(requested);
            if(whole>0)flux=grid.getStorageService().getInventory().extract(Flux.KEY,whole,Actionable.MODULATE,source);
        }
        double left=Math.max(0,requested-flux);
        double ae=left>0?grid.getEnergyService().extractAEPower(PowerUnit.FE.convertTo(PowerUnit.AE,left),Actionable.MODULATE,PowerMultiplier.CONFIG):0;
        return Math.min(requested,flux+PowerUnit.AE.convertTo(PowerUnit.FE,ae));
    }
    private MachineNetworkEnergy(){}
}
