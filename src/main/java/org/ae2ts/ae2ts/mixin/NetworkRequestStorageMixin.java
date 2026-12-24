package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.ae2ts.ae2ts.request.NetworkRequestGate;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value=NetworkStorage.class,remap=false)
public abstract class NetworkRequestStorageMixin {
    @org.spongepowered.asm.mixin.Shadow private boolean mountsInUse;
    @WrapMethod(method="insert")
    private long incoming(AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){
        if(key==null||amount<=0)return 0;
        if(!mountsInUse&&org.ae2ts.ae2ts.compat.anomalous.AnomalousConversion.matches(key))
            return org.ae2ts.ae2ts.compat.anomalous.AnomalousConversion.insert((NetworkStorage)(Object)this,amount,mode,source);
        // Also protect a tool already on the cursor when the player opened a terminal.
        if(source.player().isPresent()&&key instanceof appeng.api.stacks.AEItemKey item
                &&item.getItem()==Item.ModItem.MOLECULAR_SCISSORS.get())return 0;
        if(org.ae2ts.ae2ts.dimension.CollapseEnergyStorage.blocked((NetworkStorage)(Object)this,key,source))return 0;
        return mountsInUse?original.call(key,amount,mode,source):NetworkRequestGate.insert((NetworkStorage)(Object)this,key,amount,mode,source,original);
    }
    @WrapMethod(method="extract")
    private long outgoing(AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original){
        if(key==null||amount<=0)return 0;
        if(org.ae2ts.ae2ts.dimension.CollapseEnergyStorage.blocked((NetworkStorage)(Object)this,key,source))return 0;
        return mountsInUse?original.call(key,amount,mode,source):NetworkRequestGate.extract((NetworkStorage)(Object)this,key,amount,mode,source,original);
    }
}
