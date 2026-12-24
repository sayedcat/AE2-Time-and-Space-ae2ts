package org.ae2ts.ae2ts.mixin;
import appeng.api.networking.IGridNode;
import appeng.me.service.StorageService;
import appeng.me.storage.NetworkStorage;
import net.minecraft.nbt.CompoundTag;
import org.ae2ts.ae2ts.dimension.CollapseEnergyStorage;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(StorageService.class)
public abstract class CollapseStorageBindingMixin {
 @Shadow @Final private NetworkStorage storage;
 @Inject(method="addNode",at=@At("HEAD"))private void add(IGridNode n,CompoundTag data,CallbackInfo ci){CollapseEnergyStorage.add(storage,n);}
 @Inject(method="removeNode",at=@At("HEAD"))private void remove(IGridNode n,CallbackInfo ci){CollapseEnergyStorage.remove(storage,n);}
}
