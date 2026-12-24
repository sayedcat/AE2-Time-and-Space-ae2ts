package org.ae2ts.ae2ts.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.ae2ts.ae2ts.storage.TimeNetworkAccess;
import org.ae2ts.ae2ts.substance.TimeKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=NetworkStorage.class,remap=false)
public abstract class TimeNetworkStorageMixin implements org.ae2ts.ae2ts.storage.CreativeTimeDisplay {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private java.util.NavigableMap<Integer, java.util.List<MEStorage>> priorityInventory;
    @org.spongepowered.asm.mixin.Shadow private boolean mountsInUse;
    @org.spongepowered.asm.mixin.Shadow protected abstract boolean isQueuedForRemoval(MEStorage inventory);
    @Override public boolean ae2ts$hasCreativeTime() {
        for (var group : priorityInventory.values()) for (var inventory : group)
            if (!isQueuedForRemoval(inventory) && TimeNetworkAccess.creativeTimeCell(inventory)) return true;
        return false;
    }
    /** An upgrade completion is an action receipt and never occupies real network storage. */
    @Inject(method="insert",at=@At("HEAD"),cancellable=true)
    private void upgradeReceipt(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir){
        if(key instanceof org.ae2ts.ae2ts.compat.faa.ForgeUpgradeKey)cir.setReturnValue(Math.max(0,amount));
    }
    @Inject(method="extract",at=@At("HEAD"),cancellable=true)
    private void creative(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir) {
        if(key!=TimeKey.INSTANCE||amount<=0||mountsInUse||!TimeNetworkAccess.interfaceSource(source))return;
        for(var group:priorityInventory.values())for(var inventory:group)
            if(!isQueuedForRemoval(inventory)&&TimeNetworkAccess.creativeTimeCell(inventory)){
                long supplied=inventory.extract(key,amount,mode,source);
                if(supplied==amount){cir.setReturnValue(supplied);return;}
            }
    }
    @Inject(method="insert",at=@At("HEAD"),cancellable=true)
    private void creativeSink(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir) {
        if(key!=TimeKey.INSTANCE||amount<=0||mountsInUse||!TimeNetworkAccess.insertSource(source))return;
        for(var group:priorityInventory.values())for(var inventory:group)
            if(!isQueuedForRemoval(inventory)&&TimeNetworkAccess.creativeTimeCell(inventory)){
                long accepted=inventory.insert(key,amount,mode,source);
                if(accepted==amount){cir.setReturnValue(accepted);return;}
            }
    }
    @Inject(method="extract",at=@At("HEAD"),cancellable=true)
    private void authorizeExtract(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir) {
        if(key==TimeKey.INSTANCE && !TimeNetworkAccess.interfaceSource(source))cir.setReturnValue(0L);
    }
    @Inject(method="insert",at=@At("HEAD"),cancellable=true)
    private void authorizeInsert(AEKey key,long amount,Actionable mode,IActionSource source,CallbackInfoReturnable<Long> cir) {
        if(key==TimeKey.INSTANCE && !TimeNetworkAccess.insertSource(source))cir.setReturnValue(0L);
    }
    @WrapOperation(method="insert",at=@At(value="INVOKE",target="Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long insert(MEStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original) {
        return key==TimeKey.INSTANCE && !TimeNetworkAccess.timeCell(storage) ? 0 : original.call(storage,key,amount,mode,source);
    }
    @WrapOperation(method="extract",at=@At(value="INVOKE",target="Lappeng/api/storage/MEStorage;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long extract(MEStorage storage,AEKey key,long amount,Actionable mode,IActionSource source,Operation<Long> original) {
        return key==TimeKey.INSTANCE && !TimeNetworkAccess.timeCell(storage) ? 0 : original.call(storage,key,amount,mode,source);
    }
}
