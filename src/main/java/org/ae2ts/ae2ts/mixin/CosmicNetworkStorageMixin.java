package org.ae2ts.ae2ts.mixin;

import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.me.storage.*;
import org.ae2ts.ae2ts.storage.cosmic.CosmicCellInventory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.ae2ts.ae2ts.storage.cosmic.CosmicCounterScope;
import java.util.*;

@Mixin(value=NetworkStorage.class,remap=false)
public abstract class CosmicNetworkStorageMixin {
    @WrapMethod(method="getAvailableStacks")
    private void cosmicAmounts(KeyCounter out,Operation<Void> original){
        // Keep the outer enumeration scope alive across storage-bus subnets.
        // Ordinary networks never enable the cosmic saturation flag.
        CosmicCounterScope.enter();
        try{original.call(out);}finally{CosmicCounterScope.leave();}
    }
}
